// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.TextViewCompat
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Telefon ekranı modu: oyun TV'de oynanır, telefon TV'nin altında durur ve Türkçe altyazıyı
 * simsiyah zeminde büyük beyaz yazıyla gösterir. Görev/ipucu yazısı ("Polisi takip et.") sarı,
 * altta. Yazıların yeri sabittir (kaymaz); uzun yazı sığmazsa kendiliğinden biraz küçülür.
 */
class TelefonPaneli(context: Context, private val ayarlar: AltyaziAyarlari, private val ayarlariAc: () -> Unit): FrameLayout(context)
{
	companion object
	{
		/** Altyazı ekrandan kalkınca bir sonraki gelene kadar bu kadar daha durur (göz kırpmasın) */
		private const val KALMA_MS = 1200L
		private const val SARI = 0xFFFFD54A.toInt()
		private const val GRI = 0xFF9A9A9A.toInt()
		private const val SOLUK = 0xFF4A4A4A.toInt()
	}

	private val ana = Handler(Looper.getMainLooper())
	private val dp = resources.displayMetrics.density

	private val konusma = yazi(Color.WHITE, Typeface.create("sans-serif-medium", Typeface.NORMAL))
	private val konusmaEn = yazi(GRI, Typeface.create("sans-serif", Typeface.ITALIC))
	private val gorev = yazi(SARI, Typeface.create("sans-serif-medium", Typeface.NORMAL))
	private val gorevEn = yazi(GRI, Typeface.create("sans-serif", Typeface.ITALIC))
	private val durumYazisi = TextView(context).also {
		it.setTextColor(SOLUK)
		it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
		it.setSingleLine(true)
	}

	private var hicGosterilmedi = true
	private val konusmaSil = Runnable { konusmaYaz(null, null) }
	private val gorevSil = Runnable { gorevYaz(null, null) }

