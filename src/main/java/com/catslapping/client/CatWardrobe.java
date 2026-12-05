package com.catslapping.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

/** Decides which animal (if any) a given player should be drawn as. */
public final class CatWardrobe {
    private CatWardrobe() {
    }

    /** The look for this player, or null if there is none (the player picked "None"). */
    public static CatLook lookFor(EntityPlayer player) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean itsMe = mc.thePlayer != null && mc.thePlayer.getUniqueID().equals(player.getUniqueID());
        String id;
        if (itsMe) {
            id = CatPreferences.chosenId();
        } else {
            CatNet.Remote remote = CatNet.remote(player.getUniqueID());
            id = remote != null ? remote.id() : CatCatalog.DEFAULT_ID;
        }

        if (CatCatalog.NONE_ID.equals(id)) {
            return null;
        }
        // an id we do not know (e.g. another player has a newer version) falls back to the default animal
        CatLook look = CatCatalog.find(id);
        return look != null ? look : CatCatalog.standard();
    }
}
