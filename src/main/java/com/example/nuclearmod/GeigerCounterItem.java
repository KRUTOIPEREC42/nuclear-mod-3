package com.example.nuclearmod;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GeigerCounterItem extends Item {
    public GeigerCounterItem(Item.Properties props) {
        super(props);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p)) return;
        if (!(selected || p.getOffhandItem() == stack)) return;
        long t = level.getGameTime();
        if (t % 5 != 0) return;
        double r = BlastManager.radiationAt(level, p.position());
        if (r > 0.05 && p.getRandom().nextDouble() < Math.min(0.95, r / 5.0 + 0.1))
            p.playNotifySound(SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.6F, 2.0F);
        if (t % 20 == 0) {
            ChatFormatting col = r < 2 ? ChatFormatting.GREEN : r < 5 ? ChatFormatting.YELLOW : ChatFormatting.RED;
            p.displayClientMessage(Component.translatable("message.nuclearmod.geiger", String.format(Locale.ROOT, "%.1f", r)).withStyle(col), true);
        }
    }
}
