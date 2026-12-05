package com.catslapping.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/**
 * Client-side game events: the tick loop, the player renderer, the pause-menu button and
 * connecting to / leaving a world. Registered on both the Forge and the FML event bus.
 */
public class CatClientEvents {
    /** Id of the "Cat Slapping Options" button in the pause menu (any number the vanilla buttons do not use). */
    private static final int OPEN_OPTIONS_BUTTON_ID = 7331;
    private static final int BUTTON_WIDTH = 130;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MARGIN = 6;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.START) {
            // what the crosshair points at BEFORE this tick's clicks are processed
            PunchTracker.updateAim(mc);
            return;
        }

        // end of tick: look for new arm swings, then ask "is my animal showing?"
        // -> tell the server (so others see it) and drive the music (local only)
        PunchTracker.scanSwings(mc);
        EntityPlayerSP me = mc.thePlayer;
        boolean active = me != null && mc.theWorld != null
                && !CatPreferences.isOff()
                && PunchTracker.localActive(me);
        CatNet.updateActive(active);
        CatMusic.update(mc, active && CatPreferences.musicOn());
    }

    /** Swaps the player model for the cat while the player is punching. */
    @SubscribeEvent
    public void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (CatSpriteRenderer.draw(event.entityPlayer, event.partialRenderTick, event.x, event.y, event.z)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onConnected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        PunchTracker.clear();
        CatNet.onJoin();
    }

    @SubscribeEvent
    public void onDisconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        CatMusic.stop(Minecraft.getMinecraft().getSoundHandler());
        PunchTracker.clear();
        CatNet.onLeave();
    }

    /** Adds the "Cat Slapping Options" button in the bottom-left corner of the pause menu (Esc). */
    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public void onGuiInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.gui instanceof GuiIngameMenu) {
            event.buttonList.add(new GuiButton(OPEN_OPTIONS_BUTTON_ID, MARGIN,
                    event.gui.height - BUTTON_HEIGHT - MARGIN, BUTTON_WIDTH, BUTTON_HEIGHT,
                    I18n.format("catslapping.button")));
        }
    }

    @SubscribeEvent
    public void onGuiAction(GuiScreenEvent.ActionPerformedEvent.Post event) {
        if (event.gui instanceof GuiIngameMenu && event.button.id == OPEN_OPTIONS_BUTTON_ID) {
            Minecraft.getMinecraft().displayGuiScreen(new CatSlappingScreen(event.gui));
        }
    }
}
