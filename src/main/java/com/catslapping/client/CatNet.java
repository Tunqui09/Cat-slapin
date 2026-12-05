package com.catslapping.client;

import com.catslapping.net.CatChannels;
import com.catslapping.net.StateMessage;
import net.minecraft.client.Minecraft;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client side: tells the server what we picked / whether we are slapping, and remembers what others report. */
public final class CatNet {
    /** What the server told us about another player. */
    public static final class Remote {
        private final String id;
        private final boolean active;

        Remote(String id, boolean active) {
            this.id = id;
            this.active = active;
        }

        public String id() {
            return id;
        }

        public boolean active() {
            return active;
        }
    }

    private static final Map<UUID, Remote> OTHERS = new ConcurrentHashMap<UUID, Remote>();
    private static volatile boolean sentActive = false;
    /** Our pick still has to be (re)sent; it goes out on the next tick we are really connected. */
    private static volatile boolean announcePending = false;

    private CatNet() {
    }

    /** Called when the server announces another player's state (already on the main thread). */
    public static void receive(UUID who, String id, boolean active) {
        if (id.isEmpty()) {
            OTHERS.remove(who);
        } else {
            OTHERS.put(who, new Remote(id, active));
        }
    }

    /** We just connected to a world / server: tell it our pick as soon as we can. */
    public static void onJoin() {
        OTHERS.clear();
        sentActive = false;
        announcePending = true;
    }

    public static void onLeave() {
        OTHERS.clear();
        sentActive = false;
        announcePending = false;
    }

    /** Re-sends our pick (called when the player picks another animal). */
    public static void announceSelf() {
        announcePending = true;
    }

    /** Called every tick with "is my animal showing right now"; only talks to the server when something changes. */
    public static void updateActive(boolean active) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.getNetHandler() == null) {
            return; // not in a world
        }
        if (active != sentActive) {
            sentActive = active;
            announcePending = true;
        }
        if (announcePending) {
            announcePending = false;
            CatChannels.CHANNEL.sendToServer(new StateMessage(CatPreferences.chosenId(), sentActive));
        }
    }

    /** What another player reported, or null if we were never told (server or player without Cat Slapping). */
    public static Remote remote(UUID player) {
        return OTHERS.get(player);
    }
}
