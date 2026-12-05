package com.example.nuclearmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NukeMod.MODID);
    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.nuclearmod"))
            .icon(() -> new ItemStack(ModItems.NUKE_BOMB.get()))
            .displayItems((params, out) -> {
                out.accept(ModItems.NUKE_SMALL.get());
                out.accept(ModItems.NUKE_BOMB.get());
                out.accept(ModItems.NUKE_TSAR.get());
                out.accept(ModItems.GEIGER_COUNTER.get());
                out.accept(ModItems.ANTI_RAD_PILLS.get());
                out.accept(ModItems.RADIOACTIVE_SOIL.get());
                out.accept(ModItems.YUKI_SPAWN_EGG.get());
                out.accept(ModItems.RIN_SPAWN_EGG.get());
            }).build());
}
