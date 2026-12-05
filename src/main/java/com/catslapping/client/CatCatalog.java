package com.catslapping.client;

import com.catslapping.CatSlapping;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The list of cats, read from {@code assets/catslapping/cats.json} every time resources reload.
 * Adding a cat is therefore just: drop two sprite sheets in the resources and add a line to that file.
 */
public final class CatCatalog implements IResourceManagerReloadListener {
    /** Pseudo id meaning "do not turn me into a cat". */
    public static final String NONE_ID = "none";
    /** Cat used until the player picks another one. */
    public static final String DEFAULT_ID = "calico";

    private static final ResourceLocation MANIFEST = CatSlapping.id("cats.json");
    private static volatile List<CatLook> looks = Collections.emptyList();
    private static boolean lazyTried = false;

    public static List<CatLook> all() {
        if (looks.isEmpty() && !lazyTried) {
            // the reload listener did not manage to fill the list yet: try once by hand
            lazyTried = true;
            new CatCatalog().onResourceManagerReload(Minecraft.getMinecraft().getResourceManager());
        }
        return looks;
    }

    /** The animal with this id, or null. */
    public static CatLook find(String id) {
        for (CatLook look : all()) {
            if (look.id().equals(id)) {
                return look;
            }
        }
        return null;
    }

    /** The default cat, or the first one in the file if the default is missing (null if there are none). */
    public static CatLook standard() {
        CatLook def = find(DEFAULT_ID);
        if (def != null) {
            return def;
        }
        List<CatLook> list = all();
        return list.isEmpty() ? null : list.get(0);
    }

    /** Translated name of an animal (lang key {@code catslapping.animal.<id>}), or the name in cats.json. */
    public static String nameOf(CatLook look) {
        String key = "catslapping.animal." + look.id();
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : look.label();
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        List<CatLook> loaded = new ArrayList<CatLook>();
        Reader reader = null;
        try {
            reader = new InputStreamReader(manager.getResource(MANIFEST).getInputStream(), Charset.forName("UTF-8"));
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            JsonArray cats = root.getAsJsonArray("cats");
            for (JsonElement element : cats) {
                JsonObject entry = element.getAsJsonObject();
                loaded.add(new CatLook(
                        entry.get("id").getAsString(),
                        entry.get("name").getAsString(),
                        entry.get("frames").getAsInt(),
                        texture(entry.get("front").getAsString()),
                        texture(entry.get("back").getAsString())));
            }
        } catch (Exception problem) {
            CatSlapping.LOGGER.error("Could not read " + MANIFEST, problem);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (java.io.IOException ignored) {
                    // nothing to do
                }
            }
        }
        looks = Collections.unmodifiableList(loaded);
    }

    private static ResourceLocation texture(String file) {
        return CatSlapping.id("textures/entity/" + file);
    }
}
