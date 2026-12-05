# PS5 Türkçe Altyazı (Telefon)

PS5 oyunlarındaki İngilizce altyazıyı **Türkçeye çevirip gösteren** Android uygulaması. Bilgisayar
gerekmez. Telefon PS5'e Uzaktan Oynatma (Remote Play) ile bağlanır, ekrandaki İngilizce altyazıyı ve
görev yazılarını okur ("Follow the cop.", "Get back in the car." gibi) ve Google ile Türkçeye çevirir.

**Android telefonların çoğunda çalışır**, belirli bir markaya ya da modele özel değildir. Ayrıntısı
aşağıda: [Hangi telefonlarda çalışır?](#hangi-telefonlarda-çalışır) iPhone'a kurulmaz.

## İki kullanım şekli

| | Oyunun üstüne (kablo) | Telefon ekranında |
| --- | --- | --- |
| Oyun nereden gelir | Telefondan, USB-C → HDMI adaptörle TV'ye | PS5'in kendi HDMI kablosuyla TV'ye |
| Türkçe nerede | TV'de, İngilizcenin **tam üstünde** (İngilizce görünmez) | Telefonun ekranında, büyük yazıyla |
| Ses | Telefondan kabloyla TV'ye | TV'den (telefonda kısık) |
| Görüntü | Remote Play kalitesi (1080p), çok az gecikme | PS5'in kendi görüntüsü, gecikme yok |

Uygulama hangisini kullanacağını **kendisi seçer** (*Otomatik*): telefon kabloyla (ya da DeX / ekran
yansıtmayla) TV'ye bağlıysa oyunun üstüne yazar, değilse telefon ekranında gösterir. Kablo takılıp
çıkarılınca kendiliğinden geçer. Elle seçmek için: ekrana iki kez dokun → **Türkçe altyazı** → *Türkçe nerede*.

## Hangi telefonlarda çalışır?

| | |
| --- | --- |
| **Android sürümü** | Android 7.0 ve üstü |
| **İşlemci** | 64 bit. Son 7-8 yılda çıkan telefonların neredeyse hepsi böyle. Çok eski ya da çok ucuz 32 bit bir telefonda kurulum "uyumlu değil" hatası verir. |
| **Telefon ekranı modu** | Bu şartları karşılayan **her** Android telefonda çalışır. Zayıf telefonlarda yazı biraz daha yavaş okunur, Türkçe biraz daha geç gelir. |
| **Kablo modu** | Telefonun **USB-C'den görüntü çıkışı** (HDMI/DisplayPort) olmalı. Samsung'da DeX'i destekleyen modellerde var (S serisi, Note, Fold, Z Flip7 gibi); A serisinde çoğunlukla yok. Diğer markalarda modele göre değişir: internette "*model adı* USB-C HDMI çıkışı" diye aratarak öğrenebilirsin. |
| **Görüntü çıkışı yoksa** | Kablosuz ekran yansıtma (Samsung'da *Smart View*, diğerlerinde *Ekran yansıtma* / *Yayınla*) da çalışır, uygulama bunu da kendisi algılar. Ama araya daha çok gecikme girer. |
| **iPhone / iPad** | Desteklenmez (APK sadece Android'e kurulur). |

Şimdiye kadar GitHub'daki sanal Android telefonda (Android 14) denendi; gerçek telefonlarla denendikçe
bu bölüm güncellenecek.

## Gerekenler

- Android telefon (yukarıdaki şartlar).
- **İkinci (ücretsiz) bir PSN hesabı.** Telefon PS5'e bu hesapla bağlanıp sadece izler, sen oyunu kendi
  hesabınla kolla oynarsın. Aynı hesap kullanılırsa PS5 kolu kilitler, kola dokununca bağlantı kopar.
- PS5 ile telefon **aynı ev ağında**. Wi-Fi 5 GHz önerilir; PS5 modeme kabloyla bağlıysa daha iyi.
- Çeviri için telefonda internet.
- Kablo modu için (telefonun görüntü çıkışı varsa): **şarj girişli (PD) USB-C → HDMI adaptör** ve
  telefonun şarj aleti. Şarj girişi olmayan adaptörde telefon oynarken şarj olmaz, çabuk biter.

## 1. Kurulum (telefonda)

1. Telefonun tarayıcısında şu linki aç, APK iner:
   **https://github.com/mesutblge/ps5-altyazi-telefon/releases/latest/download/PS5-Turkce-Altyazi-Telefon.apk**
   (ya da bu sayfada sağdaki **Releases** → en üstteki sürüm → `PS5-Turkce-Altyazi-Telefon.apk`).
   Chrome "bu dosya zararlı olabilir" derse **Yine de indir**'e bas.
2. İnen dosyaya dokun (bildirimden ya da *Dosyalar / Dosyalarım* uygulamasında *İndirilenler*'den).
   "Bilinmeyen uygulamaları yükle" izni sorarsa **Ayarlar → Bu kaynağa izin ver**'i aç, geri dönüp
   **Yükle**'ye bas. (Menü adları markaya göre biraz farklı olabilir, mantık aynı.)
   - **Play Protect** uyarı verirse: **Ayrıntılar → Yine de yükle**.
   - **Samsung:** *Otomatik Engelleyici* (Auto Blocker) engellerse *Ayarlar → Güvenlik ve gizlilik →
     Otomatik Engelleyici*'yi kapat. Kurduktan sonra tekrar açabilirsin.
   - **Xiaomi / Redmi / POCO** gibi bazı markalar ek bir güvenlik taraması ya da uyarısı gösterebilir;
     kurmaya devam et seçeneğini seç.
3. Güncelleme çıkınca aynı linkten indirip üstüne kurman yeterli; ayarlar ve kayıt silinmez.

> **Uygulama kurulumu kendisi anlatır:** İlk açılışta adım adım bir **kurulum rehberi** çıkar. Her adımda
> ne yapılacağını yazar (oyunda altyazıyı açmak, ikinci PSN hesabı, PS5 ayarları, telefonu kaydetmek);
> yapınca **Yaptım**'a basılır. Takılınca *Nasıl yapılır?* yardımını açar. Rehber sonradan ana ekranın sağ
> üstündeki **⋮ → Kurulum rehberi**'nden tekrar açılabilir. Aşağıdaki 2. ve 3. bölüm rehberdekilerin aynısı.

## 2. PS5 ayarı (bir kez)

1. PS5'te **Ayarlar → Sistem → Uzaktan Oynatma → Uzaktan Oynatmayı Etkinleştir**'i aç.
2. İsteğe bağlı, telefondan PS5'i uyandırabilmek için: **Ayarlar → Sistem → Güç Tasarrufu → Dinlenme
   Modunda Kullanılabilir Özellikler** → *İnternete Bağlı Kal* ve *PS5'in Ağ Üzerinden Açılmasını
   Etkinleştir*.

## 3. İkinci PSN hesabı ve uygulamayı PS5'e bağlama (bir kez)

1. Farklı bir e-posta adresiyle ücretsiz yeni bir **PSN hesabı** aç (PlayStation sitesinde *Hesap oluştur*).
   Her e-postayla tek hesap açılabilir.
2. PS5'te ana ekranın sağ üstündeki **profil resmi → Kullanıcı Değiştir → Kullanıcı Ekle** → ikinci
   hesapla oturum aç (PSN hesabıyla girilmeli, sadece yerel kullanıcı yetmez).
3. PS5 **bu yeni kullanıcıdayken**: Ayarlar → Sistem → Uzaktan Oynatma → **Uzaktan Oynatmayı Etkinleştir**'i
   aç. Aynı yerde **Bağlantı Durumunu Gizle**'yi de aç (TV'de "bağlandı" yazısı çıkmasın).
4. Telefonda **PS5 Türkçe Altyazı**'yı aç. PS5 listede çıkar; çıkmazsa *Ağımda ara*'ya bas. PS5'e dokun:
   - **Sony ile giriş yap**'a bas ve **ikinci hesapla** giriş yap (ana hesapla değil!). E-postana kod
     gelirse onu yaz. Sonra sadece "redirect" yazan **beyaz bir sayfa** açılır: bu hata değil! En üstte,
     adresin sağındaki **turuncu yaprak 🍁 simgesine** dokun; Hesap Kimliği kendiliğinden dolar.
   - PS5'te (yeni kullanıcı açıkken) **Ayarlar → Sistem → Uzaktan Oynatma → Cihazı Bağla (Link Device)**.
     Ekranda çıkan **8 haneli kodu** uygulamaya yaz ve **Kaydet**'e bas. Kod 5 dakika geçerli.
5. PS5'te **kendi ana kullanıcına geri dön** ve oyununu aç. Telefon bundan sonra her seferinde ikinci
   hesapla bağlanır, sadece izler.

## 4. Oynarken

**Kablo modu (Türkçe TV'de, İngilizcenin üstünde):**

1. Adaptörü telefona tak. HDMI kablosunu TV'ye, şarj aletini adaptörün USB-C girişine tak.
2. TV'yi adaptörün takılı olduğu HDMI girişine al. Samsung'da telefon **DeX** açmak isterse kabul et
   (oyun TV'yi tam kaplar). Diğer markalarda telefonun ekranı TV'ye yansır; oyun biraz küçük görünebilir.
3. Uygulamada PS5'e dokun. Oyun TV'ye gelir, ses de TV'den çıkar.
4. Kol (DualSense) **PS5'e bağlı kalsın**, oyunu her zamanki gibi oyna.

**Telefon ekranı modu (kablo yokken kendiliğinden bu açılır):**

1. TV'de PS5'in girişi açık, oyunu her zamanki gibi kendi kullanıcınla oyna.
2. Telefonda uygulamayı açıp PS5'e dokun. Telefon simsiyah bir ekrana geçer; oyunda biri konuşunca
   Türkçesi büyük beyaz yazıyla, görev yazısı ("Polisi takip et.") sarıyla çıkar. Türkçe, İngilizceden
   yarım-bir saniye sonra gelir. Oyunun sesi telefonda kısıktır, ses TV'den gelir.
3. Telefonu şarja takıp TV'nin önüne/altına koy (ekran kendiliğinden kapanmaz). Sağ üstteki
   **A− / A+** ile yazı boyunu ayarla.

**Ayarlar:** Yayın açıkken ekrana **iki kez dokun**, sağ üstte **Türkçe altyazı** düğmesi çıkar (DeX'te fareyi
oynatınca da çıkar). Ekrana **uzun basmak** da aynı menüyü açar. Kablo modunda yazı boyu ve kutuların yeri
(yukarı/aşağı), telefon modunda yazı boyu, İngilizcesini de gösterme ve telefonda ses ayarları buradadır.

## Sorun giderme

- **Türkçe hiç gelmiyor:** Oyunun kendi ayarlarında altyazı (Subtitles) açık olmalı. Uygulamanın
  *Ayarlar → Kalite* seçeneği **Keskin (1080p)** olmalı (varsayılan budur); düşük kalitede yazı okunmaz.
- **"Çeviri yapılamadı" yazıyor:** Telefonun internetini kontrol et. Daha önce çevrilmiş yazılar
  internetsiz de gelir.
- **Görüntü takılıyor:** Telefonu modeme yaklaştır, 5 GHz Wi-Fi'ye bağlan, PS5'i modeme kabloyla bağla.
- **"Remote Play isn't allowed for the account…" (0x80108b12):** Telefonun kaydedildiği ikinci hesapta
  Uzaktan Oynatma kapalı. PS5'te **ikinci kullanıcıya** geç → Ayarlar → Sistem → Uzaktan Oynatma →
  *Uzaktan Oynatmayı Etkinleştir*'i aç (açık görünüyorsa kapatıp tekrar aç), sonra telefonda *Yeniden bağlan*.
  Olmazsa kaydı kaldırıp PS5 ikinci kullanıcıdayken baştan kaydet. İkinci hesap 18 yaşından küçük doğum
  tarihiyle açıldıysa çocuk hesabıdır, Uzaktan Oynatma kısıtlı olabilir.
- **"Remote Play is in use" / konsol meşgul:** PS5'e başka bir cihazdan (bilgisayar, başka telefon)
  Uzaktan Oynatma açık; onu kapat.
- **TV kendiliğinden PS5 girişine geçiyor:** TV'nin HDMI-CEC (cihaz kontrolü) özelliğinden olur; TV'yi
  tekrar adaptörün girişine al ya da CEC'i kapat.
- **Kutular İngilizceyi tam kapatmıyor:** Ekrana uzun bas → *Kutuları yukarı/aşağı kaydır*, *Yazıyı büyüt*.

## Nasıl yapıldı

- Her derlemede GitHub'daki sanal bir Android telefonda deneme yapılır (`cihaz-testi`): sahte bir oyun
  karesine İngilizce altyazı ve görev yazısı çizilir; uygulama yazıyı okuyup Türkçeye çevirebiliyor ve
  çökmeden çizebiliyor mu diye bakılır.
- Uygulama açık kaynak **[Momiji](https://github.com/yazanj082/momiji)** (PS5 Remote Play istemcisi)
  üzerine kuruludur. Momiji de [Chiaki](https://git.sr.ht/~thestr4ng3r/chiaki) ve
  [chiaki-ng](https://github.com/streetpea/chiaki-ng) üzerine kurulmuştur. Emeği geçenlere teşekkürler.
- Bu repoda sadece Türkçe altyazı değişiklikleri durur (`degisiklikler/` klasörü). GitHub Actions,
  Momiji'nin belirli sürümünü (`126bb0d`) indirir, bu değişiklikleri üstüne koyar ve APK'yı derler
  (`.github/workflows/apk.yml`). Her derleme **Releases**'a yeni sürüm olarak eklenir.
- Altyazı okuma: Google ML Kit metin tanıma (telefonda, internetsiz). Çeviri: Google Çeviri (ücretsiz),
  sorun olursa yedek servisler. Çeviriler telefonda saklanır.
- `imza/` klasöründeki anahtar sadece güncellemelerin eski sürümün üstüne kurulabilmesi içindir.
  Herkese açıktır, gizli bir bilgi değildir.
- Sony Interactive Entertainment ile bir bağlantısı yoktur. PlayStation, PS5 ve DualSense Sony'nin
  ticari markalarıdır.

## Lisans

GNU Affero General Public License 3.0 (`LICENSE`), Momiji ile aynı.
