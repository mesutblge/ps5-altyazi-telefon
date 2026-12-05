// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import kotlin.math.roundToInt

/**
 * İlk açılışta adım adım kurulum rehberi: oyunda altyazıyı açmak, ikinci PSN hesabı, hesabı PS5'e
 * eklemek, Uzaktan Oynatma ayarı, telefonu PS5'e kaydetmek ve oynamak. Her adımda ne yapılacağı
 * yazar; yapınca "Yaptım"a basılır. Ana ekrandaki menüden tekrar açılabilir.
 */
class KurulumRehberi: AppCompatActivity()
{
	companion object
	{
		/** Ana ekran menüsündeki "Kurulum rehberi" öğesinin kimliği */
		const val MENU_ID = 0x5A17

		private const val HESAP_ACMA = "https://www.playstation.com/support/account/create-account-for-psn/"

		private const val HOSGELDIN = 0
		private const val OYUN_ALTYAZISI = 1
		private const val HESAP_SOR = 2
		private const val HESAP_AC = 3
		private const val PS5_KULLANICI = 4
		private const val UZAKTAN_OYNATMA = 5
		private const val KAYIT = 6
		private const val OYNA = 7
		private const val ADIM_SAYISI = 8
	}

	private class Adim(
		val baslik: String,
		val metin: String,
		val yardim: String?,
		/** İlki ana düğme */
		val dugmeler: List<Pair<String, () -> Unit>>
	)

	private lateinit var ayarlar: AltyaziAyarlari
	private lateinit var sayac: TextView
	private lateinit var baslik: TextView
	private lateinit var metin: TextView
	private lateinit var yardim: TextView
	private lateinit var yardimDugmesi: MaterialButton
	private lateinit var dugmeler: LinearLayout
	private lateinit var kaydirma: ScrollView
	private var adim = HOSGELDIN

	private fun dp(x: Int) = (x * resources.displayMetrics.density).roundToInt()

	override fun onCreate(savedInstanceState: Bundle?)
	{
		super.onCreate(savedInstanceState)
		ayarlar = AltyaziAyarlari(this)
		adim = ayarlar.kurulumAdimi.coerceIn(0, ADIM_SAYISI - 1)

		val sutun = LinearLayout(this).also {
			it.orientation = LinearLayout.VERTICAL
			it.setPadding(dp(24), dp(28), dp(24), dp(24))
		}
		val ust = LinearLayout(this).also { it.orientation = LinearLayout.HORIZONTAL; it.gravity = Gravity.CENTER_VERTICAL }
		sayac = TextView(this).also {
			it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
			it.setTextColor(0xFFFFD54A.toInt())
		}
		ust.addView(sayac, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
		ust.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).also {
			it.text = "Rehberi kapat"
			it.setOnClickListener { bitir() }
		})
		sutun.addView(ust)

