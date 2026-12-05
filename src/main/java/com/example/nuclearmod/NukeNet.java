package com.example.nuclearmod;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class NukeNet {
    private static final String V = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NukeMod.MODID, "main"), () -> V, V::equals, V::equals);

    public static void init() {
        CH.registerMessage(0, BlastFxPacket.class, BlastFxPacket::encode, BlastFxPacket::decode, BlastFxPacket::handle);
    }
}
