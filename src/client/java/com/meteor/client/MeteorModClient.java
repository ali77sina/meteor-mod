package com.meteor.client;

import com.meteor.MeteorMod;
import com.meteor.client.render.FallingMeteorRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class MeteorModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(MeteorMod.FALLING_METEOR, FallingMeteorRenderer::new);
    }
}