		baslik = TextView(this).also {
			it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
			it.setTypeface(it.typeface, android.graphics.Typeface.BOLD)
			it.setPadding(0, dp(8), 0, dp(16))
		}
		sutun.addView(baslik)
		metin = TextView(this).also {
			it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
			it.setLineSpacing(0f, 1.25f)
		}
		sutun.addView(metin)
		yardimDugmesi = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).also {
			it.text = "Nasıl yapılır? (yardım)"
			it.setOnClickListener {
				yardim.visibility = if(yardim.visibility == View.VISIBLE) View.GONE else View.VISIBLE
				if(yardim.visibility == View.VISIBLE)
					kaydirma.post { kaydirma.smoothScrollTo(0, yardim.top) }
			}
		}
		sutun.addView(yardimDugmesi, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
			it.topMargin = dp(12)
		})
		yardim = TextView(this).also {
			it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
			it.setLineSpacing(0f, 1.2f)
			it.setTextColor(0xFFC8C8C8.toInt())
			it.setPadding(dp(12), dp(8), dp(12), dp(8))
			it.setBackgroundColor(0xFF1E1E1E.toInt())
		}
		sutun.addView(yardim)
		dugmeler = LinearLayout(this).also { it.orientation = LinearLayout.VERTICAL }
		sutun.addView(dugmeler, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
			it.topMargin = dp(28)
		})

		kaydirma = ScrollView(this).also {
			it.isFillViewport = true
			it.fitsSystemWindows = true
			it.addView(sutun)
		}
		setContentView(kaydirma)

		onBackPressedDispatcher.addCallback(this, object: OnBackPressedCallback(true)
		{
			override fun handleOnBackPressed()
			{
				if(adim > HOSGELDIN)
					git(if(adim == PS5_KULLANICI) HESAP_SOR else adim - 1)
				else
					bitir()
			}
		})
		goster()
	}

	private fun git(yeni: Int)
	{
		adim = yeni.coerceIn(0, ADIM_SAYISI - 1)
		ayarlar.kurulumAdimi = adim
		goster()
	}

	private fun bitir()
	{
		ayarlar.kurulumGosterildi = true
		ayarlar.kurulumAdimi = HOSGELDIN
		finish()
	}

	private fun tarayicidaAc(adres: String)
	{
		try
		{
			startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adres)))
		}
		catch(e: Exception)
		{
			metin.append("\n\nTarayıcı açılamadı. Bu adresi elle aç:\n$adres")
		}
	}

	private fun adimBilgisi(no: Int): Adim = when(no)
	{
		HOSGELDIN -> Adim(
			"Hoş geldin 👋",
			"Bu uygulama PS5 oyunlarındaki İngilizce altyazıyı okuyup Türkçeye çevirir.\n\n" +
				"Kurulum bir kere yapılır, 10-15 dakika sürer. Her adımda ne yapacağını yazacağım. " +
				"Yapınca \"Yaptım\"a bas, sonraki adıma geçeriz.\n\n" +
				"Gerekenler:\n" +
				"• PS5 ve bu telefon aynı Wi-Fi ağında\n" +
				"• İkinci (ücretsiz) bir PSN hesabı; yoksa birlikte açacağız\n" +
				"• Çeviri için internet",
			null,
			listOf("Başlayalım" to { git(OYUN_ALTYAZISI) }))
		OYUN_ALTYAZISI -> Adim(
			"Oyunda altyazıyı aç",
			"Uygulama, oyunun kendi İngilizce altyazısını okuyup çeviriyor. O yüzden oyunda altyazı açık olmalı.\n\n" +
				"Oyunun ayarlarında Altyazılar (Subtitles) seçeneğini Açık yap.",
			"Altyazı ayarı oyunlarda genelde Ayarlar → Ekran (Display), Ses (Audio) ya da Dil (Language) " +
				"bölümündedir. İstersen PS5'in kendi ayarında da açabilirsin: Ayarlar → Erişilebilirlik → " +
				"Altyazılar. Altyazı arka planı ya da büyük yazı seçeneği varsa açmak okumayı kolaylaştırır.",
			listOf("Yaptım" to { git(HESAP_SOR) }))
		HESAP_SOR -> Adim(
			"İkinci PSN hesabı",
			"Telefon PS5'e ikinci bir hesapla bağlanıp sadece izleyecek. Sen oyunu her zamanki gibi kendi " +
				"hesabınla, kolla oynayacaksın.\n\n" +
				"Neden ikinci hesap: Aynı hesap kullanılırsa PS5 kolu kilitliyor ve kola dokununca bağlantı kopuyor.\n\n" +
				"Ana hesabından farklı, ikinci bir PSN hesabın var mı?",
			null,
			listOf(
				"Var, devam" to { git(PS5_KULLANICI) },
				"Yok, açalım" to {
					tarayicidaAc(HESAP_ACMA)
					git(HESAP_AC)
				}))
		HESAP_AC -> Adim(
			"İkinci hesabı aç",
			"Tarayıcıda PlayStation'ın hesap açma sayfasını açtım.\n\n" +
				"1. \"Hesap oluştur\"a bas.\n" +
				"2. Ana hesabından FARKLI bir e-posta adresi kullan. Her e-postayla tek hesap açılabiliyor.\n" +
				"3. Ücretsiz, kart istemez. E-postana gelen onay linkine de tıkla.\n\n" +
				"Bitince bu uygulamaya geri dön.",
			"İkinci bir e-postan yoksa Gmail'den birkaç dakikada yenisini açabilirsin. Hesap açarken doğum " +
				"tarihini 18 yaşından büyük girmek gerekiyor, yoksa çocuk hesabı açılır ve Uzaktan Oynatma kısıtlanabilir.",
			listOf(
				"Hesap hazır" to { git(PS5_KULLANICI) },
				"Sayfayı tekrar aç" to { tarayicidaAc(HESAP_ACMA) }))
		PS5_KULLANICI -> Adim(
			"İkinci hesabı PS5'e ekle",
			"Şimdi PS5'in başına geç:\n\n" +
				"1. Ana ekranda sağ üstteki profil resmine bas → Kullanıcı Değiştir → Kullanıcı Ekle.\n" +
				"2. \"Başlayın\"ı seç ve ikinci hesabın e-postası ve şifresiyle oturum aç.\n\n" +
				"PS5 şimdilik bu yeni kullanıcıda kalsın.",
			"• Profil resmi, ana ekranın sağ üst köşesinde saatin yanında.\n" +
				"• Oturum açarken QR kod çıkarsa \"Manuel olarak oturum aç\"ı seçip e-posta ve şifreyi elle yazabilirsin.\n" +
				"• Sadece yerel (çevrimdışı) kullanıcı yetmez, PSN hesabıyla oturum açılmalı.",
			listOf("Yaptım" to { git(UZAKTAN_OYNATMA) }))
		UZAKTAN_OYNATMA -> Adim(
			"Uzaktan Oynatmayı aç",
			"PS5 mutlaka YENİ (ikinci) kullanıcıdayken:\n\n" +
				"Ayarlar → Sistem → Uzaktan Oynatma\n" +
				"• \"Uzaktan Oynatmayı Etkinleştir\" → Açık (zaten açık görünüyorsa bir kapatıp tekrar aç)\n" +
				"• \"Bağlantı Durumunu Gizle\" → Açık (TV'de \"bağlandı\" yazısı çıkmasın)\n\n" +
				"Bu adım ana kullanıcıda yapılırsa bağlanırken \"Remote Play isn't allowed for the account\" hatası çıkar.",
			"• Bu ayar her kullanıcı için ayrı; yeni kullanıcıdayken açılmalı.\n" +
				"• İstersen telefondan PS5'i uyandırabilmek için: Ayarlar → Sistem → Güç Tasarrufu → " +
				"Dinlenme Modunda Kullanılabilir Özellikler → \"İnternete Bağlı Kal\" ve \"Ağ Üzerinden PS5'i " +
				"Açmayı Etkinleştir\" → Açık.",
			listOf("Yaptım" to { git(KAYIT) }))
		KAYIT -> Adim(
			"Telefonu PS5'e kaydet",
			"Rehberi kapatınca ana ekrana döneceğiz. PS5 orada listede görünecek.\n\n" +
				"1. PS5'e dokun, kayıt ekranı açılır.\n" +
				"2. \"Sony ile giriş yap\"a bas ve İKİNCİ hesabınla gir (ana hesabınla değil!). E-postana kod " +
				"gelirse onu yaz. Sonra sadece \"redirect\" yazan beyaz bir sayfa açılır: bu hata değil! En üstte, " +
				"adresin sağındaki turuncu yaprak 🍁 simgesine dokun. Hesap bilgisi kendiliğinden dolar.\n" +
				"3. PS5'te (yeni kullanıcı hâlâ açıkken): Ayarlar → Sistem → Uzaktan Oynatma → Cihazı Bağla. " +
				"Ekranda 8 haneli bir kod çıkar.\n" +
				"4. Kodu telefona yaz ve Kaydet'e bas.",
			"• PS5 listede görünmezse sağ üstteki \"Ağımda ara\"ya bas. Telefonla PS5 aynı Wi-Fi'de olmalı, " +
				"telefonda VPN kapalı olmalı.\n" +
				"• Kod 5 dakika geçerli. Süresi geçerse PS5'te Cihazı Bağla'ya tekrar girip yenisini al.\n" +
				"• Tarayıcı Sony'ye girişte \"robot değilim\" doğrulaması isteyebilir, normal.",
			listOf("Anladım" to { git(OYNA) }))
		else -> Adim(
			"Kayıttan sonra: oynamak",
			"Kayıt bitince:\n\n" +
				"1. PS5'te kendi ANA kullanıcına dön ve oyunu aç.\n" +
				"2. Telefonda uygulamayı açıp PS5'e dokun. Telefon ikinci hesapla bağlanır, sadece izler.\n" +
				"3. Kablo yoksa Türkçe altyazı bu telefonun ekranında çıkar: telefonu şarja takıp TV'nin " +
				"önüne/altına koy. Kabloyla TV'ye bağlıysan Türkçe, TV'de İngilizcenin tam üstüne yazılır.\n\n" +
				"Yayın açıkken ayarlar için ekrana iki kez dokun → \"Türkçe altyazı\".\n" +
				"Bu rehbere ana ekranın sağ üstündeki ⋮ menüsünden tekrar ulaşabilirsin.",
			null,
			listOf("Kayda başla" to { bitir() }))
	}

	private fun goster()
	{
		val a = adimBilgisi(adim)
		sayac.text = "Kurulum · Adım ${adim + 1} / $ADIM_SAYISI"
		baslik.text = a.baslik
		metin.text = a.metin
		yardim.text = a.yardim ?: ""
		yardim.visibility = View.GONE
		yardimDugmesi.visibility = if(a.yardim != null) View.VISIBLE else View.GONE
		dugmeler.removeAllViews()
		a.dugmeler.forEachIndexed { i, (yazi, is_) ->
			val d = if(i == 0)
				MaterialButton(this)
			else
				MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
			d.text = yazi
			d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
			d.minHeight = dp(56)
			d.setOnClickListener { is_() }
			dugmeler.addView(d, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
				it.topMargin = dp(if(i == 0) 0 else 10)
			})
		}
		kaydirma.scrollTo(0, 0)
	}
}
