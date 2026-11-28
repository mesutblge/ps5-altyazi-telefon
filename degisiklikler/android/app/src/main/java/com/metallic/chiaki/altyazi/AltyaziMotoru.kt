// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.PixelCopy
import android.view.SurfaceView
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Türkçe altyazının motoru: yayının görüntüsünden saniyede birkaç kare alır (PixelCopy), alt
 * şeridi okur (ML Kit, internetsiz), altyazıyı seçer ve çevirtir. Sonuçlar ana iş parçacığında
 * [yayin] ile bildirilir. Görüntü uygulamanın kendi oynatıcısından okunduğu için Sony'nin
 * uygulamasındaki ekran kaydı engeli burada yok.
 */
class AltyaziMotoru(
	context: Context,
	private val ayarlar: AltyaziAyarlari,
	private val yayin: (List<Gosterim>) -> Unit,
	private val durum: (String) -> Unit
)
{
	companion object
	{
		private const val TAG = "AltyaziMotoru"
		/** İki okuma arası (ms): saniyede ~5 kare */
		private const val ARALIK_MS = 200L
		/** Görüntü yokken tekrar deneme aralığı */
		private const val BEKLE_MS = 500L
		private const val DURUM_ARALIGI_MS = 2000L
		private const val BEKCI_MS = 3000L

		/** Karenin okunan alt şeridi, piksel: x0, y0, x1, y1 */
		fun seritKutusu(genislik: Int, yukseklik: Int): IntArray
		{
			val bant = AltyaziSecici.BANT
			return intArrayOf((bant[0] * genislik).roundToInt(), (bant[1] * yukseklik).roundToInt(),
				(bant[2] * genislik).roundToInt(), (bant[3] * yukseklik).roundToInt().coerceAtMost(yukseklik))
		}

		/** OCR'ın en uzun bekleneceği süre; ilk okumada model yüklenirken yavaş olabilir */
		const val OCR_ZAMAN_ASIMI_SN = 20L

		/** Şerit resmini okur: kelime kelime metin ve kutuları (şeridin içinde piksel) */
		fun seridiOku(tanima: TextRecognizer, serit: Bitmap): List<OcrParca> =
			parcalar(Tasks.await(tanima.process(InputImage.fromBitmap(serit, 0)), OCR_ZAMAN_ASIMI_SN, TimeUnit.SECONDS))

		fun parcalar(metin: Text): List<OcrParca>
		{
			val liste = ArrayList<OcrParca>()
			for(blok in metin.textBlocks)
				for(satir in blok.lines)
					for(e in satir.elements)
					{
						val r = e.boundingBox ?: continue
						liste.add(OcrParca(e.text, Kutu(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat()), e.confidence))
					}
			return liste
		}
	}

	private val okumaIsi = HandlerThread("altyazi-okuma").also { it.start() }
	private val handler = Handler(okumaIsi.looper)
	private val ana = Handler(Looper.getMainLooper())
	private val cevirmen = Cevirmen(File(context.filesDir, "ceviri-onbellegi.json"))
	private val isleyici = AltyaziIsleyici { cevirmen.bilinen(it) }.also { it.ortakBoyuKur(ayarlar.ortakBoy) }
	private var tanima: TextRecognizer? = null

	/** Görüntünün geldiği görünüm ve videonun boyu; ana iş parçacığında ayarlanır */
	@Volatile private var kaynak: SurfaceView? = null
	@Volatile private var videoG = 1920
	@Volatile private var videoY = 1080
	@Volatile private var calisiyor = false
	@Volatile private var kapandi = false

	// okuma iş parçacığının kendi durumu
	/** Süresi dolmuş ama hâlâ çalışan OCR işi: bitmeden yenisi başlatılmaz, şerit resmine dokunulmaz */
	private var suranOcr: Task<Text>? = null
	private var kare: Bitmap? = null
	private var serit: Bitmap? = null
	private var sonImza: List<Any?>? = null
	private var sonKayitliBoy: Float? = ayarlar.ortakBoy
	private var okunanKare = 0
	private var bosKare = 0
	private var sonDurumZamani = 0L
	private var sonHataZamani = 0L
	/** Döngünün son ilerlediği an: PixelCopy hiç cevap vermezse döngü bekçi tarafından yeniden başlatılır */
	@Volatile private var sonAdim = 0L

	fun kaynakAyarla(view: SurfaceView?, genislik: Int, yukseklik: Int)
	{
		kaynak = view
		if(genislik > 0 && yukseklik > 0)
		{
			videoG = genislik
			videoY = yukseklik
		}
	}

	fun baslat()
	{
		if(calisiyor || kapandi)
			return
		calisiyor = true
		sonAdim = SystemClock.uptimeMillis()
		handler.post(dongu)
		handler.postDelayed(bekci, BEKCI_MS)
	}

	fun durdur()
	{
		calisiyor = false
		handler.removeCallbacks(dongu)
		handler.removeCallbacks(bekci)
		handler.post {
			isleyici.sifirla()
			sonImza = null
		}
		ana.post { yayin(emptyList()) }
	}

	fun kapat()
	{
		durdur()
		kapandi = true
		handler.post {
			try
			{
				tanima?.close()
			}
			catch(e: Exception)
			{
				Log.w(TAG, "OCR kapatılamadı", e)
			}
			tanima = null
			cevirmen.kapat()
			okumaIsi.quitSafely()
		}
	}

	/** Görüntü yüzeyi kopya sırasında yok olursa PixelCopy cevap vermeyebilir: döngü takılmasın */
	private val bekci = object: Runnable
	{
		override fun run()
		{
			if(!calisiyor)
				return
			if(SystemClock.uptimeMillis() - sonAdim > BEKCI_MS)
			{
				Log.w(TAG, "Okuma döngüsü takıldı, yeniden başlatılıyor")
				handler.removeCallbacks(dongu)
				sonAdim = SystemClock.uptimeMillis()
				handler.post(dongu)
			}
			handler.postDelayed(this, BEKCI_MS)
		}
	}

	private val dongu = object: Runnable
	{
		override fun run()
		{
			if(!calisiyor)
				return
			val baslangic = SystemClock.uptimeMillis()
			sonAdim = baslangic
			val view = kaynak
			val surface = view?.holder?.surface
			if(view == null || surface == null || !surface.isValid)
			{
				handler.postDelayed(this, BEKLE_MS)
				return
			}
			val hedef = kareBitmap()
			// PixelCopy ana iş parçacığından başlatılır, sonucu bu iş parçacığına gelir
			ana.post {
				if(!calisiyor)
					return@post
				try
				{
					PixelCopy.request(view, hedef, { sonuc -> kopyalandi(sonuc, hedef, baslangic) }, handler)
				}
				catch(e: Exception)
				{
					// görüntü yüzeyi o an hazır değil (bağlanırken, ekran dönerken)
					handler.postDelayed(this, BEKLE_MS)
				}
			}
		}
	}

	private fun kareBitmap(): Bitmap
	{
		val mevcut = kare
		if(mevcut != null && mevcut.width == videoG && mevcut.height == videoY)
			return mevcut
		return Bitmap.createBitmap(videoG, videoY, Bitmap.Config.ARGB_8888).also { kare = it }
	}

	private fun kopyalandi(sonuc: Int, tam: Bitmap, baslangic: Long)
	{
		if(!calisiyor)
			return
		sonAdim = SystemClock.uptimeMillis()
		if(sonuc == PixelCopy.SUCCESS)
		{
			try
			{
				isle(tam)
			}
			catch(e: Exception)
			{
				Log.w(TAG, "Kare işlenemedi", e)
				val simdi = SystemClock.uptimeMillis()
				if(simdi - sonHataZamani > 10_000)
				{
					sonHataZamani = simdi
					ana.post { durum("Okuma hatası: ${e.javaClass.simpleName}") }
				}
			}
		}
		val gecen = SystemClock.uptimeMillis() - baslangic
		handler.postDelayed(dongu, max(10L, ARALIK_MS - gecen))
		// okuma uzun sürse de döngü ilerliyor: bekçi araya ikinci bir döngü sokmasın
		sonAdim = SystemClock.uptimeMillis()
	}

	private fun isle(tam: Bitmap)
	{
		val onceki = suranOcr
		if(onceki != null)
		{
			if(!onceki.isComplete)
				return // telefon yavaş ya da model yükleniyor: bu kare atlanır
			suranOcr = null
		}
		val g = tam.width
		val y = tam.height
		val (x0, y0, x1, y1) = seritKutusu(g, y)
		val sg = x1 - x0
		val sy = y1 - y0
		var s = serit
		if(s == null || s.width != sg || s.height != sy)
		{
			s = Bitmap.createBitmap(sg, sy, Bitmap.Config.ARGB_8888)
			serit = s
		}
		Canvas(s).drawBitmap(tam, Rect(x0, y0, x1, y1), Rect(0, 0, sg, sy), null)

		val ocr = tanima ?: TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also { tanima = it }
		val is_ = ocr.process(InputImage.fromBitmap(s, 0))
		val metin = try
		{
			Tasks.await(is_, OCR_ZAMAN_ASIMI_SN, TimeUnit.SECONDS)
		}
		catch(e: java.util.concurrent.TimeoutException)
		{
			Log.w(TAG, "OCR $OCR_ZAMAN_ASIMI_SN sn'de bitmedi, bekleniyor")
			suranOcr = is_
			return
		}
		val okunan = parcalar(metin)

		val sonuc = isleyici.kare(okunan, Kutu(x0.toFloat(), y0.toFloat(), x1.toFloat(), y1.toFloat()),
			g.toFloat(), y.toFloat(), SystemClock.uptimeMillis())
		if(sonuc.cevrilecek.isNotEmpty())
			cevirmen.iste(sonuc.cevrilecek) { _, _ ->
				handler.post {
					if(calisiyor)
						yayinla(isleyici.gosterimler())
				}
			}
		yayinla(sonuc.gosterimler)
		boyuKaydet()

		okunanKare++
		if(okunan.isEmpty())
			bosKare++
		val simdi = SystemClock.uptimeMillis()
		if(simdi - sonDurumZamani >= DURUM_ARALIGI_MS)
		{
			val sn = (simdi - sonDurumZamani).coerceAtLeast(1) / 1000f
			val hiz = if(sonDurumZamani == 0L) 0f else okunanKare / sn
			sonDurumZamani = simdi
			okunanKare = 0
			bosKare = 0
			val hata = cevirmen.sonHata
			val bilgi = hata ?: String.format(java.util.Locale.ROOT, "okuma %.1f/sn · %d çeviri", hiz, cevirmen.cevrilenSayisi)
			ana.post { durum(bilgi) }
		}
	}

	private fun yayinla(liste: List<Gosterim>)
	{
		val imza = liste.flatMap { listOf(it.kimlik, it.turkce, it.ingilizce, (it.kutu.y0 * 500).roundToInt(), (it.kutu.y1 * 500).roundToInt(),
			(it.kutu.x0 * 500).roundToInt(), (it.satirBoyu * 2000).roundToInt()) }
		if(imza == sonImza)
			return
		sonImza = imza
		ana.post { yayin(liste) }
	}

	/** Öğrenilen altyazı boyu bir dahaki açılışta ilk replikten kullanılsın */
	private fun boyuKaydet()
	{
		val boy = isleyici.ortakBoy?.takeIf { isleyici.boyKilitli } ?: return
		if(boy != sonKayitliBoy)
		{
			sonKayitliBoy = boy
			ayarlar.ortakBoy = boy
		}
	}
}
