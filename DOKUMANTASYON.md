# Maze Runner: Fare & Peynir — Yazılım Sınama Proje Dokümantasyonu

**Proje Adı:** Maze Runner: Fare & Peynir  
**Teknoloji Yığını:** Java 17+, Java Swing / Java2D, Java TCP Soket (`java.net.ServerSocket` & `java.net.Socket`), JUnit 5 (`junit-jupiter`)  
**Tarih:** 2026

---

## 1. Proje Özeti ve Amaç

Bu proje, Yazılım Sınama dersi ödev gereksinimlerini eksiksiz karşılamak amacıyla geliştirilmiş çok modlu bir masaüstü labirent oyunudur. Uygulama; farenin (veya iki farenin) tuğla duvarlarla çevrili labirentte peynire ulaşmasını hedefleyen 3 farklı oyun modu, her modda çalışan hamle takibi ve hamle limiti mekanizması, yerel ağ üzerinden TCP soket haberleşmesi ve JUnit 5 ile doğrulanmış otomatik test senaryoları içerir.

### Karşılanan Ödev Gereksinimleri

| Gereksinim | Durum | Uygulama Detayı |
| :--- | :---: | :--- |
| Bilgisayar peyniri bulsun | Tamamlandı | BFS, A* ve DFS algoritmaları ile canlı keşif ve adım adım çözüm |
| Kullanıcı peyniri bulsun | Tamamlandı | Ok tuşları, `W/A/S/D` ve ekran butonları, duvar koruması, BFS ipucu |
| Çoklu kullanıcı modu (2 fare, ağ/soket) | Tamamlandı | TCP `ServerSocket` + `Socket` ile aynı LAN veya `localhost` üzerinden karşılıklı oyun |
| Hamle modu (her modda hamle sayısı) | Tamamlandı | Tüm modlarda hamle sayacı, isteğe bağlı sınırlı hamle modu, mavi-kırmızı parçalı gösterge çubuğu |
| En az 3 adet Test Case | Tamamlandı | 3 ana test grubu (`TC-01`, `TC-02`, `TC-03`) altında toplam 9 JUnit 5 otomatik testi |
| Dokümantasyon ve Mail | Tamamlandı | `DOKUMANTASYON.md`, `README.md` ve `MAIL_TASLAGI.txt` |

---

## 2. Sistem ve Paket Mimarisi

Uygulama, test edilebilirliği en üst düzeyde tutmak için **Model – AI – Ağ (Soket) – Arayüz (UI)** katmanlarına ayrılmıştır. Oyun kuralları (`GameEngine`) ve yol bulma motoru (`Pathfinder`) Swing arayüzünden tamamen bağımsızdır; bu sayede birim ve entegrasyon testleri doğrudan ve deterministik biçimde çalışır.

```text
src/
├── main/java/com/labirent/
│   ├── Main.java                       # Uygulama giriş noktası (Nimbus L&F)
│   ├── model/
│   │   ├── CellType.java               # WALL (#), PATH (.), CHEESE (C), START_P1 (1), START_P2 (2)
│   │   ├── Direction.java              # UP, DOWN, LEFT, RIGHT
│   │   ├── GameMode.java               # COMPUTER_AI, SINGLE_PLAYER, MULTIPLAYER
│   │   ├── Position.java               # Immutable (row, col) koordinat kaydı
│   │   ├── Maze.java                   # Hazır haritalar (Klasik, Arena, Büyük) ve rastgele DFS labirent üretici
│   │   ├── PlayerState.java            # Oyuncu konumu, yönü, hamle sayısı, bonusları ve durum bayrakları
│   │   └── GameEngine.java             # Duvar çarpışması, hamle limiti, sıra ve kazanma/kaybetme kuralları
│   ├── ai/
│   │   ├── AlgorithmType.java          # BFS, A_STAR, DFS
│   │   ├── SearchResult.java           # Bulunan yol, keşif sırası ve toplam hamle bilgisi
│   │   └── Pathfinder.java             # BFS, A* (Manhattan sezgisel) ve DFS implementasyonları
│   ├── network/
│   │   ├── NetworkProtocol.java        # UTF-8 satır tabanlı protokol kodlama/çözümleme
│   │   ├── GameServer.java             # 2 oyunculu otoriter çok iş parçacıklı TCP sunucusu
│   │   ├── GameClient.java             # Asenkron TCP istemcisi ve olay dinleyici arayüzü
│   │   └── NetworkUtils.java           # Fiziksel yerel ağ (LAN) IPv4 adresi tespiti
│   └── ui/
│       ├── MazePanel.java              # Tuğla duvar, peynir, fare ve canlı AI yolu Java2D çizimi
│       ├── MoveSliderBar.java          # Mavi-kırmızı 10 segmentli hamle/denge çubuğu
│       ├── SoundEffects.java           # Sentetik ses efektleri (sessiz moda alınabilir)
│       └── MainFrame.java              # Ana pencere, 3 mod paneli, klavye kısayolları ve ağ sohbeti
└── test/java/com/labirent/
    ├── MazeAndMoveModeTest.java        # TC-01 (3 test metodu)
    ├── PathfinderTest.java             # TC-02 (3 test metodu)
    └── MultiplayerSocketTest.java      # TC-03 (2 test metodu)
```

