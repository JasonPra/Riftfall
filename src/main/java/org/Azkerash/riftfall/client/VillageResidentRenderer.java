package org.Azkerash.riftfall.client;

import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;

import org.Azkerash.riftfall.association.*;

/** Human-shaped residents use their actual profession, worn equipment and persisted appearance. */
public final class VillageResidentRenderer<
                E extends net.minecraft.world.entity.Mob & ResidentAppearance>
        extends HumanoidMobRenderer<E, AssociationNpcModel<E>> {
    private final java.util.Map<String, AssociationNpcModel<E>> outfits = new java.util.HashMap<>();

    public VillageResidentRenderer(EntityRendererProvider.Context context) {
        super(context, new AssociationNpcModel<>(AssociationNpc.Role.PEASANT, false), .45f);
        addLayer(
                new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(
                        this,
                        new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                        new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                        context.getModelManager()));
    }

    @Override
    public void render(
            E resident,
            float yaw,
            float partial,
            com.mojang.blaze3d.vertex.PoseStack stack,
            net.minecraft.client.renderer.MultiBufferSource buffers,
            int light) {
        var cut = RegionalWardrobe.cut(resident);
        boolean helmeted = AssociationNpcRenderer.helmeted(resident);
        var key =
                resident.role() + "/" + resident.appearance().female() + "/" + helmeted + "/" + cut;
        model =
                outfits.computeIfAbsent(
                        key,
                        k ->
                                new AssociationNpcModel<>(
                                        resident.role(),
                                        resident.appearance().female(),
                                        helmeted,
                                        cut));
        super.render(resident, yaw, partial, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(E resident) {
        return AssociationNpcTextures.texture(resident.role(), resident.appearance());
    }
}
