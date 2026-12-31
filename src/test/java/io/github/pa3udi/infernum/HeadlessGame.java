package io.github.pa3udi.infernum;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.controllers.AbstractControllerManager;
import com.badlogic.gdx.controllers.ControllerListener;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.I18NBundle;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Oyunu pencere, ekran kartı ve ses olmadan çalıştıran test ortamı.
 * Ekranlar, harita, Box2D ve ışıklar gerçektir; sadece OpenGL, girdi ve ses sahtedir.
 */
class HeadlessGame extends Jgame {

    static final float FRAME = 1f / 60f;

    /** Şu an basılı olan tuşlar ve fare düğmeleri. */
    final Set<Integer> keys = new HashSet<>();
    final Set<Integer> buttons = new HashSet<>();
    /** Sadece bir sonraki karede "yeni basıldı" sayılanlar. */
    private final Set<Integer> justKeys = new HashSet<>();
    private final Set<Integer> justButtons = new HashSet<>();
    int mouseX = 400, mouseY = 300;

    /** Çalınan sesler: "dosya@ses seviyesi". */
    final List<String> sounds = new ArrayList<>();
    /** Oluşturulmuş ama henüz silinmemiş OpenGL nesneleri, türe göre. */
    final Map<String, Integer> glObjects = new HashMap<>();
    /** Yapılan tüm OpenGL çağrılarının özeti. */
    int glHash = 1;

    private final Map<String, Texture> textures = new HashMap<>();
    private final BitmapFont font;
    private int nextHandle = 1;
    private float delta = FRAME;

    HeadlessGame(String difficulty) {
        GdxNativesLoader.load();
        Lwjgl3Preferences progress = new Lwjgl3Preferences(tempFile("progress"));
        Gdx.app = fake(Application.class, (p, m, a) -> switch (m.getName()) {
            case "getType" -> Application.ApplicationType.Desktop;
            case "getPreferences" -> progress;
            default -> null;
        });
        setStatic(CampaignManager.class, "instance", null); // önceki testin ilerlemesini at
        Gdx.gl = Gdx.gl20 = fake(GL20.class, this::gl);
        Gdx.gl30 = null;
        Gdx.graphics = fake(Graphics.class, (p, m, a) -> switch (m.getName()) {
            case "getWidth", "getBackBufferWidth" -> 800;
            case "getHeight", "getBackBufferHeight" -> 600;
            case "getDeltaTime" -> delta;
            default -> null;
        });
        Gdx.input = fake(Input.class, (p, m, a) -> switch (m.getName()) {
            case "isKeyPressed" -> keys.contains(a[0]);
            case "isKeyJustPressed" -> justKeys.contains(a[0]);
            case "isButtonPressed" -> buttons.contains(a[0]);
            case "isButtonJustPressed" -> justButtons.contains(a[0]);
            case "getX" -> mouseX;
            case "getY" -> mouseY;
            default -> null;
        });
        FileHandle config = writeConfig(difficulty);
        Files real = new Lwjgl3Files();
        // Geliştiricinin kendi config.json dosyası testleri etkilemesin.
        Gdx.files = fake(Files.class, (p, m, a) ->
                a != null && "config.json".equals(a[0]) ? config : m.invoke(real, a));

        ConfigManager.loadConfig(); // önceki testten kalan ayarları at

        Controllers.preferredManager = NoControllers.class.getName();
        installAssets();
        font = new BitmapFont();
        bundle = I18NBundle.createBundle(Gdx.files.internal("i18n/strings"), new Locale("en"), "UTF-8");
        rnd = new Random(1);
    }

    @Override
    public BitmapFont getFont(int size) {
        return font;
    }

    void press(int key) {
        justKeys.add(key);
    }

    void click(int button) {
        justButtons.add(button);
    }

    void frame() {
        frame(FRAME);
    }

    void frame(float seconds) {
        delta = seconds;
        getScreen().render(seconds);
        justKeys.clear();
        justButtons.clear();
    }

    /** Özel alanları okur; test edilen sınıflarda sadece test için erişim açmamak adına. */
    static Object get(Object target, String field) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(field);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException e) {
                // üst sınıfa bak
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
        }
        throw new AssertionError("Alan yok: " + field);
    }

    private Object gl(Object proxy, Method m, Object[] args) {
        String name = m.getName();
        glHash = glHash * 31 + name.hashCode();
        if (args != null) {
            for (Object a : args) if (a instanceof Number || a instanceof String) glHash = glHash * 31 + a.hashCode();
        }
        if (name.equals("glCheckFramebufferStatus")) return GL20.GL_FRAMEBUFFER_COMPLETE;
        if (name.equals("glGetShaderiv") || name.equals("glGetProgramiv")) {
            int what = (Integer) args[1];
            boolean status = what == GL20.GL_COMPILE_STATUS || what == GL20.GL_LINK_STATUS;
            ((IntBuffer) args[2]).put(0, status ? 1 : 0);
            return null;
        }
        if (name.startsWith("glDelete")) {
            count(name.substring("glDelete".length()), -1);
        } else if (m.getReturnType() == int.class && (name.startsWith("glGen") || name.startsWith("glCreate"))) {
            count(name.replaceFirst("glGen|glCreate", ""), 1);
            return nextHandle++;
        }
        return null;
    }

    private void count(String type, int change) {
        glObjects.merge(type, change, Integer::sum);
    }

    private void installAssets() {
        AssetManager manager = new AssetManager(null, false) {
            @Override
            public synchronized <T> T get(String path, Class<T> type) {
                if (type == Texture.class) {
                    return type.cast(textures.computeIfAbsent(path, k -> new Texture(Gdx.files.internal(k))));
                }
                return type.cast(fake(Sound.class, (p, m, a) -> {
                    if (m.getName().equals("play")) sounds.add(path + "@" + (a == null ? 1f : a[0]));
                    return null;
                }));
            }
        };
        setStatic(Assets.class, "manager", manager);
    }

    private static void setStatic(Class<?> type, String field, Object value) {
        try {
            Field f = type.getDeclaredField(field);
            f.setAccessible(true);
            f.set(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static FileHandle writeConfig(String difficulty) {
        FileHandle handle = tempFile("config");
        handle.writeString("{\"difficulty\":\"" + difficulty + "\"}", false, "UTF-8");
        return handle;
    }

    private static FileHandle tempFile(String name) {
        try {
            File file = File.createTempFile("infernum-" + name, null);
            file.delete(); // boş dosya geçerli bir kayıt değil
            file.deleteOnExit();
            return new FileHandle(file);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** null dönen çağrılar için dönüş tipinin sıfır değerini verir. */
    private static <T> T fake(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> {
            if (m.getName().equals("hashCode")) return System.identityHashCode(p);
            if (m.getName().equals("equals")) return p == a[0];
            Object result = handler.invoke(p, m, a);
            Class<?> r = m.getReturnType();
            if (result != null || !r.isPrimitive() || r == void.class) return result;
            if (r == boolean.class) return false;
            if (r == float.class) return 0f;
            if (r == long.class) return 0L;
            return 0;
        }));
    }

    /** Controllers sınıfı yansıma ile oluşturur. */
    public static class NoControllers extends AbstractControllerManager {
        @Override public void addListener(ControllerListener listener) {}
        @Override public void removeListener(ControllerListener listener) {}
        @Override public Array<ControllerListener> getListeners() { return new Array<>(); }
        @Override public void clearListeners() {}
    }
}
