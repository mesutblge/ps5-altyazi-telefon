import com.metallic.chiaki.altyazi.*

fun kelimeler(metin: String, x0: Float, y0: Float, h: Float, harfG: Float = 0.55f, guven: Float = 0.95f): List<OcrParca> {
    // her kelime için kutu: harf sayısı * harfG * h genişlik, aralarda 0.3h boşluk
    val sonuc = mutableListOf<OcrParca>()
    var x = x0
    for (k in metin.split(" ")) {
        val w = k.length * harfG * h
        sonuc.add(OcrParca(k, Kutu(x, y0, x + w, y0 + h), guven))
        x += w + 0.3f * h
    }
    return sonuc
}
fun genislik(metin: String, h: Float, harfG: Float = 0.55f) = metin.split(" ").sumOf { (it.length * harfG * h).toDouble() }.toFloat() + 0.3f * h * (metin.split(" ").size - 1)
fun ortali(metin: String, ortaX: Float, y0: Float, h: Float): List<OcrParca> = kelimeler(metin, ortaX - genislik(metin, h) / 2f, y0, h)

var hata = 0
fun kontrol(ad: String, kosul: Boolean) { if (!kosul) { hata++; println("HATA: $ad") } else println("tamam: $ad") }

fun main() {
    val W = 1920f; val H = 1080f
    val bant = Kutu(0.06f * W, 0.70f * H, 0.94f * W, H)
    val ortaX = W / 2f - bant.x0
    // 1) iki satırlık altyazı + alt ortada görev yazısı + sol köşede harita yazısı + tek kelime isim
    val h = 26f
    val p = mutableListOf<OcrParca>()
    p += ortali("I told you we should have taken the", ortaX, 140f, h)
    p += ortali("other car, but you never listen.", ortaX, 140f + 1.25f * h, h)
    p += ortali("Follow the cop.", ortaX, 290f, h)
    p += kelimeler("VICE CITY", 20f, 250f, h)
    p += ortali("Lucia", ortaX, 60f, h)
    p += kelimeler("$1,250", 1500f, 20f, h)
    val bloklar = AltyaziSecici.bloklar(p, ortaX, W, H)
    bloklar.forEach { println("  $it") }
    kontrol("iki blok", bloklar.size == 2)
    kontrol("altyazı birleşti", bloklar.any { it.metin == "I told you we should have taken the other car, but you never listen." && it.satirSayisi == 2 })
    kontrol("görev ayrı", bloklar.any { it.metin == "Follow the cop." })

    // 2) takip: ilk karede kararlı değil, ikinci karede kararlı; OCR hatası olan varyant aynı kayda gider
    val ceviriler = HashMap<String, String>()
    val isleyici = AltyaziIsleyici { ceviriler[it] }
    val s1 = isleyici.kare(p, bant, W, H, 0L)
    kontrol("ilk kare gösterim yok (çeviri yok)", s1.gosterimler.isEmpty())
    kontrol("ilk karede erken çeviri isteği", s1.cevrilecek.size == 2)
    val p2 = p.map { if (it.metin == "never") it.copy(metin = "nevcr") else it }
    val s2 = isleyici.kare(p2, bant, W, H, 200L)
    kontrol("ikinci kare iki gösterim", s2.gosterimler.size == 2)
    kontrol("türkçe henüz yok", s2.gosterimler.all { it.turkce == null })
    ceviriler["I told you we should have taken the other car, but you never listen."] = "Sana öbür arabayı almamız gerektiğini söylemiştim ama hiç dinlemiyorsun."
    ceviriler["Follow the cop."] = "Polisi takip et."
    val g = isleyici.gosterimler()
    g.forEach { println("  $it") }
    kontrol("çeviriler geldi", g.all { it.turkce != null })
    kontrol("görev işaretli", g.single { it.ingilizce == "Follow the cop." }.gorev)
    kontrol("konuşma görev değil", !g.single { it.ingilizce.startsWith("I told") }.gorev)
    kontrol("ortalandı", g.all { kotlin.math.abs((it.kutu.x0 + it.kutu.x1) / 2f - 0.5f) < 1e-4f })

    // 3) yazı kaybolunca bir kare tutulur, sonra silinir
    val s3 = isleyici.kare(emptyList(), bant, W, H, 400L)
    kontrol("toplu değişim: hepsi gitti", s3.gosterimler.isEmpty())

    // 4) büyük harf tabela, ortada bile olsa atılır; ünlemli büyük harf kalır
    val p4 = ortali("LITTLE HAVANA", ortaX, 150f, h) + ortali("GET DOWN!", ortaX, 250f, h)
    val b4 = AltyaziSecici.bloklar(p4, ortaX, W, H)
    kontrol("tabela atıldı, ünlem kaldı", b4.size == 1 && b4[0].metin == "GET DOWN!")

    // 5) şeridin üstünden kesilmiş yazı atılır
    val p5 = ortali("This text is cut at the top.", ortaX, 1f, h)
    kontrol("kesik yazı atıldı", AltyaziSecici.bloklar(p5, ortaX, W, H).isEmpty())

    // 6) benzerlik
    kontrol("benzerlik", AltyaziSecici.benzerlik("never listen", "nevcr listen") > 0.9f && AltyaziSecici.benzerlik("abc", "xyz") == 0f)

    // 7) ortak boy kilitlenir: aynı yere 5 farklı altyazı
    val is2 = AltyaziIsleyici { "x" }
    var t = 0L
    val cumleler = listOf("Where were you last night?", "I was working, okay. Leave it.", "You never tell me anything about it.", "Fine. Get in the car, we are late.", "Did you bring the money with you?")
    for (i in 0 until 5) {
        val metin = cumleler[i]
        val pp = ortali(metin, ortaX, 150f, h + (i % 2))
        is2.kare(pp, bant, W, H, t); t += 200
        is2.kare(pp, bant, W, H, t); t += 200
        is2.kare(emptyList(), bant, W, H, t); t += 200
    }
    println("  ortak boy=${is2.ortakBoy} kilitli=${is2.boyKilitli}")
    kontrol("ortak boy kilitlendi", is2.boyKilitli && is2.ortakBoy != null && kotlin.math.abs(is2.ortakBoy!! * H - 26.5f) < 1.5f)

    // 8) aynı yerde benzer yeni altyazı: birkaç karede yenisine geçer
    val is3 = AltyaziIsleyici { null }
    val a1 = ortali("Go, go, go, get in the car now!", ortaX, 150f, h)
    val a2 = ortali("Go, go, go, get in the truck now!", ortaX, 150f, h)
    var z = 0L
    repeat(3) { is3.kare(a1, bant, W, H, z); z += 200 }
    repeat(4) { is3.kare(a2, bant, W, H, z); z += 200 }
    val son = is3.gosterimler().single()
    println("  benzer geçiş: ${son.ingilizce}")
    kontrol("benzer altyazıya geçti", son.ingilizce == "Go, go, go, get in the truck now!")

    // 9) tek harfli kelimenin düşük güveni bütün cümleyi attırmaz (ML Kit "I" için 0.31 veriyor)
    val p9 = ortali("I told you we should have taken the car.", ortaX, 150f, h).map { if (it.metin == "I") it.copy(guven = 0.31f) else it.copy(guven = 0.9f) }
    val b9 = AltyaziSecici.bloklar(p9, ortaX, W, H)
    kontrol("düşük güvenli tek harf cümleyi attırmadı", b9.size == 1 && b9[0].guven > 0.85f)
    // gerçekten kötü okunan yazı yine atılır
    val p10 = ortali("Xq zzv kkp wrr tth", ortaX, 150f, h).map { it.copy(guven = 0.2f) }
    kontrol("kötü okunan atıldı", AltyaziSecici.bloklar(p10, ortaX, W, H).isEmpty())

    println(if (hata == 0) "HEPSİ TAMAM" else "$hata HATA")
    if (hata != 0) System.exit(1)
}
