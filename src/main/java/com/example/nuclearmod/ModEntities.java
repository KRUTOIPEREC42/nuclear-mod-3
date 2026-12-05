package com.example.nuclearmod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NukeMod.MODID);
    public static final RegistryObject<EntityType<YukiEntity>> YUKI = ENTITIES.register("yuki",
            () -> EntityType.Builder.of(YukiEntity::new, MobCategory.CREATURE).sized(0.6F, 1.75F).clientTrackingRange(10).build("yuki"));
    public static final RegistryObject<EntityType<RinEntity>> RIN = ENTITIES.register("rin",
            () -> EntityType.Builder.of(RinEntity::new, MobCategory.CREATURE).sized(0.6F, 1.75F).clientTrackingRange(10).build("rin"));
}
