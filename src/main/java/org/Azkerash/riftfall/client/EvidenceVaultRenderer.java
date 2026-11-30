package org.Azkerash.riftfall.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import org.Azkerash.riftfall.justice.*;

/** One animated chest mesh; the block model is not drawn over it. */
@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class EvidenceVaultRenderer implements BlockEntityRenderer<EvidenceVault> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/chest/normal.png");
    private final ModelPart bottom, lid, lock;

    public EvidenceVaultRenderer(BlockEntityRendererProvider.Context context) {
        var model = context.bakeLayer(ModelLayers.CHEST);
        bottom = model.getChild("bottom");
        lid = model.getChild("lid");
        lock = model.getChild("lock");
    }

    @Override
    public void render(
            EvidenceVault vault,
            float partial,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.mulPose(
                Axis.YP.rotationDegrees(
                        -vault.getBlockState().getValue(EvidenceVaultBlock.FACING).toYRot()));
        pose.translate(-.5, -.5, -.5);
        float opening = 1 - vault.getOpenNess(partial);
        opening = 1 - opening * opening * opening;
        lid.xRot = -opening * (float) Math.PI / 2;
        lock.xRot = lid.xRot;
        var vertices = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        bottom.render(pose, vertices, light, overlay);
        lid.render(pose, vertices, light, overlay);
        lock.render(pose, vertices, light, overlay);
        pose.popPose();
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                JusticeContent.VAULT_ENTITY.get(), EvidenceVaultRenderer::new);
    }
}
