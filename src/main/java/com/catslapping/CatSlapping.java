package com.catslapping;

import com.catslapping.net.CatChannels;
import com.catslapping.net.CatRelay;
import com.catslapping.proxy.CommonProxy;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Common entrypoint (runs on dedicated servers too). The server's only job is relaying
 * which animal each player picked (and whether it is active), so everybody sees each other.
 * {@code acceptableRemoteVersions = "*"}: the mod is optional on either side.
 */
@Mod(modid = CatSlapping.MOD_ID, name = "Cat Slapping", version = "1.2",
        acceptedMinecraftVersions = "[1.8.9]", acceptableRemoteVersions = "*")
public class CatSlapping {
    public static final String MOD_ID = "catslapping";
    public static final Logger LOGGER = LogManager.getLogger("Cat Slapping");

    @SidedProxy(clientSide = "com.catslapping.proxy.ClientProxy", serverSide = "com.catslapping.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CatChannels.register();
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        CatRelay.clear();
    }
}
