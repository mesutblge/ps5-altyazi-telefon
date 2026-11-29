// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Random
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Sanal telefonda (GitHub'da) çalışan deneme: sahte bir GTA karesine İngilizce altyazı ve görev
 * yazısı çizilir; uygulamanın okuma, seçme, çevirme ve çizme kısımları gerçek Android'de denenir.
 */
@RunWith(AndroidJUnit4::class)
class AltyaziCihazTesti
{
	companion object
	{
		private const val TAG = "AltyaziTest"
		private const val G = 1920
		private const val Y = 1080
		private const val KONUSMA_1 = "I told you we should have taken the"
		private const val KONUSMA_2 = "other car, but you never listen to me."
		private const val GOREV = "Follow the cop."
	}

	private val baglam get() = InstrumentationRegistry.getInstrumentation().targetContext

	private fun yaz(c: Canvas, metin: String, x: Float, tabanY: Float, boy: Float, sola: Boolean = false)
	{
		val p = Paint(Paint.ANTI_ALIAS_FLAG)
		p.textSize = boy
		p.typeface = Typeface.DEFAULT_BOLD
		p.textAlign = if(sola) Paint.Align.LEFT else Paint.Align.CENTER
		p.style = Paint.Style.STROKE
		p.strokeWidth = boy * 0.12f
		p.color = Color.BLACK
		c.drawText(metin, x, tabanY, p)
		p.style = Paint.Style.FILL
		p.color = Color.WHITE
		c.drawText(metin, x, tabanY, p)
	}

	/** Gökyüzü, binalar, sol altta yer adı; ortada iki satır altyazı ve en altta görev yazısı */
	private fun sahteKare(): Bitmap
	{
		val b = Bitmap.createBitmap(G, Y, Bitmap.Config.ARGB_8888)
		val c = Canvas(b)
		val zemin = Paint()
		zemin.shader = LinearGradient(0f, 0f, 0f, Y.toFloat(), 0xFF6A8CAF.toInt(), 0xFF2B2B2B.toInt(), Shader.TileMode.CLAMP)
		c.drawRect(0f, 0f, G.toFloat(), Y.toFloat(), zemin)
		val r = Random(7)
		val bina = Paint()
		for(i in 0 until 40)
		{
			bina.color = Color.rgb(40 + r.nextInt(90), 40 + r.nextInt(90), 40 + r.nextInt(90))
			val x = r.nextInt(G).toFloat()
			val w = 40f + r.nextInt(160)
			val h = 100f + r.nextInt(500)
			c.drawRect(x, Y - h, x + w, Y.toFloat(), bina)
		}
		val fs = 0.03f * Y
		yaz(c, "VICE CITY", 150f, 0.93f * Y, 28f, sola = true)
		yaz(c, KONUSMA_1, G / 2f, 0.88f * Y, fs)
		yaz(c, KONUSMA_2, G / 2f, 0.88f * Y + 1.3f * fs, fs)
		yaz(c, GOREV, G / 2f, 0.965f * Y, fs)
		return b
	}

	@Test
	fun okumaVeSecim()
	{
		val kare = sahteKare()
		val s = AltyaziMotoru.seritKutusu(G, Y)
		val serit = Bitmap.createBitmap(kare, s[0], s[1], s[2] - s[0], s[3] - s[1])
		val tanima = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
		val parcalar = AltyaziMotoru.seridiOku(tanima, serit)
		for(p in parcalar)
			Log.i(TAG, "OCR: ${p.metin} ${p.kutu} güven ${p.guven}")
		val isleyici = AltyaziIsleyici { "çeviri" }
		val bant = Kutu(s[0].toFloat(), s[1].toFloat(), s[2].toFloat(), s[3].toFloat())
		isleyici.kare(parcalar, bant, G.toFloat(), Y.toFloat(), 0L)
		val sonuc = isleyici.kare(parcalar, bant, G.toFloat(), Y.toFloat(), 200L).gosterimler
		Log.i(TAG, "Gösterimler: $sonuc")
		tanima.close()
		assertEquals("iki yazı beklenirdi: $sonuc", 2, sonuc.size)
		val konusma = sonuc.single { !it.gorev }
		val gorev = sonuc.single { it.gorev }
		val benzer1 = AltyaziSecici.benzerlik(konusma.ingilizce.lowercase(), "$KONUSMA_1 $KONUSMA_2".lowercase())
		val benzer2 = AltyaziSecici.benzerlik(gorev.ingilizce.lowercase(), GOREV.lowercase())
		Log.i(TAG, "Benzerlik: konuşma $benzer1, görev $benzer2")
		assertTrue("konuşma yanlış okundu: ${konusma.ingilizce}", benzer1 > 0.9f)
		assertTrue("görev yanlış okundu: ${gorev.ingilizce}", benzer2 > 0.9f)
	}

	@Test
	fun ceviri()
	{
		val dosya = File(baglam.cacheDir, "test-ceviri.json").also { it.delete() }
		val cevirmen = Cevirmen(dosya)
		val bitti = CountDownLatch(1)
		var sonuc: String? = null
		cevirmen.iste(listOf(GOREV)) { _, tr ->
			sonuc = tr
			bitti.countDown()
		}
		val geldi = bitti.await(40, TimeUnit.SECONDS)
		Log.i(TAG, "Çeviri: $sonuc, hata: ${cevirmen.sonHata}")
		cevirmen.kapat()
		assertTrue("çeviri gelmedi: ${cevirmen.sonHata}", geldi)
		assertTrue("çeviri boş ya da aynı: $sonuc", !sonuc.isNullOrBlank() && sonuc != GOREV)
	}

	/** Görünüm ağacında bu yazılı, tıklanabilir düğmeyi bulur */
	private fun dugmeBul(v: View, yazi: String): View?
	{
		if(v is TextView && v.isClickable && v.isShown && v.text.toString() == yazi)
			return v
		if(v is ViewGroup)
			for(i in 0 until v.childCount)
				dugmeBul(v.getChildAt(i), yazi)?.let { return it }
		return null
	}

	@Test
	fun kurulumRehberi()
	{
		baglam.getSharedPreferences("turkce_altyazi", 0).edit().clear().commit()
		val senaryo = ActivityScenario.launch(KurulumRehberi::class.java)
		for(yazi in listOf("Başlayalım", "Yaptım", "Var, devam", "Yaptım", "Yaptım", "Anladım"))
		{
			senaryo.onActivity { ekran ->
				val d = dugmeBul(ekran.window.decorView, yazi) ?: throw AssertionError("'$yazi' düğmesi bulunamadı")
				d.performClick()
			}
			Log.i(TAG, "Rehber: '$yazi' basıldı")
		}
		senaryo.onActivity { ekran ->
			assertTrue("son adım gelmedi", dugmeBul(ekran.window.decorView, "Kayda başla") != null)
		}
		senaryo.close()
	}

	@Test
	fun uctanUca()
	{
		val senaryo = ActivityScenario.launch(TestEkrani::class.java)
		val kare = sahteKare()
		val geldi = CountDownLatch(1)
		val son = AtomicReference<List<Gosterim>>(emptyList())
		var motor: AltyaziMotoru? = null
		senaryo.onActivity { ekran ->
			ekran.kare = kare
			motor = AltyaziMotoru(ekran, AltyaziAyarlari(ekran), { liste ->
				son.set(liste)
				Log.i(TAG, "Yayın: $liste")
				if(liste.size >= 2 && liste.all { it.turkce != null })
					geldi.countDown()
			}, { Log.i(TAG, "Durum: $it") })
			motor?.kaynakAyarla(ekran.yuzey, G, Y)
			motor?.baslat()
		}
		val tamam = geldi.await(150, TimeUnit.SECONDS)
		Log.i(TAG, "Uçtan uca sonuç ($tamam): ${son.get()}")

		// Telefon paneli ve üstüne yazan katman bu yazılarla çizilebilmeli
		senaryo.onActivity { ekran ->
			val ayarlar = AltyaziAyarlari(ekran)
			val panel = TelefonPaneli(ekran, ayarlar) {}
			val katman = UstuneKatman(ekran, ayarlar)
			val tam = ViewGroup.LayoutParams.MATCH_PARENT
			ekran.kok.addView(panel, FrameLayout.LayoutParams(tam, tam))
			ekran.kok.addView(katman, FrameLayout.LayoutParams(tam, tam))
			panel.goster(son.get())
			katman.goster(son.get())
			val tuval = Canvas(Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888))
			for(v in listOf<View>(panel, katman))
			{
				v.measure(View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY))
				v.layout(0, 0, 1600, 900)
				v.draw(tuval)
			}
			Log.i(TAG, "Panel ve katman çizildi")
		}
		motor?.kapat()
		senaryo.close()
		assertTrue("altyazı uçtan uca gelmedi: ${son.get()}", tamam)
	}
}
