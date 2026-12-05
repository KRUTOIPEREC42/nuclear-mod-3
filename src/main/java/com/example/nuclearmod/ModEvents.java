package com.example.nuclearmod;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NukeMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.YUKI.get(), YukiEntity.createAttributes().build());
        e.put(ModEntities.RIN.get(), YukiEntity.createAttributes().add(Attributes.MAX_HEALTH, 24.0).build());
    }
}
