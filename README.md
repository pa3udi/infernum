# INFERNUM

> A top-down survival shooter built with **Java + LibGDX**.  
> Survive endless waves, play the campaign or team up online. Use the right weapon on the right enemy.

---

## 🇬🇧 English

### Screenshots
![screenshot](screenshots/4.png)
![screenshot](screenshots/3.png)
![screenshot](screenshots/2.png)
![screenshot](screenshots/1.png)


---

### Game Modes

- **Endless** — survive as long as you can; enemies spawn faster as you score
- **Campaign** — levels with dialogue, weapon pickups and objectives *(early draft: 2 levels)*
- **Multiplayer** — co-op on a server you host yourself, 2 players by default
- **Tutorial** — learn the weapons and enemies

---

### Features

- **Top-down twin-stick shooter** — keyboard + mouse or gamepad
- **3 enemy types**, each weak to a different weapon
- **3 ranged weapons** + **1 melee (bayonet)**
- Blood particles & dust effects
- Score-based difficulty scaling — enemies spawn faster as you score
- Bayonet mechanic — kill 2+ enemies at once to regenerate HP
- Difficulty settings: **Normal**, **Hard**, **Ben Erlik Han'ım**
- Tiled maps with collision layers, dynamic lighting & custom shaders
- Turkish and English
- Sound effects for every weapon and enemy type

---

### Weapon x Enemy Matchup

This game has a **rock-paper-scissors** damage system.  
Each enemy type has one weapon that shreds it — and weapons that barely scratch it.

| Enemy | Name | Best Weapon | Damage | Other Weapons |
|-------|------|------------|--------|---------------|
| Type 1 | Günahkâr *(Sinner)* | **SMG** `[3]` | 15 dmg/bullet | Shotgun: 2 • Pistol: 3 |
| Type 2 | Zırhlı Robot *(Armored Robot)* | **Shotgun** `[2]` | 30 dmg/bullet | SMG: 5 • Pistol: 9 |
| Type 3 | Uyuşturucu Bağımlısı *(Addict)* | **Pistol** `[1]` | 8 dmg/bullet | SMG: 2 • Shotgun: 1 |

> **Bayonet** (Right click / RB) — instant kill in melee range, works on all types.  
> Kill 2+ with one swing → **+1 HP regen**. Kill 3+ → **+2 HP regen**.

---

### Controls

| Action | Keyboard + Mouse | Gamepad |
|--------|-----------------|---------|
| Move | `WASD` | Left Stick |
| Aim | Mouse | Right Stick |
| Shoot | `Left Click` | `RT` |
| Bayonet | `Right Click` | `RB` |
| Switch weapon | `1` / `2` / `3` / `4` | `X` / `Y` / `B` / `A` |
| Pause | `ESC` | — |
| Quit | `Q` | — |

---

### How to Run

**Requirements:** JDK 25 (Gradle is included through the wrapper)

```bash
git clone https://github.com/pbodyMRTF/infernum.git
cd infernum
./gradlew run
```

Or build and run the JAR:

```bash
./gradlew dist
java -jar build/dist/infernum-v1.3-dist.jar
```

### Hosting an Online Game

Run the server from the repository root, because it needs `collision_flape.txt` from there:

```bash
./gradlew serverDist
java -jar build/dist/infernum-server-v1.3-dist.jar
```

1. Players choose **Multiplayer** and enter the server's IP address. The server uses TCP port `54555`.
2. When everyone has joined, type `start` in the server console.

The match runs only while the server is full. To change the player count (1–8), type `maxp <n>` before anyone joins. `help` lists all commands.

---

### Built With

