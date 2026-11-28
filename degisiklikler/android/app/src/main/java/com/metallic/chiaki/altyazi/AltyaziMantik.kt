// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Türkçe altyazı: ekranın altındaki İngilizce altyazıyı ve görev yazısını seçen, kareden kareye
 * takip eden saf mantık (Android'e bağlı değil, bilgisayarda da test edilir).
 *
 * Bilgisayardaki "PS5 Türkçe Altyazı" uygulamasının altyazı modunun (yerinde.py, tumekran.py)
 * aynısı: alt şerit okunur, ortaya hizalı satırlar seçilir, alt alta devam eden satırlar tek
 * blok olur, iki karede aynı yerde görülen blok "kararlı" sayılıp çevrilir.
 */

/** Dikdörtgen, piksel */
data class Kutu(val x0: Float, val y0: Float, val x1: Float, val y1: Float)
{
	val w get() = x1 - x0
	val h get() = y1 - y0
	val cx get() = (x0 + x1) / 2f
	val cy get() = (y0 + y1) / 2f

	fun birlesim(o: Kutu) = Kutu(min(x0, o.x0), min(y0, o.y0), max(x1, o.x1), max(y1, o.y1))
	fun kaydir(dx: Float, dy: Float) = Kutu(x0 + dx, y0 + dy, x1 + dx, y1 + dy)
	fun olcekle(sx: Float, sy: Float) = Kutu(x0 * sx, y0 * sy, x1 * sx, y1 * sy)
}

/** OCR'ın okuduğu bir parça (bir kelime ya da kelime grubu), şeridin içinde piksel */
data class OcrParca(val metin: String, val kutu: Kutu, val guven: Float = 1f)

/** Aynı hizadaki, aralarında büyük boşluk olmayan parçalar: bir satır (ya da satırın bir parçası) */
class Satir(parcalar: List<OcrParca>)
{
	val parcalar: List<OcrParca> = parcalar.sortedBy { it.kutu.x0 }
	val kutu: Kutu = this.parcalar.map { it.kutu }.reduce { a, b -> a.birlesim(b) }
	val h: Float = this.parcalar.maxOf { it.kutu.h }
	val metin: String = this.parcalar.joinToString(" ") { it.metin.trim() }.trim()
	/**
	 * Kelimelerin uzunluğuyla ağırlıklı ortalama güven. En düşüğü alınmaz: OCR "I", "a" gibi tek
	 * harfli kelimelerde düşük güven verir, bütün cümle yüzünden atılmasın.
	 */
	val guven: Float = agirlikliGuven(this.parcalar.map { Pair(it.metin.trim().length, it.guven) })
}

/** (uzunluk, güven) çiftlerinin uzunlukla ağırlıklı ortalaması; güveni bilinmeyenler (0) sayılmaz */
fun agirlikliGuven(degerler: List<Pair<Int, Float>>): Float
{
	var toplam = 0f
	var agirlik = 0
	for((uzunluk, guven) in degerler)
	{
		if(guven <= 0f || uzunluk <= 0)
			continue
		toplam += guven * uzunluk
		agirlik += uzunluk
	}
	return if(agirlik == 0) 0f else toplam / agirlik
}

/** Alt alta devam eden satırlar: bir altyazı repliği ya da görev yazısı */
class Blok(var kutu: Kutu, var metin: String, var satirH: Float, var satirSayisi: Int = 1, var guven: Float = 1f)
{
	override fun toString() = "Blok('$metin', $kutu, satirH=$satirH, satir=$satirSayisi)"
}

object AltyaziSecici
{
	/** Okunan şerit, karenin oranı olarak: x0, y0, x1, y1. GTA 6'da konuşma ~%90, görev yazısı ~%96'da. */
	val BANT = floatArrayOf(0.06f, 0.70f, 0.94f, 1.0f)

	/** Satırın ortası ekranın ortasından en çok genişliğin bu kadarı sapabilir */
	const val ORTA_PAYI = 0.07f

	/** ML Kit'in güveni (0-1) bundan düşükse blok atılır; 0 ise güven bilinmiyor sayılır */
	const val EN_AZ_GUVEN = 0.45f

	private val SON_NOKTA = Regex("[.!?…]$")
	private val SON_NOKTALAMA = Regex("[.!?:…]$")
	private val NOKTALAMA = Regex("[.,!?…;:]")
	private val HARF = Regex("[A-Za-zÀ-ÖØ-öø-ÿ]")
	private val KELIME = Regex("[A-Za-z]+")
	private val RAKAM = Regex("\\d")
	private val BOSLUK = Regex("\\s+")

	/** Bu uygulamanın ya da PS5'in kendi yazıları: oyunun değil, çevrilmesin */
	private val UYGULAMA_YAZISI = Regex("(?i)ctrl\\s*\\+\\s*o|stream\\s+menu|d-?pad\\s+up\\s+to\\s+toggle|toggle\\s+between\\s+regular|remote\\s+play")

	fun normal(metin: String) = metin.replace(BOSLUK, " ").trim()

	/**
	 * Aynı hizadaki parçaları satır yapar; satır içinde büyük boşluk varsa (sağda solda başka
	 * yazılar) ayrı parçalara böler.
	 */
	fun satirParcalari(parcalar: List<OcrParca>): List<List<OcrParca>>
	{
		val satirlar = mutableListOf<MutableList<OcrParca>>()
		for(p in parcalar.sortedBy { it.kutu.cy })
		{
			val son = satirlar.lastOrNull()
			if(son != null)
			{
				val cy = son.sumOf { it.kutu.cy.toDouble() }.toFloat() / son.size
				val lh = son.maxOf { it.kutu.h }
				if(abs(p.kutu.cy - cy) <= 0.5f * max(lh, p.kutu.h))
				{
					son.add(p)
					continue
				}
			}
			satirlar.add(mutableListOf(p))
		}
		val sonuc = mutableListOf<List<OcrParca>>()
		for(satir in satirlar)
		{
			satir.sortBy { it.kutu.x0 }
			val lh = satir.maxOf { it.kutu.h }
			var parca = mutableListOf(satir[0])
			for(p in satir.drop(1))
			{
				if(p.kutu.x0 - parca.maxOf { it.kutu.x1 } > 1.5f * lh)
				{
					sonuc.add(parca)
					parca = mutableListOf(p)
				}
				else
					parca.add(p)
			}
			sonuc.add(parca)
		}
		return sonuc
	}

	/**
	 * Şeritteki yazılardan altyazı ve görev yazısı gibi ortaya hizalı olanları bırakır.
	 * Atılanlar: ortada olmayanlar (harita, köşedeki yazılar), noktasız tek kelime (karakterin
	 * üstündeki isim), noktalamasız BÜYÜK HARF yazılar (tabela, yer adı), şeridin üst kenarından
	 * kesilmiş yazılar.
	 *
	 * @param ortaX ekranın ortası, şeridin içinde piksel
	 * @param genislik ekranın (karenin) genişliği, piksel
	 */
	fun altyaziSatirlari(parcalar: List<OcrParca>, ortaX: Float, genislik: Float): List<Satir>
	{
		val secilen = mutableListOf<Satir>()
		for(parca in satirParcalari(parcalar.filter { it.metin.isNotBlank() }))
		{
			val satir = Satir(parca)
			if(abs(satir.kutu.cx - ortaX) > ORTA_PAYI * genislik)
				continue
			val metin = satir.metin
			if(metin.isEmpty())
				continue
			if(metin.split(' ').size == 1 && !SON_NOKTA.containsMatchIn(metin))
				continue
			if(UYGULAMA_YAZISI.containsMatchIn(metin))
				continue
			if(satir.kutu.y0 <= 2f)
				continue
			val harfler = HARF.findAll(metin).map { it.value[0] }.toList()
			if(harfler.isNotEmpty() && harfler.all { it.isUpperCase() } && !NOKTALAMA.containsMatchIn(metin))
				continue
			secilen.add(satir)
		}
		return secilen
	}

	/** Alttaki satır, üstteki bloğun devamı mı (alt alta kaymış uzun bir cümle)? */
	private fun devamMi(ust: Blok, alt: Satir): Boolean
	{
		val h = max(ust.satirH, alt.h)
		if(max(ust.satirH, alt.h) > 1.35f * min(ust.satirH, alt.h))
			return false
		val bosluk = alt.kutu.y0 - ust.kutu.y1
		if(bosluk < -0.3f * h || bosluk > 0.85f * h)
			return false
		val solaHizali = abs(alt.kutu.x0 - ust.kutu.x0) <= 1.2f * h
		val ortali = abs(alt.kutu.cx - ust.kutu.cx) <= 1.5f * h
		val ustIcinde = alt.kutu.x0 >= ust.kutu.x0 - 0.5f * h && alt.kutu.x1 <= ust.kutu.x1 + 1.5f * h
		if(!(solaHizali || ortali || ustIcinde))
			return false
		val altMetin = alt.metin
		if(altMetin.isNotEmpty() && altMetin[0].isLowerCase())
			return true
		val kelime = KELIME.findAll(ust.metin).count()
		return kelime >= 4 && !SON_NOKTALAMA.containsMatchIn(ust.metin.trim())
	}

	fun bloklaraBirlestir(satirlar: List<Satir>): List<Blok>
	{
		val bloklar = mutableListOf<Blok>()
		for(s in satirlar.sortedWith(compareBy({ it.kutu.y0 }, { it.kutu.x0 })))
		{
			if(s.metin.isEmpty())
				continue
			val hedef = bloklar.lastOrNull { devamMi(it, s) }
			if(hedef == null)
				bloklar.add(Blok(s.kutu, s.metin, s.h, 1, s.guven))
			else
			{
				val n = hedef.satirSayisi + 1
				hedef.satirH = (hedef.satirH * hedef.satirSayisi + s.h) / n
				hedef.satirSayisi = n
				hedef.kutu = hedef.kutu.birlesim(s.kutu)
				hedef.guven = agirlikliGuven(listOf(Pair(hedef.metin.length, hedef.guven), Pair(s.metin.length, s.guven)))
				hedef.metin = "${hedef.metin} ${s.metin}".trim()
			}
		}
		return bloklar
	}

	/** Çevrilmeye değer mi? Sayılar, tek harfler, dev ve minicik kutular elenir. */
	fun gecerliBlok(b: Blok, kareG: Float, kareY: Float): Boolean
	{
		val metin = b.metin
		val harf = HARF.findAll(metin).count()
		if(harf < 2)
			return false
		if(b.guven > 0f && b.guven < EN_AZ_GUVEN)
			return false
		if(RAKAM.containsMatchIn(metin) && harf <= 3)
			return false
		val kelimeler = KELIME.findAll(metin).map { it.value }.toList()
		if(kelimeler.size == 1 && kelimeler[0].length <= 2)
			return false
		if(harf < 0.45f * metin.replace(" ", "").length)
			return false
		if(b.satirH < 0.008f * kareY)
			return false
		if(b.kutu.w * b.kutu.h > 0.25f * kareG * kareY)
			return false
		return true
	}

	/** Şeritteki OCR parçalarından çevrilecek bloklar (şerit koordinatlarında) */
	fun bloklar(parcalar: List<OcrParca>, ortaX: Float, kareG: Float, kareY: Float): List<Blok> =
		bloklaraBirlestir(altyaziSatirlari(parcalar, ortaX, kareG)).filter { gecerliBlok(it, kareG, kareY) }

	/**
	 * İki yazının benzerliği (0-1): ortak alt dizinin uzunluğuna göre, Python'daki
	 * difflib.SequenceMatcher.ratio() gibi. OCR'ın tek tük harf hatalarını aynı yazı sayar.
	 */
	fun benzerlik(a: String, b: String): Float
	{
		if(a.isEmpty() && b.isEmpty())
			return 1f
		if(a.isEmpty() || b.isEmpty())
			return 0f
		val onceki = IntArray(b.length + 1)
		val simdi = IntArray(b.length + 1)
		for(i in 1..a.length)
		{
			for(j in 1..b.length)
				simdi[j] = if(a[i - 1] == b[j - 1]) onceki[j - 1] + 1 else max(onceki[j], simdi[j - 1])
			System.arraycopy(simdi, 0, onceki, 0, simdi.size)
		}
		return 2f * onceki[b.length] / (a.length + b.length)
	}
}

/** Takip edilen bir yazı */
class Kayit(val kimlik: Int, var blok: Blok, val ilkZaman: Long)
{
	companion object
	{
		/** Yazının son kaç okunuşuna bakılır */
		const val GECMIS = 6
	}

	var gorulme = 1
	var kayip = 0
	/** Son okunan halleri, eskiden yeniye */
	private val gecmis = ArrayDeque<String>()

	fun okundu(metin: String)
	{
		gecmis.addLast(AltyaziSecici.normal(metin))
		while(gecmis.size > GECMIS)
			gecmis.removeFirst()
	}

	/**
	 * Son karelerde en çok okunan hali (OCR'ın tek karelik hatalarını ayıklar; eşitlikte uzun olan,
	 * çünkü yazı belirirken ilk karede yarım okunabiliyor). Yazı aynı yerde benzer bir yazıyla
	 * değişirse birkaç karede yenisine geçer.
	 */
	val metin: String
		get() = gecmis.groupingBy { it }.eachCount().entries
			.maxWithOrNull(compareBy({ it.value }, { it.key.length }))?.key ?: blok.metin
}

/**
 * Blokları kareden kareye eşler. En az [gerekli] karede görülenler kararlıdır. Bir karede
 * okunamayan yazı bir kare daha tutulur (yanıp sönmesin); ekran topluca değiştiyse hemen silinir.
 */
class KararliTakip(val gerekli: Int = 2)
{
	val kayitlar = LinkedHashMap<Int, Kayit>()
	private var sira = 0

	fun sifirla() = kayitlar.clear()

	private fun iou(a: Kutu, b: Kutu): Float
	{
		val ix = max(0f, min(a.x1, b.x1) - max(a.x0, b.x0))
		val iy = max(0f, min(a.y1, b.y1) - max(a.y0, b.y0))
		val ortak = ix * iy
		if(ortak <= 0f)
			return 0f
		return ortak / max(1e-6f, a.w * a.h + b.w * b.h - ortak)
	}

	/** Bu kareyi işler; kararlı kayıtları ve bu karede ilk kez görülenleri döndürür */
	fun guncelle(bloklar: List<Blok>, zaman: Long): Pair<List<Kayit>, List<Kayit>>
	{
		val eslesen = LinkedHashMap<Int, Blok>()
		val bos = LinkedHashSet(kayitlar.keys)
		val eskiSayi = bos.size
		val yeniler = mutableListOf<Kayit>()
		for(b in bloklar)
		{
			var enIyi: Int? = null
			var puan = 0f
			for(k in bos)
			{
				val kayit = kayitlar[k] ?: continue
				val ortak = iou(kayit.blok.kutu, b.kutu)
				if(ortak < 0.3f)
					continue
				val benzer = AltyaziSecici.benzerlik(kayit.metin.lowercase(), b.metin.lowercase())
				if(benzer < 0.75f)
					continue
				val p = ortak + benzer
				if(p > puan)
				{
					enIyi = k
					puan = p
				}
			}
			if(enIyi == null)
			{
				sira++
				val kayit = Kayit(sira, b, zaman)
				kayit.okundu(b.metin)
				kayitlar[sira] = kayit
				yeniler.add(kayit)
			}
			else
			{
				bos.remove(enIyi)
				eslesen[enIyi] = b
			}
		}
		for((k, b) in eslesen)
		{
			val kayit = kayitlar[k] ?: continue
			kayit.blok = b
			kayit.gorulme++
			kayit.kayip = 0
			kayit.okundu(b.metin)
		}
		val topluDegisim = bos.size >= max(2f, 0.5f * eskiSayi)
		for(k in bos)
		{
			val kayit = kayitlar[k] ?: continue
			kayit.kayip++
			if(topluDegisim || kayit.kayip >= 2 || kayit.gorulme < gerekli)
				kayitlar.remove(k)
		}
		val kararli = kayitlar.values.filter { it.gorulme >= gerekli }
		return Pair(kararli, yeniler)
	}
}

/** Ekranda gösterilecek bir yazı */
data class Gosterim(
	val kimlik: Int,
	val ingilizce: String,
	/** Türkçesi; null ise çevirisi henüz gelmedi */
	val turkce: String?,
	/** İngilizce yazının karedeki yeri, karenin oranı olarak (0-1). Alt kenarı sabit yere oturtulmuş, ortaya yakınsa ortalanmış. */
	val kutu: Kutu,
	/** Satır yüksekliği, karenin yüksekliğine oranla; altyazılarda hepsi aynı (ortak boy) */
	val satirBoyu: Float,
	val satirSayisi: Int,
	/** Ekranın en altındaki görev/ipucu yazısı ("Follow the cop.") */
	val gorev: Boolean,
	/** Bu karede okundu (okunamayıp bir kare tutulanlarda false) */
	val gorunuyor: Boolean
)

/**
 * Her karenin OCR sonucundan gösterilecek yazıları çıkarır. Tek iş parçacığından kullanılır.
 *
 * @param cevirisi bir İngilizce yazının bilinen Türkçesi (önbellekten), yoksa null
 */
class AltyaziIsleyici(private val cevirisi: (String) -> String?)
{
	companion object
	{
		/** Altyazı satır yüksekliği makul aralık (karenin yüksekliğine oranla) */
		const val BOY_EN_AZ = 0.012f
		const val BOY_EN_COK = 0.06f
		const val SINIF_PAYI = 0.08f
		const val KILIT_ORNEK = 4
		const val DEGIS_ORNEK = 8
		const val ORNEK_SAYISI = 25
		const val YUVA_PAYI = 0.015f
		const val ORTA_PAYI_X = 0.10f
		/** Ortası karenin bu yüksekliğinin altında olan blok görev/ipucu yazısıdır */
		const val GOREV_Y = 0.935f
		private val HARF = Regex("[A-Za-zÀ-ÖØ-öø-ÿ]")

		/** Birbirine en yakın (±pay) en kalabalık değer grubunun ortancası ve grubun büyüklüğü */
		fun baskinSinif(degerler: List<Float>, pay: Float = SINIF_PAYI): Pair<Float?, Int>
		{
			if(degerler.isEmpty())
				return Pair(null, 0)
			var enIyi = emptyList<Float>()
			var enIyiSapma = Float.MAX_VALUE
			for(v in degerler)
			{
				val grup = degerler.filter { abs(it - v) <= pay * v }
				val ort = grup.average().toFloat()
				val sapma = grup.sumOf { ((it - ort) * (it - ort)).toDouble() }.toFloat() / grup.size
				if(grup.size > enIyi.size || (grup.size == enIyi.size && sapma < enIyiSapma))
				{
					enIyi = grup
					enIyiSapma = sapma
				}
			}
			val sirali = enIyi.sorted()
			return Pair(sirali[sirali.size / 2], sirali.size)
		}

		/** İki kutu, küçüğünün en az [oran] kadarı üst üste biniyor mu */
		fun cakisiyor(a: Kutu, b: Kutu, oran: Float = 0.25f): Boolean
		{
			val ix = max(0f, min(a.x1, b.x1) - max(a.x0, b.x0))
			val iy = max(0f, min(a.y1, b.y1) - max(a.y0, b.y0))
			val kucuk = min(a.w * a.h, b.w * b.h)
			return kucuk > 0f && ix * iy >= oran * kucuk
		}
	}

	val takip = KararliTakip()
	/** Son farklı yazıların satır yüksekliği ve alt kenarı (karenin yüksekliğine oranla) */
	private val boylar = LinkedHashMap<String, Float>()
	private val altlar = LinkedHashMap<String, Float>()

	/** Altyazıların ortak satır yüksekliği; birkaç replikten sonra kilitlenir */
	var ortakBoy: Float? = null
		private set
	var boyKilitli = false
		private set

	private var sonKayitlar: List<Kayit> = emptyList()
	private var sonBant = Kutu(0f, 0f, 1f, 1f)
	private var sonG = 1f
	private var sonY = 1f
	private var gosterilen: Set<Int> = emptySet()

	class Sonuc(val gosterimler: List<Gosterim>, val cevrilecek: List<String>)

	/** Önceki oynayıştan kalan ortak boyla başlar (yazı ilk replikten itibaren aynı boyda) */
	fun ortakBoyuKur(boy: Float?)
	{
		if(boy != null && boy in BOY_EN_AZ..BOY_EN_COK)
		{
			ortakBoy = boy
			boyKilitli = true
		}
	}

	fun sifirla()
	{
		takip.sifirla()
		sonKayitlar = emptyList()
		gosterilen = emptySet()
	}

	/**
	 * @param parcalar şeridin OCR sonucu, şeridin içinde piksel
	 * @param bant şeridin karedeki yeri, piksel
	 * @param kareG karenin genişliği, piksel
	 * @param kareY karenin yüksekliği, piksel
	 */
	fun kare(parcalar: List<OcrParca>, bant: Kutu, kareG: Float, kareY: Float, zaman: Long): Sonuc
	{
		val ortaX = kareG / 2f - bant.x0
		val bloklar = AltyaziSecici.bloklar(parcalar, ortaX, kareG, kareY)
		val (kararli, yeniler) = takip.guncelle(bloklar, zaman)
		// İlk görüldüğü karede net okunan yazı hemen çeviriye gider (ikinci karede gösterilecekken
		// çevirisi hazır olsun); çevirisi zaten biliniyorsa hemen gösterilir.
		val adaylar = yeniler.filter { (it.blok.guven == 0f || it.blok.guven >= 0.85f) && HARF.findAll(it.metin).count() >= 3 }
		for(k in kararli)
		{
			if(k.kayip != 0)
				continue
			val anahtar = k.metin.lowercase()
			if(!boylar.containsKey(anahtar))
				boylar[anahtar] = k.blok.satirH / kareY
			altlar.remove(anahtar)
			altlar[anahtar] = (k.blok.kutu.y1 + bant.y0) / kareY
			while(boylar.size > ORNEK_SAYISI)
				boylar.remove(boylar.keys.first())
			while(altlar.size > ORNEK_SAYISI)
				altlar.remove(altlar.keys.first())
		}
		ortakBoyGuncelle()
		sonKayitlar = kararli + adaylar.filter { cevirisi(it.metin) != null && it !in kararli }
		sonBant = bant
		sonG = kareG
		sonY = kareY
		val cevrilecek = LinkedHashSet<String>()
		for(metin in kararli.map { it.metin } + adaylar.take(12).map { it.metin })
			if(cevirisi(metin) == null)
				cevrilecek.add(metin)
		return Sonuc(gosterimler(), cevrilecek.toList())
	}

	/** Son karenin yazıları, en son bilinen çevirileriyle (çeviri gelince yeniden çizmek için) */
	fun gosterimler(): List<Gosterim>
	{
		val adaylar = mutableListOf<Pair<Kayit, Gosterim>>()
		val boy = ortakBoy?.takeIf { boyKilitli }
		for(k in sonKayitlar)
		{
			val b = k.blok
			val k0 = b.kutu.kaydir(sonBant.x0, sonBant.y0)
			var x0 = k0.x0 / sonG
			var x1 = k0.x1 / sonG
			val y0 = k0.y0 / sonY
			var y1 = k0.y1 / sonY
			val kendiBoyu = b.satirH / sonY
			val satirBoyu = if(boy != null && abs(kendiBoyu - boy) <= 0.35f * boy) boy else kendiBoyu
			y1 = max(y1, yuva(y1))
			if(abs((x0 + x1) / 2f - 0.5f) <= ORTA_PAYI_X)
			{
				val yari = max(0.5f - x0, x1 - 0.5f)
				x0 = 0.5f - yari
				x1 = 0.5f + yari
			}
			val tr = cevirisi(k.metin)?.takeIf { AltyaziSecici.normal(it).lowercase() != k.metin.lowercase() }
			adaylar.add(Pair(k, Gosterim(k.kimlik, k.metin, tr, Kutu(x0, y0, x1, y1), satirBoyu, b.satirSayisi,
				(y0 + y1) / 2f >= GOREV_Y, k.kayip == 0)))
		}
		// Aynı yazı bir karede bütün, ötekinde parça parça okunabiliyor: üst üste binenlerden biri
		// gösterilir. Ekranda olan kalır (titremesin), yoksa bu karede görülen, sık görülen, büyük olan.
		val sirali = adaylar.sortedWith(compareByDescending<Pair<Kayit, Gosterim>> { it.first.kimlik in gosterilen }
			.thenByDescending { it.first.kayip == 0 }
			.thenByDescending { it.first.gorulme }
			.thenByDescending { it.second.kutu.w * it.second.kutu.h })
		val secilen = mutableListOf<Gosterim>()
		for((_, g) in sirali)
			if(secilen.none { cakisiyor(it.kutu, g.kutu) })
				secilen.add(g)
		gosterilen = secilen.filter { it.turkce != null }.map { it.kimlik }.toSet()
		return secilen.sortedWith(compareBy({ it.kutu.y0 }, { it.kutu.x0 }))
	}

	/** Yazının alt kenarı bilinen bir altyazı yerine yakınsa o yerin alt kenarı (kutu yer oynamasın) */
	private fun yuva(alt: Float): Float
	{
		val yakin = altlar.values.filter { abs(it - alt) <= YUVA_PAYI }
		if(yakin.size < 2)
			return alt
		return max(alt, min(yakin.maxOrNull() ?: alt, alt + YUVA_PAYI))
	}

	/**
	 * Son farklı yazıların satır yükseklikleri içinde en kalabalık grubun ortancası. Sadece aynı
	 * yere en az 3 farklı yazının geldiği yerlerdeki yazılar sayılır (altyazı/görev yazısı yeri).
	 */
	private fun ortakBoyGuncelle()
	{
		fun yerlesik(metin: String): Boolean
		{
			val alt = altlar[metin] ?: return false
			return altlar.values.count { abs(it - alt) <= YUVA_PAYI } >= 3
		}
		val degerler = boylar.filter { (metin, boy) -> boy in BOY_EN_AZ..BOY_EN_COK && yerlesik(metin) }.values.toList()
		val (deger, sayi) = baskinSinif(degerler)
		if(deger == null)
			return
		val simdiki = ortakBoy
		if(simdiki == null)
			ortakBoy = deger
		else if(!boyKilitli)
		{
			if(abs(deger - simdiki) > SINIF_PAYI * simdiki)
				ortakBoy = deger
		}
		else
		{
			val kilitliSayi = degerler.count { abs(it - simdiki) <= SINIF_PAYI * simdiki }
			if(abs(deger - simdiki) > 1.5f * SINIF_PAYI * simdiki && sayi >= DEGIS_ORNEK && sayi >= 2 * max(1, kilitliSayi))
				ortakBoy = deger
			return
		}
		if(sayi >= KILIT_ORNEK)
			boyKilitli = true
	}
}
