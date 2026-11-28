// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * İngilizce altyazıyı Türkçeye çevirir: Google (ücretsiz, anahtar gerekmez); Google sınırlarsa
 * yedek adresler. Çeviriler telefonda saklanır: aynı yazı bir dahaki sefere internetsiz, anında gelir.
 * Bilgisayardaki uygulamanın translate.py'si ile aynı servisler.
 */
class Cevirmen(private val dosya: File)
{
	companion object
	{
		private const val TAG = "Cevirmen"
		private const val GOOGLE = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=tr&dt=t&q="
		private const val GOOGLE_YEDEK = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=en&tl=tr&q="
		private const val MYMEMORY = "https://api.mymemory.translated.net/get?langpair=en%7Ctr&q="
		/** Ücretsiz servislere art arda istek yağdırmamak için iki istek arası en az bu kadar */
		private const val ISTEK_ARALIGI_MS = 350L
		/** Google sınırlarsa bu kadar süre yedeklerle devam edilir */
		private const val GOOGLE_BEKLEME_MS = 120_000L
		/** Çevrilemeyen yazı bu kadar süre sonra yeniden denenir */
		private const val HATA_BEKLEME_MS = 15_000L
		private const val EN_COK_KAYIT = 20_000
		private const val KAYIT_ARALIGI_MS = 30_000L
		private const val ZAMAN_ASIMI_MS = 6000
		private val BOSLUK = Regex("\\s+")
		// OCR'ın büyük I yerine okuduğu dikey çizgi: "| told you" -> "I told you"
		private val DIKEY_CIZGI = Regex("(^|\\s)\\|(?=\\s|')")
	}

	/** İngilizce -> Türkçe (sırası: en son kullanılan en sonda) */
	private val onbellek = object: LinkedHashMap<String, String>(1024, 0.75f, true)
	{
		override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > EN_COK_KAYIT
	}
	private val bekleyen = HashSet<String>()
	private val hatali = HashMap<String, Long>()
	private val isci: ExecutorService = Executors.newSingleThreadExecutor { r -> Thread(r, "altyazi-ceviri").also { it.isDaemon = true } }
	@Volatile private var degisti = false
	@Volatile private var sonKayit = System.currentTimeMillis()
	@Volatile private var sonIstek = 0L
	@Volatile private var googleEngelBitis = 0L
	@Volatile private var kapandi = false

	/** Son hata (ekranda göstermek için), yoksa null */
	@Volatile var sonHata: String? = null
		private set
	@Volatile var cevrilenSayisi = 0
		private set

	init
	{
		isci.execute { yukle() }
	}

	/** Bilinen çevirisi (önbellekten), yoksa null */
	fun bilinen(ingilizce: String): String? = synchronized(onbellek) { onbellek[ingilizce] }

	/**
	 * Yazıları sırayla çevirir. Her çeviri bitince [geldi] çeviri iş parçacığında çağrılır.
	 * Zaten bekleyen ya da az önce çevrilemeyen yazılar tekrar istenmez.
	 */
	fun iste(metinler: List<String>, geldi: (String, String) -> Unit)
	{
		val simdi = System.currentTimeMillis()
		val yeni = synchronized(onbellek) {
			metinler.filter { it.isNotBlank() && !onbellek.containsKey(it) && it !in bekleyen && (hatali[it] ?: 0L) <= simdi }
				.also { bekleyen.addAll(it) }
		}
		for(metin in yeni)
		{
			if(kapandi)
				return
			try
			{
				isci.execute { cevirIsi(metin, geldi) }
			}
			catch(e: java.util.concurrent.RejectedExecutionException)
			{
				return // kapanıyor
			}
		}
	}

	private fun cevirIsi(metin: String, geldi: (String, String) -> Unit)
	{
		try
		{
			val tr = temizle(cevir(onar(metin)))
			if(tr.isEmpty())
				throw IllegalStateException("boş çeviri")
			synchronized(onbellek) {
				onbellek[metin] = tr
				bekleyen.remove(metin)
				hatali.remove(metin)
			}
			degisti = true
			cevrilenSayisi++
			sonHata = null
			geldi(metin, tr)
		}
		catch(e: Exception)
		{
			Log.w(TAG, "Çevrilemedi: $metin", e)
			sonHata = "Çeviri yapılamadı (internet bağlantısını kontrol et)"
			synchronized(onbellek) {
				bekleyen.remove(metin)
				hatali[metin] = System.currentTimeMillis() + HATA_BEKLEME_MS
			}
		}
		if(degisti && System.currentTimeMillis() - sonKayit >= KAYIT_ARALIGI_MS)
			kaydet()
	}

	fun kapat()
	{
		if(kapandi)
			return
		kapandi = true
		try
		{
			isci.execute { kaydet() }
		}
		catch(e: java.util.concurrent.RejectedExecutionException)
		{
		}
		isci.shutdown()
	}

	// ----------------------------------------------------------------- servisler

