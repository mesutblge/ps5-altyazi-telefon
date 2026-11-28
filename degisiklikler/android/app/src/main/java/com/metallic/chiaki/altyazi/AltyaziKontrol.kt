// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Display
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.metallic.chiaki.altyazi.AltyaziAyarlari.Mod
import com.metallic.chiaki.common.isSamsungDex

/**
 * Yayın ekranına (StreamActivity) Türkçe altyazıyı ekler: telefon ekranı paneli, oyunun üstüne
 * yazan katman, okuma motoru ve ayar menüsü.
 *
 * @param kok yayın ekranının kök görünümü; panel [panelSirasi] sırasına eklenir (ipuçlarının ve
 *   menünün altına, yayının ve dokunmatik kontrollerin üstüne)
 * @param videoKatmani videonun durduğu, video ile aynı boydaki görünüm; üstüne yazan katman buraya eklenir
 * @param ustCubuk çift dokununca (DeX'te fare oynayınca) görünen kontrol katmanı; "Türkçe altyazı" düğmesi buraya eklenir
 * @param sesKis oyunun sesini telefonda kıs (true) ya da aç
 * @param menuKapandi menü kapanınca (tam ekranı geri getirmek için)
 */
class AltyaziKontrol(
	private val activity: AppCompatActivity,
	kok: FrameLayout,
	videoKatmani: FrameLayout,
	ustCubuk: ConstraintLayout,
	panelSirasi: Int,
	private val sesKis: (Boolean) -> Unit,
	private val menuKapandi: () -> Unit
)
{
	val ayarlar = AltyaziAyarlari(activity)
	private val panel = TelefonPaneli(activity, ayarlar) { menuyuAc() }
	private val katman = UstuneKatman(activity, ayarlar)
	private val motor = AltyaziMotoru(activity.applicationContext, ayarlar, this::goster, this::durumYaz)
	/** Yayın ekranı görünür (onStart ile onStop arası) */
	private var acik = false
	/** Şu an uygulanan mod (otomatikte telefonun TV'ye bağlı olup olmadığına göre) */
	private var uygulanan: Mod? = null

	/** Kablo takılıp çıkarılınca, DeX açılıp kapanınca otomatik mod kendini ayarlar */
	private val ekranDinleyici = object: DisplayManager.DisplayListener
	{
		override fun onDisplayAdded(displayId: Int) = otomatikKontrol()
		override fun onDisplayRemoved(displayId: Int) = otomatikKontrol()
		override fun onDisplayChanged(displayId: Int) = otomatikKontrol()
	}

	/** Ekranlar değişince (sık olur: yenileme hızı vb.) sadece mod gerçekten değiştiyse uygular */
	private fun otomatikKontrol()
	{
		if(etkinMod() != uygulanan)
			moduUygula()
	}

	init
	{
		val tam = ViewGroup.LayoutParams.MATCH_PARENT
		kok.addView(panel, panelSirasi.coerceIn(0, kok.childCount), FrameLayout.LayoutParams(tam, tam))
		videoKatmani.addView(katman, FrameLayout.LayoutParams(tam, tam))
		ustCubuk.addView(menuDugmesi(), ConstraintLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
			val dp = activity.resources.displayMetrics.density
			it.topToTop = ConstraintLayout.LayoutParams.PARENT_ID
			it.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
			it.topMargin = (12 * dp).toInt()
			it.marginEnd = (12 * dp).toInt()
		})
		moduUygula()
	}

	private fun goster(liste: List<Gosterim>)
	{
		panel.goster(liste)
		katman.goster(liste)
	}

	private fun durumYaz(bilgi: String)
	{
		panel.durumYaz(bilgi)
		katman.durum(bilgi)
	}

	private fun menuDugmesi() = TextView(activity).also {
		val dp = activity.resources.displayMetrics.density
		it.text = "Türkçe altyazı"
		it.setTextColor(0xFFFFFFFF.toInt())
		it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
		it.setPadding((14 * dp).toInt(), (8 * dp).toInt(), (14 * dp).toInt(), (8 * dp).toInt())
		it.background = GradientDrawable().also { d ->
			d.cornerRadius = 10 * dp
			d.setColor(0xCC202020.toInt())
		}
		it.isClickable = true
		it.isFocusable = true
		it.setOnClickListener { menuyuAc() }
	}

	/** Görüntünün geldiği görünüm (normal ya da gölgelendiricili) ve videonun boyu */
	fun kaynakAyarla(view: SurfaceView, genislik: Int, yukseklik: Int) = motor.kaynakAyarla(view, genislik, yukseklik)

	fun basla()
	{
		acik = true
		activity.getSystemService(DisplayManager::class.java)?.registerDisplayListener(ekranDinleyici, Handler(Looper.getMainLooper()))
		if(etkinMod() != Mod.KAPALI)
			motor.baslat()
		otomatikKontrol()
	}

	fun dur()
	{
		acik = false
		activity.getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(ekranDinleyici)
		motor.durdur()
		panel.temizle()
	}

	/** Telefon bir TV'ye ya da monitöre bağlı mı: DeX, HDMI kablo ya da kablosuz ekran yansıtma */
	private fun tvyeBagli(): Boolean
	{
		if(activity.isSamsungDex())
			return true
		@Suppress("DEPRECATION")
		val ekran = if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activity.display?.displayId else activity.windowManager.defaultDisplay.displayId
		if(ekran != null && ekran != Display.DEFAULT_DISPLAY)
			return true
		val dm = activity.getSystemService(DisplayManager::class.java) ?: return false
		return dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
			.any { it.displayId != Display.DEFAULT_DISPLAY && it.state == Display.STATE_ON }
	}

	/** Ayardaki mod; otomatikse telefonun TV'ye bağlı olup olmadığına göre */
	private fun etkinMod(): Mod = when(val mod = ayarlar.mod)
	{
		Mod.OTOMATIK -> if(tvyeBagli()) Mod.USTUNE else Mod.TELEFON
		else -> mod
	}

	fun kapat() = motor.kapat()

	/** Yayın bağlanınca bir kez gösterilecek kısa bilgi */
	fun ipucu(): String = when(etkinMod())
	{
		Mod.TELEFON -> "Türkçe altyazı bu ekranda çıkacak. Ayarlar için sağ üstteki düğmeye bas."
		Mod.USTUNE -> "Türkçe altyazı İngilizcenin üstüne yazılacak. Ayarlar için ekrana uzun bas."
		Mod.KAPALI -> "Türkçe altyazı kapalı. Açmak için ekrana uzun bas."
		Mod.OTOMATIK -> ""
	}

	private fun moduUygula()
	{
		val mod = etkinMod()
		if(mod != uygulanan && uygulanan != null && ayarlar.mod == Mod.OTOMATIK)
			durumYaz(if(mod == Mod.USTUNE) "TV'ye bağlandı: Türkçe oyunun üstüne yazılıyor" else "Türkçe telefon ekranında")
		uygulanan = mod
		panel.visibility = if(mod == Mod.TELEFON) View.VISIBLE else View.GONE
		katman.visibility = if(mod == Mod.USTUNE) View.VISIBLE else View.GONE
		// Telefon ekranı modunda oyun TV'de, sesi de TV'den geliyor: telefonda ikinci kez çalmasın
		sesKis(mod == Mod.TELEFON && !ayarlar.telefondaSes)
		panel.boyutlariUygula()
		katman.invalidate()
		if(mod == Mod.KAPALI)
		{
			motor.durdur()
			panel.temizle()
		}
		else if(acik)
			motor.baslat()
	}

	private fun modAdi(mod: Mod) = when(mod)
	{
		Mod.OTOMATIK -> "Otomatik (kablo takılıyken TV'de oyunun üstünde, değilken telefonda)"
		Mod.USTUNE -> "Oyunun üstünde (kablo / DeX ile TV'de)"
		Mod.TELEFON -> "Telefon ekranında (oyun TV'de)"
		Mod.KAPALI -> "Kapalı"
	}

	fun menuyuAc()
	{
		val mod = etkinMod()
		val secenekler = mutableListOf<Pair<String, () -> Unit>>()
		val nerede = if(ayarlar.mod == Mod.OTOMATIK)
			"Türkçe nerede: Otomatik (şu an ${if(mod == Mod.USTUNE) "TV'de oyunun üstünde" else "telefon ekranında"})"
		else
			"Türkçe nerede: ${modAdi(mod)}"
		secenekler += nerede to { modSec() }
		when(mod)
		{
			Mod.USTUNE ->
			{
				secenekler += "Yazıyı büyüt" to { ayarlar.ustuneCarpan = ayarlar.ustuneCarpan + 0.1f; moduUygula(); menuyuAc() }
				secenekler += "Yazıyı küçült" to { ayarlar.ustuneCarpan = ayarlar.ustuneCarpan - 0.1f; moduUygula(); menuyuAc() }
				secenekler += "Kutuları yukarı kaydır" to { ayarlar.ustuneKaydirma = ayarlar.ustuneKaydirma - 0.003f; moduUygula(); menuyuAc() }
				secenekler += "Kutuları aşağı kaydır" to { ayarlar.ustuneKaydirma = ayarlar.ustuneKaydirma + 0.003f; moduUygula(); menuyuAc() }
				secenekler += "Boy ve yeri sıfırla" to { ayarlar.ustuneCarpan = 1f; ayarlar.ustuneKaydirma = 0f; moduUygula(); menuyuAc() }
			}
			Mod.TELEFON ->
			{
				secenekler += "Yazıyı büyüt" to { ayarlar.yaziBoyu = ayarlar.yaziBoyu + 2; moduUygula(); menuyuAc() }
				secenekler += "Yazıyı küçült" to { ayarlar.yaziBoyu = ayarlar.yaziBoyu - 2; moduUygula(); menuyuAc() }
				secenekler += "İngilizcesini de göster: ${if(ayarlar.ingilizceGoster) "Açık" else "Kapalı"}" to {
					ayarlar.ingilizceGoster = !ayarlar.ingilizceGoster
					moduUygula()
				}
				secenekler += "Oyunun sesi telefonda da çalsın: ${if(ayarlar.telefondaSes) "Açık" else "Kapalı"}" to {
					ayarlar.telefondaSes = !ayarlar.telefondaSes
					moduUygula()
				}
			}
			Mod.KAPALI, Mod.OTOMATIK -> {}
		}
		MaterialAlertDialogBuilder(activity)
			.setTitle("Türkçe altyazı")
			.setItems(secenekler.map { it.first }.toTypedArray()) { _, i -> secenekler[i].second() }
			.setNegativeButton("Kapat", null)
			.setOnDismissListener { menuKapandi() }
			.show()
	}

	private fun modSec()
	{
		val modlar = arrayOf(Mod.OTOMATIK, Mod.USTUNE, Mod.TELEFON, Mod.KAPALI)
		MaterialAlertDialogBuilder(activity)
			.setTitle("Türkçe altyazı nerede çıksın?")
			.setSingleChoiceItems(modlar.map { modAdi(it) }.toTypedArray(), modlar.indexOf(ayarlar.mod)) { d, i ->
				ayarlar.mod = modlar[i]
				moduUygula()
				d.dismiss()
			}
			.setNegativeButton("Vazgeç", null)
			.setOnDismissListener { menuKapandi() }
			.show()
	}
}
