package com.example.nuclearmod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MODID);
    public static final RegistryObject<Item> NUKE_SMALL = ITEMS.register("nuke_small",
            () -> new BlockItem(ModBlocks.NUKE_SMALL.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> NUKE_BOMB = ITEMS.register("nuke_bomb",
            () -> new BlockItem(ModBlocks.NUKE_BOMB.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NUKE_TSAR = ITEMS.register("nuke_tsar",
            () -> new BlockItem(ModBlocks.NUKE_TSAR.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> RADIOACTIVE_SOIL = ITEMS.register("radioactive_soil",
            () -> new BlockItem(ModBlocks.RADIOACTIVE_SOIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEIGER_COUNTER = ITEMS.register("geiger_counter",
            () -> new GeigerCounterItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ANTI_RAD_PILLS = ITEMS.register("anti_rad_pills", AntiRadItem::new);
    public static final RegistryObject<Item> YUKI_SPAWN_EGG = ITEMS.register("yuki_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.YUKI, 0xFFA0BE, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> RIN_SPAWN_EGG = ITEMS.register("rin_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIN, 0x2B3A67, 0xFFFFFF, new Item.Properties()));
}
