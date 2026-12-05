package com.catslapping.net;

import com.catslapping.CatSlapping;
import com.catslapping.client.CatNet;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.UUID;

/** server -> client: player uuid + animal id (empty = forget that player) + active. */
public class AnnounceMessage implements IMessage {
    public UUID who = new UUID(0L, 0L);
    public String id = "";
    public boolean active;

    public AnnounceMessage() {
    }

    public AnnounceMessage(UUID who, String id, boolean active) {
        this.who = who;
        this.id = id;
        this.active = active;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.who = new UUID(buf.readLong(), buf.readLong());
        this.id = ByteBufUtils.readUTF8String(buf);
        this.active = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.who.getMostSignificantBits());
        buf.writeLong(this.who.getLeastSignificantBits());
        ByteBufUtils.writeUTF8String(buf, this.id);
        buf.writeBoolean(this.active);
    }

    /**
     * Only ever runs on a client. It must not touch any client class directly (the class is also
     * instantiated on dedicated servers), so the work goes through the sided proxy.
     */
    public static class Handler implements IMessageHandler<AnnounceMessage, IMessage> {
        @Override
        public IMessage onMessage(final AnnounceMessage msg, MessageContext ctx) {
            CatSlapping.proxy.runOnClientThread(new Runnable() {
                @Override
                public void run() {
                    CatNet.receive(msg.who, msg.id, msg.active);
                }
            });
            return null;
        }
    }
}
