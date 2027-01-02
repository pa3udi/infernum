package io.github.pa3udi.infernum;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxRuntimeException;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Tiled haritasındaki obje katmanlarından okunan alanlar, objenin Name alanına göre.
 *
 * player                        oyuncunun doğduğu yer
 * pistol, shotgun, smg, bayonet, time_gun  yerden alınan silah
 * spawn                         düşmanların çıktığı alan (yoksa harita kenarı)
 * exit                          REACH_EXIT hedefinin kapısı
 * başka bir isim                levels/*.json içinde trigger, spawnArea ya da gates ile kullanılır
 */
class LevelObjects {

    static final String PLAYER = "player";
    static final String SPAWN  = "spawn";
    static final String EXIT   = "exit";

    private static final float MAP_SCALE   = 3f;  // haritanın çizildiği ölçek
    private static final float POINT_SIZE  = 48f; // tek nokta olarak konan objenin alanı
    private static final float PLAYER_SIZE = 64f;

    private final Map<String, Array<Rectangle>> areas = new HashMap<>();

    /** @throws GdxRuntimeException isimsiz ya da desteklenmeyen şekilde bir obje varsa */
    LevelObjects(TiledMap map) {
        for (MapLayer layer : map.getLayers()) {
            for (MapObject object : layer.getObjects()) {
                String name = object.getName();
                if (name == null || name.isBlank()) {
                    throw new GdxRuntimeException("'" + layer.getName() + "' katmanında isimsiz obje var");
                }
                if (!(object instanceof RectangleMapObject rectangle)) {
                    throw new GdxRuntimeException("'" + name + "' objesi dikdörtgen ya da nokta olmalı");
                }
                areas.computeIfAbsent(name, k -> new Array<>()).add(toWorld(rectangle.getRectangle()));
            }
        }
    }

    private static Rectangle toWorld(Rectangle r) {
        Rectangle world = new Rectangle(r.x * MAP_SCALE, r.y * MAP_SCALE, r.width * MAP_SCALE, r.height * MAP_SCALE);
        if (r.width == 0 || r.height == 0) {
            world.set(world.x - POINT_SIZE / 2f, world.y - POINT_SIZE / 2f, POINT_SIZE, POINT_SIZE);
        }
        return world;
    }

    Set<String> names() {
        return areas.keySet();
    }

    /** Bu isimdeki tüm alanlar; yoksa boş liste. */
    Array<Rectangle> get(String name) {
        return areas.getOrDefault(name, new Array<>());
    }

    /** Obje bir silahsa tipi, değilse null. */
    static Weapons.WeaponType weapon(String name) {
        for (Weapons.WeaponType type : Weapons.WeaponType.values()) {
            if (type.name().equals(name.toUpperCase(java.util.Locale.ROOT))) return type;
        }
        return null;
    }

    /** Oyuncunun sol alt köşesi; player objesi yoksa varsayılan yer. */
    Vector2 playerStart() {
        Array<Rectangle> start = get(PLAYER);
        if (start.isEmpty()) return new Vector2(AbstractGameScreen.SPAWN_X, AbstractGameScreen.SPAWN_Y);
        return start.first().getCenter(new Vector2()).sub(PLAYER_SIZE / 2f, PLAYER_SIZE / 2f);
    }

    /** Harita ile bölüm dosyası birbirini tutmuyorsa sorunu söyler, tutuyorsa null döner. */
    static String findProblem(LevelConfig level, TiledMap map) {
        if (!(map.getLayers().get(0) instanceof TiledMapTileLayer)) return "en alttaki katman zemin (tile) olmalı";
        if (!(map.getLayers().get("dk2") instanceof TiledMapTileLayer walls)) return "dk2 tile katmanı yok";
        if (!(map.getLayers().get("dk3") instanceof TiledMapTileLayer obstacles)) return "dk3 tile katmanı yok";

        LevelObjects objects = new LevelObjects(map);
        Set<String> known = new java.util.HashSet<>(Set.of(PLAYER, SPAWN, EXIT));
        for (int i = 0; i < level.waves.size; i++) {
            WaveConfig wave = level.waves.get(i);
            for (String name : new String[]{wave.trigger, wave.spawnArea, wave.reveals}) {
                if (name == null) continue;
                if (objects.get(name).isEmpty()) return (i + 1) + ". dalga: haritada '" + name + "' objesi yok";
                known.add(name);
            }
            if (wave.quickTimeSeconds > 0 && objects.get("bayonet").isEmpty() && level.startWeapons != null
                    && !level.startWeapons.contains(Weapons.WeaponType.BAYONET, true)) {
                return (i + 1) + ". dalga: quickTimeSeconds için bıçak (bayonet) gerekli";
            }
        }
        if (level.gates != null) {
            for (GateConfig gate : level.gates) {
                for (String name : new String[]{gate.object, gate.opensWith}) {
                    if (name == null || objects.get(name).isEmpty()) return "gates: haritada '" + name + "' objesi yok";
                    known.add(name);
                }
            }
        }
        if (level.objectiveType == LevelConfig.ObjectiveType.REACH_EXIT && objects.get(EXIT).isEmpty()) {
            return "REACH_EXIT için haritada 'exit' objesi gerekli";
        }
        for (String name : objects.names()) {
            if (!known.contains(name) && weapon(name) == null) {
                return "'" + name + "' objesi hiçbir yerde kullanılmıyor (yazım hatası olabilir)";
            }
        }
        Vector2 start = objects.playerStart();
        if (Player.isBlocked(start.x, start.y, (int) PLAYER_SIZE, (int) PLAYER_SIZE, walls, obstacles)) {
            return "oyuncu duvarın içinde ya da harita dışında doğuyor; 'player' objesini taşı";
        }
        return null;
    }
}