---

## 3. Oyun Modları ve Özellikler

### 3.1. Bilgisayar Peyniri Bulsun (AI Modu)
- **BFS (Breadth-First Search):** Ağırlıksız ızgarada her zaman en kısa hamle sayısını garanti eder.
- **A\* (A-Star):** Manhattan mesafesini sezgisel fonksiyon (`h(n)`) olarak kullanarak daha az düğüm keşfederek optimal en kısa yolu bulur.
- **DFS (Depth-First Search):** Derinlik öncelikli aramayla labirenti keşfeder; BFS/A* ile karşılaştırmalı hamle analizi yapılmasını sağlar.
- **Kontroller:** Başlat, Duraklat/Devam Et, Adım Adım, Sıfırla, Animasyon Hızı (1–10) ve Keşif Hücrelerini Göster seçeneği.

### 3.2. Kullanıcı Peyniri Bulsun (Tek Oyunculu Mod)
- Klavye (`Yukarı/Aşağı/Sol/Sağ` veya `W/A/S/D`) veya sağ paneldeki yön butonlarıyla oynanır.
- Duvara çarpma durumunda fare hareket etmez, görsel/sesli uyarı verilir ve **hamle sayısı artırılmaz**.
- **İpucu (BFS)** butonu mevcut konumdan peynire giden en kısa yolun bir sonraki adımını altın halka ile vurgular.
- Peynire ulaşıldığında toplam hamle, BFS optimal hamle, geçen süre ve verimlilik yüzdesi raporlanır.

### 3.3. Çoklu Kullanıcı Modu (TCP Soket / Aynı Ağ)
- İki oyuncu (Mavi Fare `O1` ve Kırmızı Fare `O2`) aynı labirentte peynire ulaşmak için yarışır.
- **Otoriter Sunucu Mimarisi:** Sunucuyu kuran bilgisayar `GameServer` başlatır ve otomatik olarak kendi `GameClient` istemcisiyle `127.0.0.1` üzerinden 1. oyuncu olarak bağlanır. Aynı ağdaki 2. bilgisayar, ekranda gösterilen yerel LAN IP adresini ve portu (varsayılan `5555`) girerek 2. oyuncu olarak katılır.
- **Sıra Tabanlı / Eşzamanlı Seçenek:** Sunucu kurarken eşzamanlı yarış veya sıra tabanlı hamle modu seçilebilir.
- **Tek Bilgisayarda Test:** Arayüzdeki `2. Pencere Aç` butonu yerel test için hazır yapılandırılmış ikinci bir istemci penceresi açar.

### 3.4. Hamle Modu ve Parçalı Gösterge Çubuğu
- Hamle sayısı her 3 modda sürekli kaydedilir ve sağ üst panelde gösterilir.
- **Sınırlı Hamle Modu** etkinleştirildiğinde kullanıcı belirlenen hamle bütçesi içinde peynire ulaşmak zorundadır (`Önerilen` butonu BFS en kısa yoluna göre dengeli limit hesaplar).
- Alt kısımdaki **mavi-kırmızı 10 parçalı çubuk**, tek oyuncu/AI modunda kalan-harcanan hamle oranını, çoklu oyuncu modunda iki oyuncunun hamle dengesini gerçek zamanlı gösterir.

---

## 4. TCP Soket Protokol Spesifikasyonu

İletişim, TCP üzerinde UTF-8 kodlamalı ve satır sonu (`\n`) ile ayrılmış alanlardan (`|`) oluşur:

