package org.Azkerash.riftfall.client;

import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import org.Azkerash.riftfall.association.*;

import java.util.*;

@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class AssociationNpcRenderer
        extends HumanoidMobRenderer<AssociationNpc, AssociationNpcModel> {
    private final Map<String, AssociationNpcModel> outfits = new HashMap<>();

    public AssociationNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new AssociationNpcModel(AssociationNpc.Role.RECEPTIONIST, false), .45f);
        for (var role : AssociationNpc.Role.values())
            { for (boolean female : new boolean[] {false, true})
                { outfits.put(role + "/" + female, new AssociationNpcModel(role, female)); } }
        addLayer(
                new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(
                        this,
                        new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                        new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                        context.getModelManager()));
    }

    @Override
    public void render(
            AssociationNpc npc,
            float yaw,
            float partial,
            com.mojang.blaze3d.vertex.PoseStack stack,
            net.minecraft.client.renderer.MultiBufferSource buffers,
            int light) {
        model = outfits.get(npc.role() + "/" + npc.appearance().female());
        super.render(npc, yaw, partial, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AssociationNpc npc) {
        return AssociationNpcTextures.texture(npc);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AssociationEntities.STAFF.get(), AssociationNpcRenderer::new);
    }

    @SubscribeEvent
    public static void reload(
            net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                        manager -> {
                            AssociationNpcTextures.clear();
                            AssociationNpcMeshes.clear();
                        });
    }

    @SubscribeEvent
    public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        AssociationNpcMeshes.setup();
    }
}