	private fun cevir(metin: String): String
	{
		if(System.currentTimeMillis() >= googleEngelBitis)
		{
			try
			{
				return google(metin)
			}
			catch(e: SinirHatasi)
			{
				googleEngelBitis = System.currentTimeMillis() + GOOGLE_BEKLEME_MS
				Log.w(TAG, "Google sınırladı (${e.message}), bir süre yedek çeviriyle devam")
			}
			catch(e: Exception)
			{
				Log.w(TAG, "Google çeviri hatası, yedekler deneniyor", e)
			}
		}
		return try
		{
			googleYedek(metin)
		}
		catch(e: Exception)
		{
			Log.w(TAG, "Google yedek adresi de olmadı", e)
			myMemory(metin)
		}
	}

	private class SinirHatasi(kod: Int): Exception("kod $kod")

	private fun google(metin: String): String
	{
		val veri = JSONArray(getir(GOOGLE + kodla(metin)))
		val parcalar = veri.optJSONArray(0) ?: throw IllegalStateException("boş yanıt")
		val sb = StringBuilder()
		for(i in 0 until parcalar.length())
		{
			val parca = parcalar.optJSONArray(i) ?: continue
			if(!parca.isNull(0))
				sb.append(parca.optString(0))
		}
		return sb.toString()
	}

	private fun googleYedek(metin: String): String =
		ilkMetin(JSONTokener(getir(GOOGLE_YEDEK + kodla(metin))).nextValue()).trim()
			.ifEmpty { throw IllegalStateException("boş yanıt") }

	private fun myMemory(metin: String): String
	{
		val veri = JSONObject(getir(MYMEMORY + kodla(metin.take(480))))
		val cikti = veri.optJSONObject("responseData")?.optString("translatedText").orEmpty()
		if(veri.optString("responseStatus", "200") != "200" || cikti.uppercase().contains("MYMEMORY WARNING"))
			throw IllegalStateException("günlük ücretsiz kota doldu")
		return htmlCoz(cikti)
	}

	/** Google yedek adresinin farklı yanıt biçimlerinden çeviriyi çıkarır */
	private fun ilkMetin(veri: Any?): String = when(veri)
	{
		is String -> veri
		is JSONObject -> veri.optJSONArray("sentences")?.let { cumleler ->
			(0 until cumleler.length()).joinToString("") { cumleler.optJSONObject(it)?.optString("trans").orEmpty() }
		}.orEmpty()
		is JSONArray -> (0 until veri.length()).asSequence().map { ilkMetin(veri.opt(it)) }.firstOrNull { it.isNotEmpty() }.orEmpty()
		else -> ""
	}

	private fun kodla(metin: String) = URLEncoder.encode(metin, "UTF-8")

	private fun getir(adres: String): String
	{
		synchronized(this) {
			val bekle = sonIstek + ISTEK_ARALIGI_MS - System.currentTimeMillis()
			if(bekle > 0)
				Thread.sleep(bekle)
			sonIstek = System.currentTimeMillis()
		}
		val baglanti = URL(adres).openConnection() as HttpURLConnection
		try
		{
			baglanti.connectTimeout = ZAMAN_ASIMI_MS
			baglanti.readTimeout = ZAMAN_ASIMI_MS
			baglanti.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; PS5 Turkce Altyazi)")
			val kod = baglanti.responseCode
			if(kod == 403 || kod == 429 || kod == 503)
				throw SinirHatasi(kod)
			if(kod >= 400)
				throw IllegalStateException("hata kodu $kod")
			return baglanti.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
		}
		finally
		{
			baglanti.disconnect()
		}
	}

	// ------------------------------------------------------------ yazı düzeltme

	/** OCR'ın sık yaptığı hataları çeviriden önce düzeltir */
	private fun onar(metin: String) = metin.replace(DIKEY_CIZGI, "$1I").replace(BOSLUK, " ").trim()

	private fun temizle(metin: String) = metin.replace(BOSLUK, " ").trim()

	private fun htmlCoz(metin: String) = metin
		.replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
		.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

	// -------------------------------------------------------------- kalıcı kayıt

	private fun yukle()
	{
		try
		{
			if(!dosya.exists())
				return
			val veri = JSONObject(dosya.readText(Charsets.UTF_8))
			synchronized(onbellek) {
				val anahtarlar = veri.keys()
				while(anahtarlar.hasNext())
				{
					val en = anahtarlar.next()
					val tr = veri.optString(en)
					if(en.isNotEmpty() && tr.isNotEmpty())
						onbellek[en] = tr
				}
			}
			Log.i(TAG, "${onbellek.size} kayıtlı çeviri yüklendi")
		}
		catch(e: Exception)
		{
			Log.w(TAG, "Çeviri önbelleği okunamadı", e)
		}
	}

	private fun kaydet()
	{
		if(!degisti)
			return
		try
		{
			val veri = JSONObject()
			synchronized(onbellek) {
				for((en, tr) in onbellek)
					veri.put(en, tr)
				degisti = false
			}
			val gecici = File(dosya.parentFile, dosya.name + ".yaziliyor")
			gecici.writeText(veri.toString(), Charsets.UTF_8)
			if(!gecici.renameTo(dosya))
			{
				dosya.delete()
				gecici.renameTo(dosya)
			}
			sonKayit = System.currentTimeMillis()
		}
		catch(e: Exception)
		{
			Log.w(TAG, "Çeviri önbelleği yazılamadı", e)
		}
	}
}