| Yön | Mesaj Formatı | Açıklama |
| :--- | :--- | :--- |
| İstemci → Sunucu | `JOIN\|<oyuncuAdı>` | Odaya katılım isteği |
| Sunucu → İstemci | `WELCOME\|<id>\|<ad>` | Atanan oyuncu ID'si (`1` veya `2`) |
| Sunucu → İstemciler | `INIT\|<haritaAdı>\|<ızgara>\|<limitAktif>\|<limit>\|<sıraTabanlı>\|<ad1>\|<ad2>` | Harita ve oyun kurallarının senkronizasyonu |
| İstemci → Sunucu | `MOVE\|<UP\|DOWN\|LEFT\|RIGHT>` | Oyuncu hareket talebi |
| Sunucu → İstemciler | `STATE\|<p1R>\|<p1C>\|<p1Dir>\|<p1M>\|<p1Out>\|<p2...>\|<turn>\|<over>\|<win>\|<olay>` | Tüm oyun durumunun otoriter yayını |
| Sunucu → İstemci | `FEEDBACK\|<WALL\|TURN\|WAIT\|OVER>\|<mesaj>` | Geçersiz hamle veya bekleme bildirimi |
| Çift Yönlü | `CHAT\|<gönderen>\|<metin>` | Oyuncular arası anlık sohbet mesajı |
| İstemci → Sunucu | `REMATCH` | Aynı odada yeni tur (rövanş) başlatma |

---

## 5. Test Senaryoları (Test Cases)

Ödev kapsamında istenen **3 adet temel test senaryosu** hem dokümante edilmiş hem de **JUnit 5** ile otomatize edilmiştir.

### Test Case 1 (`TC-01`): Labirent Hareketi, Duvar Çarpışması ve Hamle Modu

- **Test Sınıfı:** `com.labirent.MazeAndMoveModeTest`
- **Amaç:** Farenin geçerli/geçersiz hareketlerinin, duvar çarpışmasının, kazanma koşulunun ve sınırlı hamle modunun doğrulanması.

| Alt Test ID | Önkoşul | Test Adımları | Beklenen Sonuç | Gerçekleşen | Durum |
| :--- | :--- | :--- | :--- | :--- | :---: |
| `TC-01.1` | 5x7 kontrollü labirent, P1 `(1,1)` konumunda, hamle `0` | 1. `UP` yönüne hareket dene (duvar).<br>2. `RIGHT` yönüne hareket et (yol). | Duvar çarpışması `BLOCKED_WALL` dönmeli, konum `(1,1)` ve hamle `0` kalmalı; `RIGHT` hamlesinde konum `(1,2)` ve hamle `1` olmalı. | Beklendiği gibi çalıştı | **BAŞARILI** |
| `TC-01.2` | Sınırlı Hamle Modu aktif (`limit=8`), peynir `(3,5)` konumunda | 1. 4 adım sağa, 2 adım aşağı giderek peynire ulaş. | Peynirde `WON`, `gameOver=true`, `winner=1`, hamle `6`, kalan hamle `2`. | Beklendiği gibi çalıştı | **BAŞARILI** |
| `TC-01.3` | Sınırlı Hamle Modu aktif (`limit=5`) | 1. Peynire ulaşmadan 5 kez ileri-geri hareket et.<br>2. 6. hareketi dene. | 5. hamlede `OUT_OF_MOVES`, `gameOver=true`, kalan hamle `0`; 6. hamlede `GAME_ALREADY_OVER`. | Beklendiği gibi çalıştı | **BAŞARILI** |

### Test Case 2 (`TC-02`): Bilgisayar (AI) Peyniri Bulma Algoritmaları

- **Test Sınıfı:** `com.labirent.PathfinderTest`
- **Amaç:** BFS, A* ve DFS algoritmalarının tüm hazır ve rastgele haritalarda geçerli yol bulduğunu, BFS ile A*'ın optimal sonucu verdiğini ve kapalı labirentlerde güvenli davrandığını doğrulamak.

