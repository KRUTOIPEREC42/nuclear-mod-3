package com.example.nuclearmod;

import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MODID);
    public static final RegistryObject<Block> NUKE_SMALL = BLOCKS.register("nuke_small", () -> new NukeBlock(0));
    public static final RegistryObject<Block> NUKE_BOMB = BLOCKS.register("nuke_bomb", () -> new NukeBlock(1));
    public static final RegistryObject<Block> NUKE_TSAR = BLOCKS.register("nuke_tsar", () -> new NukeBlock(2));
    public static final RegistryObject<Block> RADIOACTIVE_SOIL = BLOCKS.register("radioactive_soil", RadioactiveSoilBlock::new);
}
