# PS5 Türkçe Altyazı (Telefon)

PS5 oyunlarındaki İngilizce altyazıyı **Türkçeye çevirip gösteren** Android uygulaması. Bilgisayar
gerekmez. Telefon PS5'e Uzaktan Oynatma (Remote Play) ile bağlanır, ekrandaki İngilizce altyazıyı ve
görev yazılarını okur ("Follow the cop.", "Get back in the car." gibi) ve Google ile Türkçeye çevirir.

## İki kullanım şekli

| | Oyunun üstüne (kablo) – **varsayılan** | Telefon ekranında |
| --- | --- | --- |
| Oyun nereden gelir | Telefondan, USB-C → HDMI adaptörle TV'ye | PS5'in kendi HDMI kablosuyla TV'ye |
| Türkçe nerede | TV'de, İngilizcenin **tam üstünde** (İngilizce görünmez) | Telefonun ekranında, büyük yazıyla |
| Ses | Telefondan kabloyla TV'ye | TV'den (telefonda kısık) |
| Görüntü | Remote Play kalitesi (1080p), çok az gecikme | PS5'in kendi görüntüsü, gecikme yok |

Mod istendiği an değiştirilebilir: ekrana **uzun bas** → *Türkçe nerede*.

## Gerekenler

- 64 bit bir Android telefon (Samsung Galaxy S23 FE için hazırlandı; Android 7 ve üstü).
- PS5 ile telefon **aynı ev ağında**. Wi-Fi 5 GHz önerilir; PS5 modeme kabloyla bağlıysa daha iyi.
- Çeviri için telefonda internet.
- Kablo modu için: **şarj girişli (PD) USB-C → HDMI adaptör** ve telefonun şarj aleti. Şarj girişi
  olmayan adaptörde telefon oynarken şarj olmaz, çabuk biter.

## 1. Kurulum (telefonda)

1. Telefonun tarayıcısında şu linki aç, APK iner:
   **https://github.com/mesutblge/ps5-altyazi-telefon/releases/latest/download/PS5-Turkce-Altyazi-Telefon.apk**
   (ya da bu sayfada sağdaki **Releases** → en üstteki sürüm → `PS5-Turkce-Altyazi-Telefon.apk`).
   Chrome "bu dosya zararlı olabilir" derse **Yine de indir**'e bas.
2. İnen dosyaya dokun (bildirimden ya da *Dosyalarım → İndirilenler*). "Bilinmeyen uygulamaları yükle" izni
   sorarsa **Ayarlar → Bu kaynağa izin ver**'i aç, geri dönüp **Yükle**'ye bas.
   - Samsung'un **Otomatik Engelleyici**'si (Auto Blocker) engellerse: *Ayarlar → Güvenlik ve gizlilik →
     Otomatik Engelleyici*'yi kapat. Kurduktan sonra tekrar açabilirsin.
   - Play Protect uyarı verirse **Ayrıntılar → Yine de yükle**.
3. Güncelleme çıkınca aynı linkten indirip üstüne kurman yeterli; ayarlar ve kayıt silinmez.

## 2. PS5 ayarı (bir kez)

1. PS5'te **Ayarlar → Sistem → Uzaktan Oynatma → Uzaktan Oynatmayı Etkinleştir**'i aç.
2. İsteğe bağlı, telefondan PS5'i uyandırabilmek için: **Ayarlar → Sistem → Güç Tasarrufu → Dinlenme
   Modunda Kullanılabilir Özellikler** → *İnternete Bağlı Kal* ve *PS5'in Ağ Üzerinden Açılmasını
   Etkinleştir*.

## 3. Uygulamayı PS5'e bağlama (bir kez)

1. **PS5 Türkçe Altyazı** uygulamasını aç. PS5 listede çıkar; çıkmazsa *Ağımda ara*'ya bas.
2. PS5'e dokun, kayıt ekranı açılır:
   - **Sony ile giriş yap**'a bas, PlayStation hesabınla giriş yap. "redirect" yazan sayfa açılınca
     tarayıcıdaki **yaprak** düğmesine dokun; Hesap Kimliği kendiliğinden dolar.
   - PS5'te **Ayarlar → Sistem → Uzaktan Oynatma → Cihazı Bağla (Link Device)**'ya gir. Ekranda çıkan
     **8 haneli kodu** uygulamaya yaz ve **Kaydet**'e bas.

## 4. Oynarken

**Kablo modu (Türkçe TV'de, İngilizcenin üstünde):**

1. Adaptörü telefona tak. HDMI kablosunu TV'ye, şarj aletini adaptörün USB-C girişine tak.
2. Telefon **Samsung DeX** açmak isterse kabul et. DeX olmadan ekran yansıtma da çalışır ama oyun biraz
   küçük görünür. TV'yi adaptörün takılı olduğu HDMI girişine al.
3. Uygulamada PS5'e dokun. Oyun TV'ye gelir, ses de TV'den çıkar.
4. Kol (DualSense) **PS5'e bağlı kalsın**, oyunu her zamanki gibi oyna.

**Telefon ekranı modu:**

1. TV'de PS5'in girişi açık, oyunu normal oyna.
2. Uygulamada PS5'e bağlan, ekrana uzun bas → *Türkçe nerede* → **Telefon ekranında**.
3. Telefonu şarja takıp TV'nin önüne/altına koy. Sağ üstteki **A− / A+** ile yazı boyunu ayarla.

**Ayarlar:** Yayın açıkken ekrana **iki kez dokun**, sağ üstte **Türkçe altyazı** düğmesi çıkar (DeX'te fareyi
oynatınca da çıkar). Ekrana **uzun basmak** da aynı menüyü açar. Kablo modunda yazı boyu ve kutuların yeri
(yukarı/aşağı), telefon modunda yazı boyu, İngilizcesini de gösterme ve telefonda ses ayarları buradadır.

## Sorun giderme

- **Türkçe hiç gelmiyor:** Oyunun kendi ayarlarında altyazı (Subtitles) açık olmalı. Uygulamanın
  *Ayarlar → Kalite* seçeneği **Keskin (1080p)** olmalı (varsayılan budur); düşük kalitede yazı okunmaz.
- **"Çeviri yapılamadı" yazıyor:** Telefonun internetini kontrol et. Daha önce çevrilmiş yazılar
  internetsiz de gelir.
- **Görüntü takılıyor:** Telefonu modeme yaklaştır, 5 GHz Wi-Fi'ye bağlan, PS5'i modeme kabloyla bağla.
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
