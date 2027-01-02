# Map Yapımı Kılavuzu

Bu kılavuz, Campaign moduna sıfırdan yeni bir bölüm eklemeyi anlatır. Örnek olarak 3. bölümü yapacağız: oyuncu silahsız başlar, pompalıyı alır, düşmanları öldürür ve kapıdan çıkar.

Önce [1-7. adımları](#1-tiledda-yeni-map-aç) sırayla yap. Kapı, pusu gibi ek özellikler [Tarifler](#tarifler) kısmında, hata mesajları [en sonda](#bir-şey-çalışmıyorsa).

## Bir bölüm nelerden oluşur?

| Parça | Yeri | Ne yapar? |
|---|---|---|
| Harita | `src/main/resources/level3.tmx` | Zemin, duvarlar ve objelerin **yeri** |
| Bölüm dosyası | `src/main/resources/levels/level3.json` | Hangi düşman, **ne zaman**, kaç tane; bölüm nasıl biter |
| Sıra listesi | `CampaignManager.java` içindeki `LEVEL_ORDER` | Bölümün kaçıncı olduğu |
| Diyalog (isteğe bağlı) | `src/main/resources/dialogues/` | Baştaki ve sondaki konuşmalar |

Harita ile bölüm dosyası birbirine **obje isimleriyle** bağlanır. Haritaya `ambush` adlı bir alan koyarsın, JSON'da "`ambush` alanına girilince düşman çıkar" dersin.

## 1. Tiled'da yeni map aç

1. [Tiled](https://www.mapeditor.org/)'da **File > New > New Map** seç ve şunları gir:

   | Ayar | Değer |
   |---|---|
   | Orientation | Orthogonal |
   | Tile layer format | CSV |
   | Map size | **Fixed**, 32 × 24 tile (Infinite olmasın) |
   | Tile size | 16 × 16 px |

2. Map'i `src/main/resources/level3.tmx` olarak kaydet. Bu klasör önemli, tileset oradan bulunur.
3. **Map > Add External Tileset** ile aynı klasördeki `grund.tsx` dosyasını ekle.

**Boyut seçerken:** map en az **29 × 16 tile** olsun, daha küçüğünde haritanın dışı görünür. Bu sayı 16:9 ekran içindir; ultrawide (21:9) ekranlar için genişliği en az 38 yap.

> **Kısayol:** `level1.tmx` dosyasını kopyalayıp üzerinde değişiklik yaparsan 1. ve 2. adımlar hazır gelir.

## 2. Katmanları oluştur

**Layers** panelinde üç **Tile Layer** ve bir **Object Layer** olmalı. Alttan üste sıra:

| Sıra | Katman adı | Türü | Oyuncu | Mermi | Işık |
|---|---|---|---|---|---|
| 1 (en alt) | `zemin` | Tile | geçer | geçer | geçer |
| 2 | `dk2` | Tile | **geçemez** | **geçemez** | **geçemez** |
| 3 | `dk3` | Tile | **geçemez** | geçer | geçer |
| 4 (en üst) | `objeler` | Object | – | – | – |

- `dk2` duvar, `dk3` ise üstünden ateş edilebilen alçak engeldir.
- `dk2` ve `dk3` isimleri **birebir** böyle olmalı. `dk3` boş kalabilir ama katman yine de bulunmalı.
- Zemin katmanının adı serbest, yeter ki en altta olsun.
- Duvar olmasını tile'ın resmi değil, **hangi katmanda** olduğu belirler.

## 3. Zemini ve duvarları çiz

Bir tile'ın numarasını (ID) **Tilesets** panelinde üstüne tıklayınca **Properties** panelinde görürsün. Şu anki bölümlerde kullanılanlar:

| Ne | Tile ID | Katman |
|---|---|---|
| Zemin | 974 | `zemin` |
| Duvar: üst / orta / alt parça | 994 / 1039 / 1084 | `dk2` |
| İç kapı (2 × 3 tile) | 680-681, 725-726, 770-771 | `dk2` |

Örnek bölüm için:

1. `zemin` katmanını seç, kova aracıyla (**F**) her yeri 974 ile doldur.
2. `dk2` katmanını seç. Fırçayla (**B**) üste ve alta 3'er sıra, sola ve sağa 2'şer sütun duvar çiz.
3. Sağ duvarın ortasında 4 tile yüksekliğinde çıkış boşluğu bırak (üstten 11-14. sıralar). Silgi **E**.

**Dikkat:**

- **Geçitler en az 2 tile geniş olsun.** Oyuncu 64, bir tile ise oyunda 48 birimdir; 1 tile'lık aralığa sığmaz. Rahat geçiş için 3-4 tile bırak.
- **Düşmanlar duvarların içinden geçer.** Duvar oyuncuyu düşmandan korumaz, sadece mermiyi ve ışığı keser.
- Oyuncu haritanın dışına çıkamaz, çıkış boşluğu bırakmak sorun olmaz.

## 4. Objeleri koy

`objeler` katmanını seç. İki araç kullanacaksın:

- **Insert Point (I):** tek nokta. Oyuncu ve silahlar için.
- **Insert Rectangle (R):** alan. Düşman çıkışı, kapı ve tetikleyiciler için.

Her objeyi koyduktan sonra **Properties** panelindeki **Name** alanını doldur. Class/Type alanı kullanılmaz.

Örnek bölümün objeleri:

| Name | Şekil | X | Y | Genişlik | Yükseklik |
|---|---|---|---|---|---|
| `player` | nokta | 80 | 192 | | |
| `shotgun` | nokta | 160 | 192 | | |
| `spawn` | dikdörtgen | 320 | 80 | 128 | 224 |
| `exit` | dikdörtgen | 480 | 160 | 32 | 64 |

### Özel isimler

| Name | Anlamı |
|---|---|
| `player` | Oyuncunun doğduğu yer |
| `pistol`, `shotgun`, `smg`, `bayonet`, `time_gun` | Yerden alınan silah (`time_gun`: zamanı 10 saniye yavaşlatır) |
| `spawn` | Düşmanların çıktığı alan; yoksa harita kenarından gelirler |
| `exit` | Çıkış kapısı (`REACH_EXIT` için) |

Bunların dışında istediğin ismi verebilirsin (`ambush`, `left`, `gate`...), ama o isim JSON'da **kullanılmalı**. Kullanılmayan isim yazım hatası sayılır ve bölüm açılmaz.

**Kurallar:**

- İsimsiz obje olamaz.
- Sadece nokta ve dikdörtgen kullan. Elips, poligon, yazı ve tile objesi hata verir. Dikdörtgeni döndürme, açı dikkate alınmaz.
- `player` mutlaka olsun, duvara değmesin. Oyuncu noktanın ortasında doğar; her yönde 2 tile boşluk bırak.
- Aynı isimden birden fazla alan olabilir. Birkaç `spawn` koyarsan her düşman rastgele birinden çıkar.
- Aynı silahtan iki tane koyma; birini alınca ikisi de kaybolur.

## 5. Bölüm dosyasını yaz

`src/main/resources/levels/level3.json` dosyasını oluştur:

```json
{
    "id": "level3",
    "displayName": {"tr": "Mahzen", "en": "The Cellar"},
    "mapFile": "level3.tmx",
    "objectiveType": "REACH_EXIT",
    "startWeapons": [],
    "waves": [
        {"trigger": "shotgun", "delaySeconds": 1, "enemyType": "ENEMY2", "count": 2},
        {"delaySeconds": 4, "enemyType": "ENEMY2", "count": 3}
    ]
}
```

Okunuşu: oyuncu silahsız başlar. Pompalıyı aldıktan 1 saniye sonra 2 düşman, ondan 4 saniye sonra 3 düşman daha çıkar. Hepsi ölünce çıkış parlar; oyuncu oraya girince bölüm biter.

### Bölüm alanları

| Alan | Zorunlu | Açıklama |
|---|---|---|
| `id` | evet | Dosya adıyla aynı (`level3.json` → `level3`) |
| `displayName` | evet | Bölümün adı, hem `tr` hem `en` |
| `mapFile` | evet | Harita dosyası |
| `objectiveType` | evet | Bölümün nasıl biteceği, aşağıda |
| `objectiveValue` | duruma göre | Hedef sayısı; `REACH_EXIT` için yazma |
| `startWeapons` | hayır | `PISTOL`, `SHOTGUN`, `SMG`, `BAYONET`, `TIME_GUN`. `[]` silahsız demek; **hiç yazmazsan bütün silahlar verilir** |
| `waves` | evet | Düşman dalgaları, en az bir tane |
| `gates` | hayır | İç kapılar, [tarifi aşağıda](#iç-kapı-açmak) |
| `difficulty` | hayır | `NORMAL`, `ZOR` ya da `Ben Erlik Han'ım`. Yazmazsan oyuncunun ayarı geçerli olur |
| `introDialogueId`, `outroDialogueId` | hayır | Baştaki ve sondaki diyalog |

### Hedef türleri

| `objectiveType` | `objectiveValue` | Bölüm ne zaman biter? |
|---|---|---|
| `REACH_EXIT` | yok | Bütün dalgalar gelip öldükten sonra `exit` alanına girince |
| `KILL_COUNT` | öldürme sayısı | O kadar düşman ölünce |
| `SURVIVE_TIME` | saniye | O kadar süre hayatta kalınca |

`KILL_COUNT` ve `SURVIVE_TIME` bölümleri, bütün dalgalar gelip öldüyse hedef dolmadan da biter. 60 saniyelik bir bölüm istiyorsan dalgaları 60 saniyeye yay.

`REACH_EXIT` biten oyuncuyu doğrudan sıradaki bölüme geçirir; diğerleri bölüm seçme ekranına döner.

### Dalga alanları

| Alan | Zorunlu | Açıklama |
|---|---|---|
| `enemyType` | evet | `ENEMY`, `ENEMY2`, `ENEMY3`, `ENEMY4`, `ENEMY5` |
| `count` | evet | Düşman sayısı |
| `delaySeconds` | hayır | Bir önceki dalga **çıktıktan** kaç saniye sonra geleceği |
| `trigger` | hayır | Bu objeye dokunulmadan dalga gelmez; `delaySeconds` dokunulunca başlar |
| `spawnArea` | hayır | Düşmanların çıkacağı alan; yazmazsan `spawn` |
| `reveals` | hayır | Düşmanlar ölünce ortaya çıkacak obje |
| `quickTimeSeconds` | hayır | Dalgayı bıçaklı pusuya çevirir |

| Düşman | İsmi | En etkili silah |
|---|---|---|
| `ENEMY` | Günahkâr | `SMG` |
| `ENEMY2` | Zırhlı Robot | `SHOTGUN` |
| `ENEMY3` | Uyuşturucu Bağımlısı | `PISTOL` |
| `ENEMY4` | (henüz yok) | Hiçbiri; hepsinden orta hasar alır, bıçakla 2 vuruşta ölür |
| `ENEMY5` | (henüz yok) | Hepsi; her silahla tek vuruşta ölür |

**Dalgalar sırayla gelir:** 2. dalga gelmeden 3. dalga gelemez. Ama yeni dalga öncekinin **ölmesini beklemez**, sadece süreye ve `trigger`'a bakar. Oyuncu bir `trigger` alanına sırası gelmeden girdiyse oyun bunu hatırlar; sıra o dalgaya gelince tekrar girmesi gerekmez.

## 6. Bölümü listeye ekle

`src/main/java/io/github/pa3udi/infernum/CampaignManager.java` dosyasında:

```java
static final List<String> LEVEL_ORDER = List.of(
        "level1",
        "level2",
        "level3"
);
```

Son satırda virgül olmaz. Yazman gereken tek Java kodu bu. İlk bölüm hep açıktır, diğerleri bir önceki bitince açılır.

## 7. Dene

Önce testleri çalıştır. Listedeki her bölümün haritasını ve JSON'unu kontrol ederler:

```bash
./gradlew test
```

Sonra oyunu aç ve Campaign'den bölümü seç:

```bash
./gradlew run
```

Map'i her değiştirdiğinde Tiled'da kaydet, oyunu kapat ve yeniden `./gradlew run` yaz.

**Hızlı denemek için:**

- Bölümün kilidini açmadan denemek istersen `LEVEL_ORDER`'da geçici olarak en başa al. Sonra geri koymayı unutma.
- Oyunda `1` tuşunun solundaki tuş konsolu açar. `cheats 1` yazdıktan sonra `god` ölümsüzlük, `noclip` duvarlardan geçme verir. Kapatmak için `cheats 0`.

---

## Tarifler

### Bir alana girince düşman çıkarmak

1. Haritaya `ambush` adlı bir dikdörtgen koy. Oyuncunun yanından geçemeyeceği kadar geniş olsun.
2. Dalgaya `trigger` yaz:

```json
{"trigger": "ambush", "delaySeconds": 0.5, "enemyType": "ENEMY", "count": 3}
```

### Birkaç yönden saldırı

Her yön için bir alan çiz (`left`, `right`) ve her birine ayrı dalga yaz. `delaySeconds: 0` olanlar neredeyse aynı anda gelir:

```json
{"trigger": "ambush", "spawnArea": "left",  "enemyType": "ENEMY", "count": 2},
{"delaySeconds": 0,   "spawnArea": "right", "enemyType": "ENEMY", "count": 2}
```

### Düşmanlar ölünce eşya çıkarmak

Haritaya silahı normal şekilde koy, dalgaya `reveals` ekle:

```json
{"delaySeconds": 3, "enemyType": "ENEMY", "count": 3, "reveals": "bayonet"}
```

Bu dalga ve öncekiler ölene kadar silah görünmez ve alınamaz. **Bundan sonraki dalgaya mutlaka `trigger` koy**; yoksa o dalga beklemeden gelir ve eşya ancak onlar da ölünce çıkar.

### İç kapı açmak

1. Kapıyı `dk2` katmanına çiz. Oyuncu geçemesin diye boşluğu tamamen kapatsın.
2. Üstüne, kapı tile'larını tam kaplayan `gate` adlı bir dikdörtgen koy. Kapı açılınca dikdörtgenin **değdiği bütün `dk2` tile'ları** silinir; taşarsa yanındaki duvar da gider. Tam oturması için **View > Snapping > Snap to Grid** açık olsun.
3. Bölüm dosyasına, `waves` ile aynı seviyeye ekle:

```json
"gates": [{"object": "gate", "opensWith": "bayonet"}]
```

`opensWith` bir silah ya da herhangi bir alan olabilir; oyuncu ona dokununca kapı açılır. Kapı tekrar kapanmaz.

### Quick-time event (bıçaklı pusu)

Dalgaya `quickTimeSeconds` ekle:

```json
{"trigger": "ambush", "spawnArea": "left", "enemyType": "ENEMY", "count": 2, "quickTimeSeconds": 1.2}
```

- Silahlar iner. Düşman yaklaşınca zaman durur ve oyuncunun bıçağı kullanmak için 1,2 saniyesi olur. Kaçırırsa 1 can gider ve yeni bir şans gelir.
- Pusu birkaç dalgadan oluşuyorsa **hepsine** yaz. Oyun en son gelen dalgaya bakar; onda yoksa silahlar geri gelir.
- Oyuncunun bıçağı olmalı: `startWeapons` içinde `BAYONET` olsun ya da haritada `bayonet` bulunsun. Oyuncu pusudan **önce** onu almak zorunda kalsın, örneğin kapıyı bıçakla aç.
- Pusudan önceki odada düşman kalmasın; onlar da pusuya dahil olur.

Bunların hepsini bir arada görmek için `level2.tmx` ve `levels/level2.json` dosyalarına bak.

### Diyalog eklemek

`src/main/resources/dialogues/level3_intro.json`:

```json
[
    {
        "speaker": "Erlik Han",
        "portrait": "enemy2.png",
        "text": {"tr": "Buraya kadar geldin.", "en": "You made it this far."}
    }
]
```

Bölüm dosyasına da `"introDialogueId": "level3_intro"` ekle. Bölüm sonu için aynısını `outroDialogueId` ile yap. `portrait` isteğe bağlı, `tr` ve `en` zorunlu.

---

## Bir şey çalışmıyorsa

Bölüm listede "dosya hatalı" görünüyorsa, `./gradlew run` yazdığın terminalde sebebi yazar:

| Mesaj | Çözüm |
|---|---|
| `dk2 tile katmanı yok` / `dk3 ...` | Katmanı ekle ya da adını düzelt |
| `en alttaki katman zemin (tile) olmalı` | Zemin katmanını en alta taşı |
| `isimsiz obje var` | Objenin **Name** alanını doldur |
| `objesi dikdörtgen ya da nokta olmalı` | Objeyi silip nokta ya da dikdörtgen olarak yeniden koy |
| `haritada '...' objesi yok` | JSON'daki isim ile haritadaki aynı değil; büyük-küçük harf de fark eder |
| `objesi hiçbir yerde kullanılmıyor` | Yazım hatasını düzelt ya da objeyi sil |
| `oyuncu duvarın içinde ya da harita dışında doğuyor` | `player` objesini duvardan uzaklaştır |
| `quickTimeSeconds için bıçak (bayonet) gerekli` | Haritaya `bayonet` koy ya da başlangıç silahlarına ekle |
| `id '...', dosya adı '...'` | `id` ile dosya adını aynı yap |
| `Bölüm okunamadı` | JSON yazımı bozuk: virgül, tırnak, parantez ya da alan adı |

Hata vermeden yanlış çalışıyorsa:

| Belirti | Olası sebep |
|---|---|
| Çıkış parlamıyor | Yaşayan düşman ya da tetiklenmemiş bir `trigger` var |
| Çıkışa girilemiyor | Çıkışın önünde `dk2` tile'ı kalmış |
| Düşmanlar harita kenarından geliyor | `spawn` objesi yok |
| Oyuncu bütün silahlarla başlıyor | `startWeapons` yazılmamış |
| Haritanın dışı görünüyor | Map 29 × 16 tile'dan küçük |

> **F12'ye Campaign'deyken basma.** Oynadığın haritanın çarpışma bilgisini, online sunucunun kullandığı `collision_flape.txt` dosyasının üstüne yazar.

## Son kontrol

- [ ] `zemin`, `dk2`, `dk3` ve obje katmanı var
- [ ] `player` var ve duvara değmiyor
- [ ] Bütün objelerin adı var
- [ ] Geçitler en az 2 tile geniş
- [ ] `id`, dosya adı ve `LEVEL_ORDER`'daki isim aynı
- [ ] `./gradlew test` geçiyor
- [ ] Bölümü baştan sona bir kez oynadın