	init
	{
		setBackgroundColor(Color.BLACK)
		// Dokunuşlar alttaki yayına geçsin (çift dokunma menüyü açar); düğmeler kendi dokunuşunu alır
		isClickable = false
		isFocusable = false

		val sutun = LinearLayout(context).also {
			it.orientation = LinearLayout.VERTICAL
			it.setPadding((24 * dp).roundToInt(), (44 * dp).roundToInt(), (24 * dp).roundToInt(), (12 * dp).roundToInt())
		}
		sutun.addView(konusma, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 6f))
		sutun.addView(konusmaEn, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
		sutun.addView(gorev, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 2.2f).also { it.topMargin = (8 * dp).roundToInt() })
		sutun.addView(gorevEn, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 0.8f))
		addView(sutun, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

		addView(durumYazisi, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START).also {
			it.leftMargin = (12 * dp).roundToInt()
			it.topMargin = (10 * dp).roundToInt()
		})

		val dugmeler = LinearLayout(context).also { it.orientation = LinearLayout.HORIZONTAL }
		dugmeler.addView(dugme("A−") { boyDegistir(-2) })
		dugmeler.addView(dugme("A+") { boyDegistir(+2) })
		dugmeler.addView(dugme("Ayarlar") { ayarlariAc() })
		addView(dugmeler, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).also {
			it.rightMargin = (8 * dp).roundToInt()
			it.topMargin = (6 * dp).roundToInt()
		})

		boyutlariUygula()
		konusmaYaz(null, null)
		gorevYaz(null, null)
	}

	private fun yazi(renk: Int, yaziTipi: Typeface?) = AppCompatTextView(context).also {
		it.setTextColor(renk)
		it.typeface = yaziTipi
		it.gravity = Gravity.CENTER
		it.includeFontPadding = false
		it.setLineSpacing(0f, 1.05f)
	}

	private fun dugme(metin: String, tikla: () -> Unit) = TextView(context).also {
		it.text = metin
		it.setTextColor(0xFFB0B0B0.toInt())
		it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
		val p = (10 * dp).roundToInt()
		it.setPadding(p, (6 * dp).roundToInt(), p, (6 * dp).roundToInt())
		it.background = GradientDrawable().also { d ->
			d.cornerRadius = 8 * dp
			d.setColor(0xFF1C1C1C.toInt())
		}
		it.isClickable = true
		it.isFocusable = true
		it.setOnClickListener { tikla() }
		it.layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).also { lp ->
			lp.leftMargin = (6 * dp).roundToInt()
		}
	}

	private fun boyDegistir(fark: Int)
	{
		ayarlar.yaziBoyu = ayarlar.yaziBoyu + fark
		boyutlariUygula()
		durumYaz("Yazı boyu: ${ayarlar.yaziBoyu}")
	}

	/** Yazılar en çok seçilen boyda; sığmazsa kendiliğinden küçülür (alan sabit, yazı kaymaz) */
	fun boyutlariUygula()
	{
		val boy = ayarlar.yaziBoyu
		fun sigdir(tv: TextView, enCok: Int)
		{
			val enAz = max(10, minOf(14, enCok - 1))
			TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(tv, enAz, max(enAz + 1, enCok), 1, TypedValue.COMPLEX_UNIT_SP)
		}
		sigdir(konusma, boy)
		sigdir(gorev, (boy * 0.78f).roundToInt())
		sigdir(konusmaEn, (boy * 0.5f).roundToInt())
		sigdir(gorevEn, (boy * 0.45f).roundToInt())
		val ingilizce = ayarlar.ingilizceGoster
		konusmaEn.visibility = if(ingilizce) View.VISIBLE else View.INVISIBLE
		gorevEn.visibility = if(ingilizce) View.VISIBLE else View.INVISIBLE
	}

	fun durumYaz(metin: String)
	{
		durumYazisi.text = metin
	}

	/** Motorun son karede gösterdiği yazılar */
	fun goster(liste: List<Gosterim>)
	{
		val cevrilmis = liste.filter { it.turkce != null }
		val konusmalar = cevrilmis.filter { !it.gorev }
		val gorevler = cevrilmis.filter { it.gorev }
		if(konusmalar.isNotEmpty())
		{
			ana.removeCallbacks(konusmaSil)
			konusmaYaz(konusmalar.joinToString("\n") { it.turkce!! }, konusmalar.joinToString("\n") { it.ingilizce })
		}
		else if(konusma.text.isNotEmpty())
		{
			ana.removeCallbacks(konusmaSil)
			ana.postDelayed(konusmaSil, KALMA_MS)
		}
		if(gorevler.isNotEmpty())
		{
			ana.removeCallbacks(gorevSil)
			gorevYaz(gorevler.joinToString("\n") { it.turkce!! }, gorevler.joinToString("\n") { it.ingilizce })
		}
		else if(gorev.text.isNotEmpty())
		{
			ana.removeCallbacks(gorevSil)
			ana.postDelayed(gorevSil, KALMA_MS)
		}
	}

	private fun konusmaYaz(tr: String?, en: String?)
	{
		if(tr != null)
			hicGosterilmedi = false
		if(tr == null && hicGosterilmedi)
		{
			// henüz hiç altyazı gelmedi: ne olduğunu söyleyen soluk bir yazı
			konusma.setTextColor(SOLUK)
			konusma.text = "Türkçe altyazı burada çıkacak.\nOyunda biri konuşunca gelir."
		}
		else
		{
			konusma.setTextColor(Color.WHITE)
			if(konusma.text.toString() != (tr ?: ""))
				konusma.text = tr ?: ""
		}
		konusmaEn.text = en ?: ""
	}

	private fun gorevYaz(tr: String?, en: String?)
	{
		if(gorev.text.toString() != (tr ?: ""))
			gorev.text = tr ?: ""
		gorevEn.text = en ?: ""
	}

	fun temizle()
	{
		ana.removeCallbacks(konusmaSil)
		ana.removeCallbacks(gorevSil)
		konusmaYaz(null, null)
		gorevYaz(null, null)
	}
}
