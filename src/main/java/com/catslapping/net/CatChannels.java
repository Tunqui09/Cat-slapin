package com.catslapping.net;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** The network channel shared by client and server. */
public final class CatChannels {
    /** Longest animal id we accept over the wire. */
    public static final int MAX_ID_LENGTH = 24;

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("catslapping");

    private CatChannels() {
    }

    public static void register() {
        CHANNEL.registerMessage(StateMessage.Handler.class, StateMessage.class, 0, Side.SERVER);
        CHANNEL.registerMessage(AnnounceMessage.Handler.class, AnnounceMessage.class, 1, Side.CLIENT);
    }
}
