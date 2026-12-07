package com.t1000;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class T1000Renderer extends MobEntityRenderer<T1000Entity, BipedEntityModel<T1000Entity>> {
    private static final Identifier TEXTURE = new Identifier(T1000Mod.MOD_ID, "textures/entity/t1000.png");

    public T1000Renderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public Identifier getTexture(T1000Entity entity) {
        return TEXTURE;
    }
}
