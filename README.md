# Maze Runner: Fare & Peynir (Yazılım Sınama)

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![UI](https://img.shields.io/badge/GUI-Java%20Swing-007396?style=flat-square)](https://docs.oracle.com/javase/tutorial/uiswing/)
[![Tests](https://img.shields.io/badge/JUnit%205-9%20Tests%20Passing-2ea44f?style=flat-square)](#otomatik-testler)
[![Network](https://img.shields.io/badge/Multiplayer-TCP%20Socket-6f42c1?style=flat-square)](#mod-3--çoklu-kullanıcı-modu-2-fare--tcp-soket--lan)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

Java Swing ve TCP Soket programlama ile geliştirilmiş; **3 oyun modlu**, **Hamle Modu** destekli, canlı yapay zeka keşif animasyonlu ve **JUnit 5** test senaryolarını içeren modern koyu temalı masaüstü labirent oyunu.

---

## Ekran Görüntüleri

### Bilgisayar (AI) Modu — Canlı A* / BFS / DFS Yol Bulma
> Fare, algoritmanın keşfettiği hücreleri (mavi) canlı olarak gezer ve peynir bulunduğunda altın en kısa yol rotasını takip eder. Sağ panelde **Hamle Modu & İstatistikler** KPI kartları, altta ise dinamik **Hamle Gösterge Çubuğu** yer alır.

![Maze Runner Yapay Zeka Modu](docs/images/ai-pathfinding.png)

### Çoklu Kullanıcı (TCP Soket) Modu — Simetrik Arena (2 Oyuncu)
> `Sunucu Kur` / `Oyuna Katıl` veya tek tıkla `2. Pencere Aç` ile iki fare (Mavi Oyuncu 1 ve Kırmızı Oyuncu 2) aynı ağ üzerinden eşzamanlı veya sıra tabanlı yarışır; soket günlüğü ve canlı sohbet ile desteklenir.

![Maze Runner Çoklu Oyuncu Modu](docs/images/multiplayer-mode.png)

---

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
- **4 Harita Seçeneği:**
  - `Klasik Ödev Labirenti`
  - `Simetrik Arena (2 Oyuncu)`
  - `Büyük Labirent`
  - `%100` çözülebilir `Rastgele Labirent` üreticisi
- **Otomatik Testler:** JUnit 5 ile yazılmış 3 ana test grubu (toplam 9 test metodu)

---

## Mimari ve Proje Yapısı

```text
MazeRunner/
├── docs/images/                              # Uygulama ekran görüntüleri
├── lib/                                      # JUnit 5 standalone test kütüphanesi
├── src/main/java/com/labirent/
│   ├── Main.java                             # Uygulama giriş noktası (Nimbus L&F)
│   ├── ai/
│   │   ├── AlgorithmType.java                # BFS, A*, DFS algoritma seçenekleri
│   │   ├── Pathfinder.java                   # Yol bulma ve canlı keşif adımları
│   │   └── SearchResult.java                 # Keşfedilen hücreler ve çözüm rotası
│   ├── model/
│   │   ├── Maze.java                         # Hazır haritalar ve rastgele labirent üretici
│   │   ├── GameEngine.java                   # Oyun kuralları, hamle limiti ve çarpışma
│   │   ├── GameMode.java                     # AI, Tek Oyunculu, Çoklu Oyuncu modları
│   │   ├── PlayerState.java                  # Oyuncu konumu ve hamle sayısı
│   │   ├── CellType.java / Direction.java / Position.java
│   ├── network/
│   │   ├── GameServer.java                   # Otoriter TCP soket sunucusu
│   │   ├── GameClient.java                   # İstemci bağlantısı ve mesaj dinleyici
│   │   ├── NetworkProtocol.java              # Hamle, harita, sohbet ve rövanş protokolü
│   │   └── NetworkUtils.java                 # Yerel ağ (LAN) IP tespiti
│   └── ui/
│       ├── MainFrame.java                    # Modern koyu slate ana pencere
│       ├── MazePanel.java                    # Labirent, fare, peynir ve rota çizimi
│       ├── ModernUI.java                     # Özel yuvarlak butonlar, kartlar ve tema
│       ├── MoveSliderBar.java                # Mavi-kırmızı parçalı hamle gösterge çubuğu
│       └── SoundEffects.java                 # Oyun içi ses efektleri
├── src/test/java/com/labirent/
│   ├── MazeAndMoveModeTest.java              # TC-01: Hareket, duvar ve hamle modu
│   ├── PathfinderTest.java                   # TC-02: BFS, A*, DFS ve harita testleri
│   └── MultiplayerSocketTest.java            # TC-03: TCP soket senkronizasyon testleri
├── build.sh / run.sh / test.sh               # Derleme, çalıştırma ve test betikleri
├── pom.xml                                   # Maven proje yapılandırması
└── DOKUMANTASYON.md                          # Detaylı teknik dokümantasyon
```

---

## Gereksinimler

- **Java JDK 17 veya üzeri** (`javac` ve `java` komutları)
- Ek kurulum gerekmez (JUnit 5 standalone JAR `lib/` klasöründe hazırdır; IDE için `pom.xml` de dahildir).

---

## Hızlı Başlangıç

```bash
# 1) Derle ve JUnit 5 testlerini çalıştır
./test.sh

# 2) Masaüstü uygulamasını başlat
./run.sh
```

> **Çoklu Oyuncu Hızlı Demo (Tek Bilgisayar):**
> 1. Üst sekmeden **Çoklu (Soket)** modunu seçin ve **Sunucu Kur** butonuna tıklayın.
> 2. **2. Pencere Aç** butonuna tıklayın; açılan ikinci pencerede **Oyuna Katıl** butonuna basın.
> 3. Her iki pencerede Ok tuşları veya `W A S D` ile karşılıklı yarışın!

---

## Otomatik Testler

`./test.sh` komutu aşağıdaki **3 test grubunu (9 JUnit 5 test metodu)** çalıştırır:

- **TC-01 (`MazeAndMoveModeTest`):** Geçerli hareket, duvar çarpışması engeli, peynir kazanımı ve sınırlı hamle modu limiti
- **TC-02 (`PathfinderTest`):** Hazır ve rastgele labirentlerde BFS, A* ve DFS doğrulaması, ulaşılamaz hedef güvenliği ve adım adım keşif tutarlılığı
- **TC-03 (`MultiplayerSocketTest`):** 2 oyunculu TCP soket senkronizasyonu, sıra tabanlı modda sıra dışı hamle reddi ve rövanş durumu

---

## Dokümantasyon

- Detaylı teknik dokümantasyon ve test senaryosu tabloları için: [DOKUMANTASYON.md](DOKUMANTASYON.md)
