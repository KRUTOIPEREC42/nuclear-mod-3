package com.example.nuclearmod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Rin: a quick-witted scientist companion. Cures your radiation, gives anti-rad pills. */
public class RinEntity extends YukiEntity {
    private int cureCd;

    public RinEntity(EntityType<? extends RinEntity> type, Level level) {
        super(type, level);
    }

    @Override protected String id() { return "rin"; }
    @Override public int variants() { return 3; }

    @Override
    protected int dyeVariant(ItemStack s) {
        if (s.is(Items.BLACK_DYE)) return 0;
        if (s.is(Items.CYAN_DYE)) return 1;
        if (s.is(Items.YELLOW_DYE)) return 2;
        return -1;
    }

    @Override
    protected ItemStack giftItem() {
        return random.nextInt(3) == 0 ? new ItemStack(ModItems.ANTI_RAD_PILLS.get(), 1 + random.nextInt(2)) : super.giftItem();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (cureCd > 0) cureCd--;
        if (tickCount % 20 == 0 && cureCd == 0 && getOwner() instanceof Player o && distanceTo(o) < 8
                && o.hasEffect(ModEffects.RADIATION.get())) {
            o.removeEffect(ModEffects.RADIATION.get());
            cureCd = 1200;
            particles(ParticleTypes.HEART, 6);
            say(o, "cure");
        }
    }
}
