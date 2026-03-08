package com.meteor.client.render;

import com.meteor.MeteorMod;
import com.meteor.entity.FallingMeteorEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class FallingMeteorRenderer extends EntityRenderer<FallingMeteorEntity> {

    private final BlockRenderManager blockRenderManager;

    public FallingMeteorRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.blockRenderManager = context.getBlockRenderManager();
        this.shadowRadius = 5.0f;
    }

    @Override
    public void render(FallingMeteorEntity entity, float yaw, float tickDelta, MatrixStack matrices, 
                       VertexConsumerProvider vertexConsumers, int light) {
        
        matrices.push();
        
        // HUGE scale - 10 blocks
        float scale = 10.0f;
        
        // Center and scale
        matrices.translate(-0.5 * scale, -0.5 * scale, -0.5 * scale);
        matrices.scale(scale, scale, scale);
        
        // Slow rotation
        float rotation = (entity.age + tickDelta) * 3.0f;
        matrices.translate(0.5, 0.5, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotation));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotation * 0.5f));
        matrices.translate(-0.5, -0.5, -0.5);
        
        // Full brightness
        int fullBright = 15728880;
        blockRenderManager.renderBlockAsEntity(
            MeteorMod.METEOR_BLOCK.getDefaultState(),
            matrices,
            vertexConsumers,
            fullBright,
            net.minecraft.client.render.OverlayTexture.DEFAULT_UV
        );
        
        matrices.pop();
        
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(FallingMeteorEntity entity) {
        return Identifier.of(MeteorMod.MOD_ID, "textures/block/meteor_block.png");
    }
}
