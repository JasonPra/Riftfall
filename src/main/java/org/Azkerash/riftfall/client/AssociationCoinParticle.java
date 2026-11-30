package org.Azkerash.riftfall.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import org.Azkerash.riftfall.association.CivicParticles;

/** Small rising coins use the same pixel artwork as Player System's wallet. */
@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class AssociationCoinParticle extends TextureSheetParticle {
    private AssociationCoinParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            double dx,
            double dy,
            double dz,
            SpriteSet sprites) {
        super(level, x, y, z, 0, 0, 0);
        xd = dx;
        yd = .02 + Math.abs(dy);
        zd = dz;
        setColor(1f, .82f, .25f);
        quadSize = .035f;
        lifetime = 22 + random.nextInt(9);
        friction = .94f;
        hasPhysics = false;
        pickSprite(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();
        alpha = Math.max(0, 1f - (float) age / lifetime);
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(
                CivicParticles.COIN.get(),
                sprites ->
                        (type, level, x, y, z, dx, dy, dz) ->
                                new AssociationCoinParticle(level, x, y, z, dx, dy, dz, sprites));
    }
}
