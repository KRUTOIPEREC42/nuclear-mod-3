package com.example.nuclearmod;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class YukiRenderer extends HumanoidMobRenderer<YukiEntity, YukiModel> {
    private static final java.util.Map<String, ResourceLocation> TEX = new java.util.HashMap<>();

    public YukiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new YukiModel(ctx.bakeLayer(YukiModel.LAYER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(YukiEntity e) {
        String k = e.texName() + "_" + Math.floorMod(e.getVariant(), e.variants());
        return TEX.computeIfAbsent(k, n -> new ResourceLocation(NukeMod.MODID, "textures/entity/" + n + ".png"));
    }
}