- [LibGDX](https://libgdx.com/) game framework
- [Tiled](https://www.mapeditor.org/) map editor
- [Box2D](https://box2d.org/) and [box2dlights](https://github.com/libgdx/box2dlights) for lighting
- [KryoNet](https://github.com/EsotericSoftware/kryonet) for networking

---

---

## 🇹🇷 Türkçe

### Ekran Görüntüleri
![screenshot](screenshots/4tr.png)
![screenshot](screenshots/3.png)
![screenshot](screenshots/2.png)
![screenshot](screenshots/1.png)
---

### Oyun Modları

- **Sonsuz Oyun** — dayanabildiğin kadar dayan; skorun arttıkça düşmanlar daha sık gelir
- **Hikâye** — diyaloglu, yerden silah alınan, hedefli bölümler *(erken taslak: 2 bölüm)*
- **Çevrimiçi Oyna** — kendi kurduğun sunucuda birlikte oyna, varsayılan 2 oyuncu
- **Eğitim** — silahları ve düşmanları öğren

---

### Özellikler

- **Yukarıdan bakış nişancı oyunu** — klavye + fare veya gamepad
- **3 farklı düşman tipi**, her biri farklı silaha karşı zayıf
- **3 menzilli silah** + **1 yakın dövüş (bayonet)**
- Kan ve toz parçacık efektleri
- Skora bağlı zorluk artışı — öldürdükçe düşmanlar daha sık gelir
- Bayonet mekaniği — aynı anda 2+ öldürünce can yenilenir
- Zorluk seviyeleri: **Normal**, **Zor**, **Ben Erlik Han'ım**
- Çarpışma katmanlı Tiled haritalar, dinamik ışıklandırma ve özel GLSL shader'lar
- Türkçe ve İngilizce
- Her silah ve düşman için ses efekti

---

### Silah x Düşman Eşleşmesi

Oyunda bir **taş-kâğıt-makas** hasar sistemi var.  
Her düşman tipinin bir zayıf noktası var — yanlış silahla çok az hasar verirsin.

| Düşman | İsim | En İyi Silah | Hasar | Diğer Silahlar |
|--------|------|-------------|-------|----------------|
| Tip 1 | Günahkâr | **SMG** `[3]` | 15 hasar/mermi | Pompalı: 2 • Tabanca: 3 |
| Tip 2 | Zırhlı Robot | **Pompalı** `[2]` | 30 hasar/mermi | SMG: 5 • Tabanca: 9 |
| Tip 3 | Uyuşturucu Bağımlısı | **Tabanca** `[1]` | 8 hasar/mermi | SMG: 2 • Pompalı: 1 |

> **Bayonet** (Sağ tık / RB) — yakın mesafede anlık öldürme, tüm tiplere karşı çalışır.  
> 1 vuruşta 2+ öldür → **+1 can yenilenir**. 3+ öldür → **+2 can yenilenir**.

---

### Kontroller

| Eylem | Klavye + Fare | Gamepad |
|-------|--------------|---------|
| Hareket | `WASD` | Sol Analog |
| Nişan | Fare | Sağ Analog |
| Ateş | `Sol Tık` | `RT` |
| Bayonet | `Sağ Tık` | `RB` |
| Silah değiştir | `1` / `2` / `3` / `4` | `X` / `Y` / `B` / `A` |
| Duraklat | `ESC` | — |
| Çıkış | `Q` | — |

---

### Nasıl Çalıştırılır

**Gereksinimler:** JDK 25 (Gradle, wrapper ile birlikte gelir)

```bash
git clone https://github.com/pbodyMRTF/infernum.git
cd infernum
./gradlew run
```

Ya da JAR oluşturup çalıştır:

```bash
./gradlew dist
java -jar build/dist/infernum-v1.3-dist.jar
```

### Çevrimiçi Oyun Kurma

Sunucuyu deponun ana klasöründe çalıştır; oradaki `collision_flape.txt` dosyasına ihtiyacı var:

```bash
./gradlew serverDist
java -jar build/dist/infernum-server-v1.3-dist.jar
```

1. Oyuncular **Çevrimiçi Oyna**'yı seçip sunucunun IP adresini yazar. Sunucu TCP `54555` portunu kullanır.
2. Herkes bağlanınca sunucu konsoluna `start` yaz.

Oyun yalnızca sunucu doluyken ilerler. Oyuncu sayısını (1–8) değiştirmek için kimse bağlanmadan `maxp <n>` yaz. `help` bütün komutları gösterir.

---

### Kullanılan Teknolojiler

- [LibGDX](https://libgdx.com/) oyun framework'ü
- [Tiled](https://www.mapeditor.org/) harita editörü
- Işıklandırma için [Box2D](https://box2d.org/) ve [box2dlights](https://github.com/libgdx/box2dlights)
- Ağ bağlantısı için [KryoNet](https://github.com/EsotericSoftware/kryonet)