# Maze Runner: Fare & Peynir (Yazılım Sınama)

Java Swing ve TCP Soket programlama ile geliştirilmiş, **3 oyun modlu**, **Hamle Modu** destekli ve **JUnit 5** test senaryolarını içeren masaüstü labirent oyunu.

## Özellikler

- **Mod 1 — Bilgisayar Peyniri Bulsun (AI):**
  - `BFS (En Kısa Yol)`, `A* (Sezgisel En Kısa Yol)` ve `DFS (Derinlik Öncelikli)` algoritmaları
  - Canlı keşif animasyonu, çözüm rotası çizimi, hız ayarı, duraklatma ve adım adım yürütme
- **Mod 2 — Kullanıcı Peyniri Bulsun (Tek Oyunculu):**
  - Ok tuşları / `W A S D` veya ekran üstü yön butonları ile kontrol
  - Duvar çarpışma koruması, `İpucu (BFS)` desteği, süre ve verimlilik (%) hesabı
- **Mod 3 — Çoklu Kullanıcı Modu (2 Fare — TCP Soket / LAN):**
  - `ServerSocket` / `Socket` tabanlı otoriter sunucu-istemci mimarisi
  - Aynı yerel ağ (Wi-Fi/LAN) üzerinden veya `127.0.0.1` ile tek bilgisayarda (`2. Pencere Aç` butonu ile) anında 2 oyunculu test
  - Eşzamanlı yarış veya Sıra Tabanlı hamle seçeneği, canlı sohbet/soket günlüğü ve rövanş
- **Hamle Modu (Tüm Modlarda Aktif):**
  - Her modda oyuncu bazlı hamle sayacı
  - Açılıp kapanabilir **Sınırlı Hamle Modu** ve mavi-kırmızı parçalı hamle/denge gösterge çubuğu
- **4 Harita Seçeneği:** Klasik Ödev Labirenti, Simetrik Arena (2 Oyuncu), Büyük Labirent ve %100 çözülebilir Rastgele Labirent üreticisi
- **Otomatik Testler:** JUnit 5 ile yazılmış 3 ana test grubu (toplam 9 test metodu)

## Gereksinimler

- **Java JDK 17 veya üzeri** (`javac` ve `java` komutları)
- Ek kurulum gerekmez (JUnit 5 standalone JAR `lib/` klasöründe hazırdır; IDE için `pom.xml` de dahildir).

## Hızlı Başlangıç

```bash
# 1) Derle ve JUnit 5 testlerini çalıştır
./test.sh

# 2) Masaüstü uygulamasını başlat
./run.sh
```

> **Çoklu Oyuncu Hızlı Demo (Tek Bilgisayar):**
> 1. Modu **Çoklu Kullanıcı (Ağ / Soket)** yapın ve **Sunucu Kur** butonuna tıklayın.
> 2. **2. Pencere Aç** butonuna tıklayın, açılan ikinci pencerede **Oyuna Katıl** butonuna basın.
> 3. Her iki pencerede Ok tuşları / `WASD` ile karşılıklı yarışın!

## Dokümantasyon

- Detaylı teknik dokümantasyon ve test senaryosu tabloları için: [DOKUMANTASYON.md](DOKUMANTASYON.md)
- Gönderime hazır ödev e-posta taslağı için: [MAIL_TASLAGI.txt](MAIL_TASLAGI.txt)
