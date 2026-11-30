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
        extends HumanoidMobRenderer<AssociationNpc, AssociationNpcModel<AssociationNpc>> {
    private final Map<String, AssociationNpcModel<AssociationNpc>> outfits = new HashMap<>();

    public AssociationNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new AssociationNpcModel<>(AssociationNpc.Role.RECEPTIONIST, false), .45f);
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
        var cut = RegionalWardrobe.cut(npc);
        var key = npc.role() + "/" + npc.appearance().female() + "/" + helmeted(npc) + "/" + cut;
        model =
                outfits.computeIfAbsent(
                        key,
                        k ->
                                new AssociationNpcModel<>(
                                        npc.role(), npc.appearance().female(), helmeted(npc), cut));
        super.render(npc, yaw, partial, stack, buffers, light);
    }

    public static boolean helmeted(net.minecraft.world.entity.LivingEntity npc) {
        if (npc instanceof ChurchPriest
                && npc.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem()
                        instanceof io.redspace.ironsspellbooks.item.armor.PriestArmorItem) {
            return false; // The human cleric mesh supplies this item's cloth hood.
        }
        return npc.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem()
                instanceof net.minecraft.world.item.ArmorItem;
    }

    @Override
    public ResourceLocation getTextureLocation(AssociationNpc npc) {
        return AssociationNpcTextures.texture(npc);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
                AssociationEntities.PRIEST.get(), VillageResidentRenderer::new);
        event.registerEntityRenderer(AssociationEntities.STAFF.get(), AssociationNpcRenderer::new);
        event.registerEntityRenderer(
                AssociationEntities.RESIDENT.get(), VillageResidentRenderer::new);
        event.registerEntityRenderer(
                AssociationEntities.MERCHANT.get(), VillageResidentRenderer::new);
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
