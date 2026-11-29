package org.Azkerash.riftfall.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import org.joml.Vector4f;

import yesman.epicfight.api.event.IdentifierProvider;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.EntityDecorations;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.function.BooleanSupplier;

/** Reusable client-side emissive shader overlay for Epic Fight living entities. */
public final class EntityGlow {
    public static final int DEFAULT_COLOR = 0x80FF2020;
    private static final RenderType GLOW =
            RenderType.eyes(EntityDecorations.DecorationOverlay.GENERIC);

    public static boolean apply(
            LivingEntity entity, ResourceLocation effect, BooleanSupplier active) {
        return apply(entity, effect, DEFAULT_COLOR, active);
    }

    /** ARGB color controls hue and glow strength. Reusing the effect ID replaces its overlay. */
    public static boolean apply(
            LivingEntity entity, ResourceLocation effect, int color, BooleanSupplier active) {
        var patch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
        if (patch == null) {
            return false;
        }
        var rgba = rgba(color);
        patch.getEntityDecorations()
                .addDecorationOverlay(
                        IdentifierProvider.constant(effect),
                        new EntityDecorations.DecorationOverlay() {
                            @Override
                            public boolean shouldRender() {
                                return entity.isAlive()
                                        && !entity.isInvisible()
                                        && active.getAsBoolean();
                            }

                            @Override
                            public Vector4f color(float partialTick) {
                                return rgba;
                            }

                            @Override
                            public RenderType getRenderType() {
                                return GLOW;
                            }
                        });
        return true;
    }

    public static void clear(LivingEntity entity, ResourceLocation effect) {
        var patch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
        if (patch != null) {
            patch.getEntityDecorations()
                    .removeDecorationOverlay(IdentifierProvider.constant(effect));
        }
    }

    static Vector4f rgba(int argb) {
        return new Vector4f(
                (argb >>> 16 & 255) / 255F,
                (argb >>> 8 & 255) / 255F,
                (argb & 255) / 255F,
                (argb >>> 24) / 255F);
    }

    private EntityGlow() {}
}
