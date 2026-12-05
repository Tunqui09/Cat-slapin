package com.catslapping.client;

import com.catslapping.client.CatPreferences.Trigger;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Turns arm swings into a "slapping streak". The animal is shown while the streak is alive, i.e. until
 * the linger time passes without a new matching swing.
 * <ul>
 *   <li>For <b>our own</b> player the swing is checked against the options chosen in the menu
 *       (base: hitting a tree with an empty hand; optionally blocks, mobs, or any click).</li>
 *   <li>For <b>other</b> players we trust what they report through the server ({@link CatNet}).
 *       Only when we were never told anything (no mod on the server / on their side) do we fall back to
 *       the old rule: an empty-hand swing shows the default animal.</li>
 * </ul>
 * Swings are found by looking at every player's swing animation once per tick.
 */
public final class PunchTracker {
    /** Ticks the animal stays after the last empty-hand punch. */
    public static final int FIST_LINGER_TICKS = 8;
    /** Ticks it stays after the last swing of any other kind (a sword is swung less often than a fist). */
    public static final int OTHER_LINGER_TICKS = 14;
    /** "No punch yet" marker, far enough in the past to never look recent. */
    public static final int NEVER = -1000000;

    /** Per-player state. Times are the player's own {@code ticksExisted}. */
    private static final class Streak {
        int start = NEVER;      // tick at which the current slapping streak began
        int until = NEVER;      // last tick at which the streak is still alive (last swing + linger)
        boolean swinging;       // swing animation state seen on the previous tick
        int swingTime;
    }

    private static final Map<UUID, Streak> STREAKS = new HashMap<UUID, Streak>();

    private PunchTracker() {
    }

    public static void clear() {
        STREAKS.clear();
    }

    private static Streak streakOf(EntityPlayer player) {
        Streak streak = STREAKS.get(player.getUniqueID());
        if (streak == null) {
            streak = new Streak();
            STREAKS.put(player.getUniqueID(), streak);
        }
        return streak;
    }

