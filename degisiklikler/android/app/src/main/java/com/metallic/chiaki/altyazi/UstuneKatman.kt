// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import kotlin.math.max
import kotlin.math.min

/**
 * "Oyunun üstüne yaz" modu: yayının görüntüsünün tam üstünde durur (video ile aynı boyda) ve
 * her İngilizce altyazının üstüne simsiyah bir kutu içinde Türkçesini yazar. İngilizce görünmez.
 *
 * Yazı boyu bütün altyazılarda aynıdır (oyunun altyazı boyundan, ayarla büyütülüp küçültülebilir).
 * Kutunun alt kenarı sabit yerde durur; Türkçe uzunsa kutu yukarı doğru büyür, gerekirse iki yana
 * genişler (yazı küçülmez). Satırlar dengeli bölünür (son satır tek kelime kalmasın).
 */
class UstuneKatman(context: Context, private val ayarlar: AltyaziAyarlari): View(context)
{
	companion object
	{
		/** OCR'ın satır kutusu yüksekliğinden yazı boyuna */
		private const val YAZI_ORANI = 0.80f
	}

	private var liste: List<Gosterim> = emptyList()
	/** Sol üst köşede kısa süre görünen uyarı (çeviri/okuma sorunu), yoksa null */
	private var uyari: String? = null
	private val uyariSil = Runnable {
		uyari = null
		invalidate()
	}
	private val uyariYazisi = TextPaint(Paint.ANTI_ALIAS_FLAG).also {
		it.color = 0xFFFFD54A.toInt()
		it.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
	}
	private val uyariZemini = Paint().also { it.color = 0xCC000000.toInt() }
	private val zemin = Paint().also {
		it.color = Color.BLACK
		it.style = Paint.Style.FILL
	}
	private val yazi = TextPaint(Paint.ANTI_ALIAS_FLAG).also {
		it.color = Color.WHITE
		it.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
	}

	init
	{
		setWillNotDraw(false)
		isClickable = false
		isFocusable = false
		importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
	}

	/** Motorun durum bilgisi: sadece sorun bildirenler köşede birkaç saniye görünür */
	fun durum(bilgi: String)
	{
		if(!(bilgi.contains("yapılamadı") || bilgi.contains("hatası")))
			return
		uyari = "Türkçe altyazı: $bilgi"
		removeCallbacks(uyariSil)
		postDelayed(uyariSil, 6000)
		invalidate()
	}

	fun goster(yeni: List<Gosterim>)
	{
		liste = yeni.filter { it.turkce != null }
		invalidate()
	}

	private fun duzen(metin: String, genislik: Int): StaticLayout =
		StaticLayout.Builder.obtain(metin, 0, metin.length, yazi, max(1, genislik))
			.setAlignment(Layout.Alignment.ALIGN_CENTER)
			.setIncludePad(false)
			.setLineSpacing(0f, 1.0f)
			.build()

	private fun enGenisSatir(d: StaticLayout): Float
	{
		var w = 0f
		for(i in 0 until d.lineCount)
			w = max(w, d.getLineWidth(i))
		return w
	}

	/** En geniş [enCok] içinde, satır sayısını artırmadan en dar düzen: satırlar dengeli olur */
	private fun dengeliDuzen(metin: String, enCok: Int): StaticLayout
	{
		val ilk = duzen(metin, enCok)
		val satir = ilk.lineCount
		if(satir <= 1)
			return ilk
		var alt = max(1, enCok / satir / 2)
		var ust = enCok
		var enIyi = ilk
		while(ust - alt > 4)
		{
			val orta = (alt + ust) / 2
			val d = duzen(metin, orta)
			if(d.lineCount <= satir)
			{
				enIyi = d
				ust = orta
			}
			else
				alt = orta
		}
		return enIyi
	}

	override fun onDraw(canvas: Canvas)
	{
		super.onDraw(canvas)
		val g = width.toFloat()
		val y = height.toFloat()
		if(g <= 0f || y <= 0f)
			return
		uyari?.let { u ->
			uyariYazisi.textSize = (0.022f * y).coerceAtLeast(12f)
			val w = uyariYazisi.measureText(u)
			val p = 0.4f * uyariYazisi.textSize
			canvas.drawRect(0.01f * g, 0.015f * y, 0.01f * g + w + 2 * p, 0.015f * y + uyariYazisi.textSize + 2 * p, uyariZemini)
			canvas.drawText(u, 0.01f * g + p, 0.015f * y + p + uyariYazisi.textSize * 0.85f, uyariYazisi)
		}
		val kaydirma = ayarlar.ustuneKaydirma * y
		val carpan = ayarlar.ustuneCarpan
		for(o in liste)
		{
			val tr = o.turkce ?: continue
			val fs = (o.satirBoyu * y * YAZI_ORANI * carpan).coerceIn(9f, 0.09f * y)
			yazi.textSize = fs
			val ex0 = o.kutu.x0 * g
			val ex1 = o.kutu.x1 * g
			val ey0 = o.kutu.y0 * y + kaydirma
			val ey1 = o.kutu.y1 * y + kaydirma
			val orta = (ex0 + ex1) / 2f
			val pay = 0.32f * fs
			// Türkçe en çok ekranın %88'i genişliğinde (ortadan iki yana); İngilizceden dar olmaz
			val enCok = min(0.96f * g, max(ex1 - ex0, 0.88f * g))
			val d = dengeliDuzen(tr, (enCok - 2 * pay).toInt())
			val yaziG = enGenisSatir(d)
			val kutuG = min(g, max(ex1 - ex0 + 0.4f * fs, yaziG + 2 * pay))
			var kx0 = orta - kutuG / 2f
			if(kx0 < 0f)
				kx0 = 0f
			if(kx0 + kutuG > g)
				kx0 = g - kutuG
			// Alt kenar sabit: İngilizcenin altından biraz aşağıda (kuyruklu harfler de örtülsün)
			val kutuAlt = min(y, ey1 + 0.22f * fs)
			val kutuY = max(ey1 - ey0 + 0.4f * fs, d.height + 1.4f * pay)
			val kutuUst = max(0f, kutuAlt - kutuY - 0.12f * fs)
			canvas.drawRect(kx0, kutuUst, kx0 + kutuG, kutuAlt, zemin)
			canvas.save()
			canvas.translate(kx0 + (kutuG - d.width) / 2f, kutuUst + (kutuAlt - kutuUst - d.height) / 2f)
			d.draw(canvas)
			canvas.restore()
		}
	}
}
