package com.example.nuclearmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Client side of the blast: white flash and ringing in the ears. */
public class ClientFx {
    static float flash = 0;
    static int ring = 0;

    public static void trigger(float f, boolean r) {
        flash = Math.max(flash, f);
        if (r) ring = Math.max(ring, 160);
    }

    public static void clientTick() {
        if (flash > 0) flash = Math.max(0, flash - 0.012F);
        if (ring > 0) {
            ring--;
            if (ring % 6 == 0)
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.2F * ring / 160F));
        }
    }

    public static void render(GuiGraphics g, int w, int h) {
        if (flash <= 0) return;
        int a = (int) (Math.min(1.0F, flash) * 255);
        g.fill(0, 0, w, h, (a << 24) | 0xFFFFFF);
    }
}
