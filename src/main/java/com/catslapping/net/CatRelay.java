package com.catslapping.net;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Server side. It does not know what the animals look like: it only remembers
 * "player X picked id Y and is slapping (or not)" and forwards that to the other players.
 */
public class CatRelay {
    private static final class State {
        final String id;
        final boolean active;

        State(String id, boolean active) {
            this.id = id;
            this.active = active;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof State)) {
                return false;
            }
            State other = (State) o;
            return active == other.active && id.equals(other.id);
        }

        @Override
        public int hashCode() {
            return id.hashCode() * 31 + (active ? 1 : 0);
        }
    }

    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9_]{1," + CatChannels.MAX_ID_LENGTH + "}");
    private static final Map<UUID, State> STATES = new ConcurrentHashMap<UUID, State>();

    public static void clear() {
        STATES.clear();
    }

    /** Called (on the server thread) when a client reports its state. */
    public static void accept(EntityPlayerMP player, String id, boolean active) {
        if (id == null || !VALID_ID.matcher(id).matches()) {
            return;
        }
        State state = new State(id, active);
        UUID who = player.getUniqueID();
        if (state.equals(STATES.put(who, state))) {
            return; // nothing changed
        }
        shout(who, id, active, player);
    }

    // a player who just connected learns everybody's state
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            EntityPlayerMP joined = (EntityPlayerMP) event.player;
            for (Map.Entry<UUID, State> e : STATES.entrySet()) {
                tell(joined, e.getKey(), e.getValue().id, e.getValue().active);
            }
        }
    }

    // and when someone leaves, everybody forgets them
    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            EntityPlayerMP left = (EntityPlayerMP) event.player;
            UUID who = left.getUniqueID();
            if (STATES.remove(who) != null) {
                shout(who, "", false, left);
            }
        }
    }

    private static void shout(UUID who, String id, boolean active, EntityPlayerMP except) {
        for (Object o : new ArrayList<Object>(except.mcServer.getConfigurationManager().playerEntityList)) {
            EntityPlayer other = (EntityPlayer) o;
            if (other != except && other instanceof EntityPlayerMP) {
                tell((EntityPlayerMP) other, who, id, active);
            }
        }
    }

    private static void tell(EntityPlayerMP target, UUID who, String id, boolean active) {
        // players that are not running Forge (vanilla clients) get nothing
        if (NetworkDispatcher.get(target.playerNetServerHandler.netManager) == null) {
            return;
        }
        CatChannels.CHANNEL.sendTo(new AnnounceMessage(who, id, active), target);
    }
}