| Alt Test ID | Önkoşul | Test Adımları | Beklenen Sonuç | Gerçekleşen | Durum |
| :--- | :--- | :--- | :--- | :--- | :---: |
| `TC-02.1` | `KLASIK`, `ARENA` ve `BUYUK` hazır haritaları yüklü | 1. Her haritada `BFS`, `A_STAR`, `DFS` çalıştır.<br>2. Adımların komşuluk ve yürünebilirliğini doğrula.<br>3. `ARENA` haritasında P1 ve P2 mesafelerini karşılaştır. | Tüm algoritmalar geçerli, kesintisiz ve duvardan geçmeyen yol bulmalı; `BFS == A* <= DFS`; `ARENA` haritasında `P1 == P2`. | Beklendiği gibi çalıştı | **BAŞARILI** |
| `TC-02.2` | 5 farklı seed ile `generateRandom(13, 19, seed)` | Her üretilen labirentte P1 ve P2 başlangıçlarından peynire BFS çalıştır. | Her iki oyuncu için her zaman geçerli çözüm yolu bulunmalı. | Beklendiği gibi çalıştı | **BAŞARILI** |
| `TC-02.3` | Peynirin etrafı duvarla tamamen kapalı test haritası | `BFS`, `A_STAR` ve `DFS` çalıştır. | Hata fırlatmadan `found=false`, boş yol listesi ve `moveCount=-1` dönmeli. | Beklendiği gibi çalıştı | **BAŞARILI** |
| `TC-02.4` | Klasik labirentte canlı arama ve DFS keşif yürüyüşü | DFS `explorationWalk` adımlarının komşuluğunu ve BFS aktif dal (`getBranchTo`) tutarlılığını doğrula. | DFS yürüyüşündeki tüm adımlar (geri dönüş dahil) komşu ve yürünebilir olmalı; BFS dalı başlangıçtan hedef hücreye eksiksiz uzanmalı. | Beklendiği gibi çalıştı | **BAŞARILI** |

### Test Case 3 (`TC-03`): Çoklu Kullanıcı TCP Soket Haberleşmesi ve Senkronizasyon

- **Test Sınıfı:** `com.labirent.MultiplayerSocketTest`
- **Amaç:** Gerçek TCP `ServerSocket` ve iki `GameClient` soket bağlantısı üzerinden hamle senkronizasyonu, otoriter duvar/sıra kontrolü, kazanan ilanı ve rövanş mekanizmasının doğrulanması.

| Alt Test ID | Önkoşul | Test Adımları | Beklenen Sonuç | Gerçekleşen | Durum |
| :--- | :--- | :--- | :--- | :--- | :---: |
| `TC-03.1` | `GameServer` dinamik portta başlatılmış, eşzamanlı mod | 1. 2 istemci `127.0.0.1` üzerinden bağlanır.<br>2. P1 duvara çarpmayı dener (`UP`).<br>3. P2 `LEFT`, P1 iki kez `RIGHT` göndererek peynire ulaşır. | Her iki istemci `WELCOME` ve `INIT` alır; P1 duvar için `WALL` uyarısı alır; oyun bitiminde her iki istemcide `winnerId=1`, `p1Moves=2`, `p2Moves=1` senkronize olur. | Beklendiği gibi çalıştı | **BAŞARILI** |
| `TC-03.2` | `GameServer` sıra tabanlı (`turnBased=true`) modda | 1. 2 istemci bağlanır (ilk sıra P1'de).<br>2. P2 sıra dışı hareket gönderir.<br>3. P1 hareket eder.<br>4. P1 `REMATCH` gönderir. | P2 `TURN` reddi alır; P1 hareketiyle sıra `2`'ye geçer; `REMATCH` sonrası her iki oyuncunun hamlesi `0` ve sıra `1` olarak sıfırlanır. | Beklendiği gibi çalıştı | **BAŞARILI** |

### Otomatik Test Çalıştırma Sonucu

```text
./test.sh
[         6 containers found      ]
[         6 containers successful ]
[         9 tests found           ]
[         9 tests successful      ]
[         0 tests failed          ]
```

---

## 6. Kurulum ve Çalıştırma Kılavuzu

### Linux / macOS
```bash
# Derleme ve tüm JUnit 5 testlerini çalıştırma
./test.sh

# Oyunu başlatma
./run.sh
```

### Windows (PowerShell / CMD)
```powershell
mkdir out\main, out\test
javac --release 17 -encoding UTF-8 -d out\main (Get-ChildItem -Recurse -Filter *.java src\main\java).FullName
java -cp out\main com.labirent.Main
```

### Aynı Ağda (LAN) İki Bilgisayarla Oynama
1. **1. Bilgisayar (Sunucu):** Modu `Çoklu Kullanıcı (Ağ / Soket)` seçin, portun (varsayılan `5555`) güvenlik duvarında izinli olduğundan emin olun ve **Sunucu Kur** butonuna tıklayın. Ekranda görünen `Yerel Ağ (LAN) IP` adresini 2. oyuncuya iletin.
2. **2. Bilgisayar (İstemci):** Modu `Çoklu Kullanıcı (Ağ / Soket)` seçin, `Sunucu IP` alanına 1. bilgisayarın LAN IP adresini ve aynı portu yazıp **Oyuna Katıl** butonuna tıklayın.
3. İki oyuncu da bağlandığında oyun otomatik başlar ve tüm hamleler TCP soket üzerinden senkronize edilir.
