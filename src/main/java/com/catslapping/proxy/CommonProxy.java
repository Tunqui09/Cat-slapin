package com.catslapping.proxy;

import com.catslapping.net.CatRelay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;

/** Runs on both sides (and is the whole thing on a dedicated server). */
public class CommonProxy {
    public void preInit() {
        // player login/logout events (they also fire on the integrated server)
        CatRelay relay = new CatRelay();
        FMLCommonHandler.instance().bus().register(relay);
        MinecraftForge.EVENT_BUS.register(relay);
    }

    public void init() {
    }

    /** Runs something on the client's main thread. Does nothing on a dedicated server. */
    public void runOnClientThread(Runnable task) {
    }
}
