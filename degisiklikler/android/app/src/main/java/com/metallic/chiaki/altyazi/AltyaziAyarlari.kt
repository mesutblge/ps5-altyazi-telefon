// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.content.Context

/** Türkçe altyazı ayarları (telefonda saklanır) */
class AltyaziAyarlari(context: Context)
{
	enum class Mod
	{
		/** Telefon TV'ye bağlıyken (kablo, DeX, ekran yansıtma) oyunun üstüne, değilken telefon ekranına */
		OTOMATIK,
		/** Oyun TV'de (PS5'in kendi HDMI'ı); Türkçe altyazı telefonun ekranında, büyük yazıyla */
		TELEFON,
		/** Oyun telefondan TV'ye (USB-C–HDMI kablo / DeX); Türkçe, İngilizcenin tam üstüne yazılır */
		USTUNE,
		KAPALI
	}

	companion object
	{
		const val YAZI_BOYU_VARSAYILAN = 34
		const val YAZI_BOYU_EN_AZ = 16
		const val YAZI_BOYU_EN_COK = 72
		const val CARPAN_EN_AZ = 0.6f
		const val CARPAN_EN_COK = 1.8f
	}

	private val sp = context.getSharedPreferences("turkce_altyazi", Context.MODE_PRIVATE)

	var mod: Mod
		get() = Mod.values().firstOrNull { it.name == sp.getString("mod", null) } ?: Mod.OTOMATIK
		set(value) = sp.edit().putString("mod", value.name).apply()

	/** Telefon ekranı modunda yazı boyu (sp) */
	var yaziBoyu: Int
		get() = sp.getInt("yazi_boyu", YAZI_BOYU_VARSAYILAN).coerceIn(YAZI_BOYU_EN_AZ, YAZI_BOYU_EN_COK)
		set(value) = sp.edit().putInt("yazi_boyu", value.coerceIn(YAZI_BOYU_EN_AZ, YAZI_BOYU_EN_COK)).apply()

	/** Üstüne yazma modunda yazı boyu çarpanı (oyunun altyazı boyuna göre) */
	var ustuneCarpan: Float
		get() = sp.getFloat("ustune_carpan", 1f).coerceIn(CARPAN_EN_AZ, CARPAN_EN_COK)
		set(value) = sp.edit().putFloat("ustune_carpan", value.coerceIn(CARPAN_EN_AZ, CARPAN_EN_COK)).apply()

	/** Üstüne yazma modunda kutuları aşağı/yukarı kaydırma (karenin yüksekliğine oranla) */
	var ustuneKaydirma: Float
		get() = sp.getFloat("ustune_kaydirma", 0f).coerceIn(-0.1f, 0.1f)
		set(value) = sp.edit().putFloat("ustune_kaydirma", value.coerceIn(-0.1f, 0.1f)).apply()

	/** Türkçenin altında İngilizcesi de küçük yazılsın mı (telefon ekranı modu) */
	var ingilizceGoster: Boolean
		get() = sp.getBoolean("ingilizce_goster", false)
		set(value) = sp.edit().putBoolean("ingilizce_goster", value).apply()

	/** Telefon ekranı modunda oyunun sesi telefonda da çalsın mı (normalde ses TV'den gelir) */
	var telefondaSes: Boolean
		get() = sp.getBoolean("telefonda_ses", false)
		set(value) = sp.edit().putBoolean("telefonda_ses", value).apply()

	/** Oyunun altyazı satır yüksekliği (karenin yüksekliğine oranla), önceki oynayışlardan öğrenilen */
	var ortakBoy: Float?
		get() = sp.getFloat("ortak_boy", 0f).takeIf { it > 0f }
		set(value) = sp.edit().putFloat("ortak_boy", value ?: 0f).apply()

	/** Kurulum rehberi bir kez sonuna kadar gösterildi ya da kapatıldı (sonra menüden açılır) */
	var kurulumGosterildi: Boolean
		get() = sp.getBoolean("kurulum_gosterildi", false)
		set(value) = sp.edit().putBoolean("kurulum_gosterildi", value).apply()

	/** Rehberde kalınan adım (tarayıcıya gidip dönünce kaldığı yerden devam etsin) */
	var kurulumAdimi: Int
		get() = sp.getInt("kurulum_adimi", 0)
		set(value) = sp.edit().putInt("kurulum_adimi", value).apply()

	/** İlk açılışta kısa kullanım bilgisi bir kez gösterilir */
	var bilgiGosterildi: Boolean
		get() = sp.getBoolean("bilgi_gosterildi", false)
		set(value) = sp.edit().putBoolean("bilgi_gosterildi", value).apply()
}