    private static boolean isLocal(EntityPlayer player) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.thePlayer != null && mc.thePlayer.getUniqueID().equals(player.getUniqueID());
    }

    /** Called at the end of every client tick: finds the players that started a new swing. */
    @SuppressWarnings("unchecked")
    public static void scanSwings(Minecraft mc) {
        World world = mc.theWorld;
        if (world == null) {
            return;
        }
        List<EntityPlayer> players = world.playerEntities;
        for (EntityPlayer player : players) {
            Streak streak = streakOf(player);
            // a swing is new if the animation was idle before, or restarted (the counter went back down)
            boolean fresh = player.isSwingInProgress
                    && (!streak.swinging || player.swingProgressInt < streak.swingTime);
            streak.swinging = player.isSwingInProgress;
            streak.swingTime = player.swingProgressInt;
            if (fresh) {
                onSwing(player, streak);
            }
        }
        if (STREAKS.size() > players.size()) {
            Iterator<UUID> it = STREAKS.keySet().iterator();
            while (it.hasNext()) {
                if (world.getPlayerEntityByUUID(it.next()) == null) {
                    it.remove();
                }
            }
        }
    }

    private static void onSwing(EntityPlayer player, Streak streak) {
        boolean local = isLocal(player);
        if (!local && CatNet.remote(player.getUniqueID()) != null) {
            return; // that player tells us by himself when his animal is active
        }

        int linger = player.isSpectator() ? 0 : (local ? lingerForLocalSwing(player) : lingerForLegacySwing(player));
        if (linger == 0) {
            streak.start = NEVER;
            streak.until = NEVER;
            return;
        }

        int now = player.ticksExisted;
        boolean continuing = now <= streak.until;
        if (!continuing) {
            streak.start = now;
        }
        streak.until = now + linger;
    }

    /** Was the block under the crosshair a log the last time we looked? (the block may already be gone when the last swing of a break happens) */
    private static boolean lastAimedLog = false;
    private static boolean lastAimedBlock = false;

    private static boolean isAir(IBlockState state) {
        return state.getBlock().getMaterial() == Material.air;
    }

    private static boolean isLog(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof BlockLog;
    }

    /** Called at the start of every client tick: remembers what the crosshair points at. */
    public static void updateAim(Minecraft mc) {
        lastAimedLog = false;
        lastAimedBlock = false;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (mc.theWorld != null && hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            IBlockState state = mc.theWorld.getBlockState(hit.getBlockPos());
            lastAimedBlock = !isAir(state);
            lastAimedLog = isLog(state);
        }
    }

    /** 0 = this swing does not match any enabled situation. */
    private static int lingerForLocalSwing(EntityPlayer player) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean emptyHand = player.getHeldItem() == null;

        MovingObjectPosition target = mc.objectMouseOver;
        boolean aimsAtEntity = target != null && target.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY;

        boolean aimedBlock = lastAimedBlock;
        boolean aimedLog = lastAimedLog;
        if (target != null && target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && mc.theWorld != null) {
            IBlockState state = mc.theWorld.getBlockState(target.getBlockPos());
            aimedBlock |= !isAir(state);
            aimedLog |= isLog(state);
        }
        // a swing only counts as "hitting a block" when the player is really attacking, not right-clicking
        boolean attacking = mc.gameSettings.keyBindAttack.isKeyDown()
                || (mc.playerController != null && mc.playerController.getIsHittingBlock());
        boolean hittingBlock = attacking && aimedBlock;
        boolean hittingLog = attacking && aimedLog;

        int linger = 0;
        if (hittingLog && emptyHand && CatPreferences.triggerOn(Trigger.TREES_BARE_HAND)) {
            linger = Math.max(linger, FIST_LINGER_TICKS);
        }
        if (hittingLog && !emptyHand && CatPreferences.triggerOn(Trigger.TREES_ITEM)) {
            linger = Math.max(linger, OTHER_LINGER_TICKS);
        }
        if (hittingBlock && emptyHand && CatPreferences.triggerOn(Trigger.BLOCKS_BARE_HAND)) {
            linger = Math.max(linger, FIST_LINGER_TICKS);
        }
        if (hittingBlock && !emptyHand && CatPreferences.triggerOn(Trigger.BLOCKS_ITEM)) {
            linger = Math.max(linger, OTHER_LINGER_TICKS);
        }
        if (aimsAtEntity && CatPreferences.triggerOn(Trigger.ENTITIES)) {
            linger = Math.max(linger, OTHER_LINGER_TICKS);
        }
        if (CatPreferences.triggerOn(Trigger.ANY_CLICK)) {
            // every swing counts: air, block, mob, anything
            linger = Math.max(linger, OTHER_LINGER_TICKS);
        }
        return linger;
    }

    private static int lingerForLegacySwing(EntityPlayer player) {
        return player.getHeldItem() == null ? FIST_LINGER_TICKS : 0;
    }

    /** Is OUR animal showing right now? (drives the music and what we tell the server) */
    public static boolean localActive(EntityPlayer player) {
        Streak streak = STREAKS.get(player.getUniqueID());
        return streak != null && !player.isSpectator() && !player.isInvisible() && player.ticksExisted <= streak.until;
    }

    /**
     * Ticks since the streak began (with the partial tick added), or -1 if this player is not slapping
     * right now and should be drawn normally.
     */
    public static float streakTicks(EntityPlayer player, float partialTick) {
        UUID id = player.getUniqueID();
        boolean local = isLocal(player);
        CatNet.Remote remote = local ? null : CatNet.remote(id);

        if (remote != null) {
            // that player reports himself whether his animal is active
            Streak streak = streakOf(player);
            if (!remote.active()) {
                if (streak.start != NEVER) {
                    streak.start = NEVER;
                    streak.until = NEVER;
                }
                return -1.0F;
            }
            if (streak.start == NEVER) {
                streak.start = player.ticksExisted;
                streak.until = player.ticksExisted;
            }
            return Math.max(0.0F, player.ticksExisted - streak.start + partialTick);
        }

        Streak streak = STREAKS.get(id);
        if (streak == null) {
            return -1.0F;
        }
        if (!local && player.getHeldItem() != null) {
            return -1.0F; // legacy rule
        }
        if (player.ticksExisted > streak.until) {
            return -1.0F;
        }
        return Math.max(0.0F, player.ticksExisted - streak.start + partialTick);
    }
}
