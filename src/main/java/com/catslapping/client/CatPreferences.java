package com.catslapping.client;

import net.minecraftforge.fml.common.Loader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Everything this player configured, remembered in {@code config/catslapping.properties}. */
public final class CatPreferences {
    /** Situations in which the animal can appear. Each one can be switched on or off; any enabled one is enough. */
    public enum Trigger {
        /** BASE behaviour: hitting a tree (logs) with an empty hand. */
        TREES_BARE_HAND("trees_bare_hand", true),
        /** Hitting a tree (logs) while holding an item. */
        TREES_ITEM("trees_item", false),
        /** Breaking any block (stone, dirt, ores...) with an empty hand. */
        BLOCKS_BARE_HAND("blocks_bare_hand", false),
        /** Breaking any block (stone, dirt, ores...) while holding an item or tool. */
        BLOCKS_ITEM("blocks_item", false),
        /** Hitting a mob or another player, with or without an item. */
        ENTITIES("entities", false),
        /** Any click at all: air, a block, a mob... whatever it hits. */
        ANY_CLICK("any_click", false);

        public final String key;
        final boolean byDefault;

        Trigger(String key, boolean byDefault) {
            this.key = key;
            this.byDefault = byDefault;
        }
    }

    private static final String KEY_CAT = "cat";
    private static final String KEY_MUSIC = "music";
    private static final String KEY_VOLUME = "music_volume";

    private static String chosen = CatCatalog.DEFAULT_ID;
    private static final Map<Trigger, Boolean> TRIGGERS = new EnumMap<>(Trigger.class);
    private static boolean music = true;
    private static final int DEFAULT_VOLUME = 80;
    private static int volume = DEFAULT_VOLUME;

    static {
        for (Trigger t : Trigger.values()) {
            TRIGGERS.put(t, t.byDefault);
        }
    }

    private CatPreferences() {
    }

    // ---- animal ----

    public static String chosenId() {
        return chosen;
    }

    public static boolean isOff() {
        return CatCatalog.NONE_ID.equals(chosen);
    }

    public static void choose(String id) {
        chosen = id;
        save();
        CatNet.announceSelf();
    }

    // ---- when it appears ----

    public static boolean triggerOn(Trigger t) {
        return TRIGGERS.get(t);
    }

    public static void setTrigger(Trigger t, boolean on) {
        TRIGGERS.put(t, on);
        save();
    }

    // ---- music ----

    public static boolean musicOn() {
        return music;
    }

    public static void setMusic(boolean on) {
        music = on;
        save();
    }

    /** 0..100 */
    public static int volume() {
        return volume;
    }

    public static void setVolume(int percent) {
        volume = Math.max(0, Math.min(100, percent));
        save();
    }

    /** Back to how the mod ships: calico cat, music on, and only "bare hands on trees". */
    public static void resetToDefaults() {
        chosen = CatCatalog.DEFAULT_ID;
        for (Trigger t : Trigger.values()) {
            TRIGGERS.put(t, t.byDefault);
        }
        music = true;
        volume = DEFAULT_VOLUME;
        save();
        CatNet.announceSelf();
    }

    // ---- file ----

    public static void load() {
        Path file = file();
        Path old = Loader.instance().getConfigDir().toPath().resolve("catmining.properties");
        if (!Files.exists(file)) {
            // the mod used to be called Cat Mining: keep the old pick if there is one
            if (Files.exists(old)) {
                file = old;
            } else {
                return;
            }
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            Properties props = new Properties();
            props.load(reader);
            chosen = props.getProperty(KEY_CAT, CatCatalog.DEFAULT_ID).trim();
            for (Trigger t : Trigger.values()) {
                TRIGGERS.put(t, Boolean.parseBoolean(props.getProperty(t.key, String.valueOf(t.byDefault)).trim()));
            }
            music = Boolean.parseBoolean(props.getProperty(KEY_MUSIC, "true").trim());
            try {
                volume = Math.max(0, Math.min(100, Integer.parseInt(props.getProperty(KEY_VOLUME, "80").trim())));
            } catch (NumberFormatException bad) {
                volume = 80;
            }
        } catch (IOException ignored) {
            // keep the defaults
        }
    }

    private static void save() {
        Properties props = new Properties();
        props.setProperty(KEY_CAT, chosen);
        for (Trigger t : Trigger.values()) {
            props.setProperty(t.key, String.valueOf(TRIGGERS.get(t)));
        }
        props.setProperty(KEY_MUSIC, String.valueOf(music));
        props.setProperty(KEY_VOLUME, String.valueOf(volume));
        try (Writer writer = Files.newBufferedWriter(file())) {
            props.store(writer, "Cat Slapping - animal (use \"none\" to turn it off), triggers, music");
        } catch (IOException ignored) {
            // not fatal: the choice just will not be remembered
        }
    }

    private static Path file() {
        return Loader.instance().getConfigDir().toPath().resolve("catslapping.properties");
    }
}
