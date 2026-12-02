package br.com.sumotrainer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.util.Identifier;

public class SumoTrainerClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        EntityRendererRegistry.register(SumoTrainerMod.SUMO_BOT, SumoBotRenderer::new);
    }
    private static class SumoBotRenderer extends LivingEntityRenderer<SumoBotEntity,BipedEntityRenderState,BipedEntityModel<BipedEntityRenderState>> {
        private static final Identifier TEXTURE=Identifier.of(SumoTrainerMod.MOD_ID,"textures/entity/sumo_bot.png");
        SumoBotRenderer(EntityRendererFactory.Context c) {
            super(c,new BipedEntityModel<>(c.getPart(EntityModelLayers.PLAYER)),.35f);
        }
        @Override public BipedEntityRenderState createRenderState(){return new BipedEntityRenderState();}
        @Override public Identifier getTexture(BipedEntityRenderState state){return TEXTURE;}
    }
}
