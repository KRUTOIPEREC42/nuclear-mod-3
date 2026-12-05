package com.example.nuclearmod;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Tells a client to flash the screen white and ring in the ears. */
public class BlastFxPacket {
    final float flash;
    final boolean ring;

    public BlastFxPacket(float flash, boolean ring) {
        this.flash = flash;
        this.ring = ring;
    }

    static void encode(BlastFxPacket m, FriendlyByteBuf b) {
        b.writeFloat(m.flash);
        b.writeBoolean(m.ring);
    }

    static BlastFxPacket decode(FriendlyByteBuf b) {
        return new BlastFxPacket(b.readFloat(), b.readBoolean());
    }

    static void handle(BlastFxPacket m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFx.trigger(m.flash, m.ring)));
        c.get().setPacketHandled(true);
    }
}
