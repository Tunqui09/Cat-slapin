package com.catslapping.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** client -> server: animal id + "animal is active right now". */
public class StateMessage implements IMessage {
    public String id = "";
    public boolean active;

    public StateMessage() {
    }

    public StateMessage(String id, boolean active) {
        this.id = id;
        this.active = active;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        try {
            this.id = ByteBufUtils.readUTF8String(buf);
            this.active = buf.readBoolean();
        } catch (RuntimeException malformed) {
            this.id = ""; // an empty id is rejected by the relay
            this.active = false;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.id);
        buf.writeBoolean(this.active);
    }

    public static class Handler implements IMessageHandler<StateMessage, IMessage> {
        @Override
        public IMessage onMessage(final StateMessage msg, MessageContext ctx) {
            final EntityPlayerMP sender = ctx.getServerHandler().playerEntity;
            // network thread -> server thread
            sender.getServerForPlayer().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    CatRelay.accept(sender, msg.id, msg.active);
                }
            });
            return null;
        }
    }
}
