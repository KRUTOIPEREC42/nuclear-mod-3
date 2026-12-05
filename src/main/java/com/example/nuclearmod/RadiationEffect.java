package com.example.nuclearmod;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class RadiationEffect extends MobEffect {
    public RadiationEffect() {
        super(MobEffectCategory.HARMFUL, 0x66FF33);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        int period = 40 >> Math.min(amplifier, 4);
        return period <= 1 || duration % period == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(entity.damageSources().magic(), 1.0F + amplifier * 0.5F);
        if (entity instanceof Player p) p.causeFoodExhaustion(0.15F * (amplifier + 1));
    }
}
