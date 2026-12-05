package com.example.nuclearmod;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class AntiRadItem extends Item {
    public AntiRadItem() {
        super(new Item.Properties().food(new FoodProperties.Builder().alwaysEat().fast().nutrition(1).saturationMod(0.1F).build()));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) entity.removeEffect(ModEffects.RADIATION.get());
        return super.finishUsingItem(stack, level, entity);
    }
}
