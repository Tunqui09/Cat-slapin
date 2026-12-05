package com.catslapping.proxy;

import com.catslapping.client.CatCatalog;
import com.catslapping.client.CatClientEvents;
import com.catslapping.client.CatPreferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;

/** Client-only setup. This class is never loaded on a dedicated server. */
public class ClientProxy extends CommonProxy {
    @Override
    public void init() {
        super.init();
        CatPreferences.load();
        // re-reads cats.json now and every time resources reload (F3+T, language change...)
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager())
                .registerReloadListener(new CatCatalog());

        CatClientEvents events = new CatClientEvents();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    @Override
    public void runOnClientThread(Runnable task) {
        Minecraft.getMinecraft().addScheduledTask(task);
    }
}
