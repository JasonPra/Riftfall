package org.Azkerash.riftfall.client;

import com.google.gson.*;

import org.Azkerash.riftfall.association.*;

import yesman.epicfight.api.asset.*;
import yesman.epicfight.api.client.model.transformer.VanillaModelTransformer;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PHumanoidRenderer;

import java.util.*;

/**
 * Bake the same layered outfit into the standard Epic Fight skeleton, including elbow/knee weights.
 */
public final class AssociationNpcMeshes {
    private static final Map<String, GeneratedOutfit> MESHES = new HashMap<>();

    private static final class GeneratedOutfit implements AssetAccessor<HumanoidMesh> {
        private final String name;
        private final java.util.function.Supplier<HumanoidMesh> bake;
        private HumanoidMesh value;

        GeneratedOutfit(String name, java.util.function.Supplier<HumanoidMesh> bake) {
            this.name = name;
            this.bake = bake;
        }

        public HumanoidMesh get() {
            if (value == null) {
                value = bake.get();
            }
            return value;
        }

        public net.minecraft.resources.ResourceLocation registryName() {
            return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "riftfall", "entity/association/" + name);
        }

        public boolean inRegistry() {
            return false;
        }

        void clear() {
            if (value != null) {
                value.destroy();
                value = null;
            }
        }
    }

    private static final class LayeredHumanoidMesh extends HumanoidMesh {
        LayeredHumanoidMesh(yesman.epicfight.api.client.model.SkinnedMesh source) {
            super(null, null, source, source.getRenderProperties());
        }

        @Override
        protected yesman.epicfight.api.client.model.SkinnedMesh.SkinnedMeshPart getOrLogException(
                java.util.Map<String, yesman.epicfight.api.client.model.SkinnedMesh.SkinnedMeshPart>
                        parts,
                String name) {
            var part = parts.get(name.equals("torso") ? "body" : name);
            return part != null
                    ? part
                    : new SkinnedMeshPart(java.util.List.of(), getRenderProperties(), null);
        }
    }

    public static void clear() {
        MESHES.values().forEach(GeneratedOutfit::clear);
    }

    private static String key(AssociationNpc.Role role, boolean female, boolean helmeted) {
        return role.name().toLowerCase(Locale.ROOT)
                + (female ? "_female" : "_male")
                + (helmeted ? "_helmet" : "");
    }

    public static void setup() {
        for (var role : AssociationNpc.Role.values()) {
            for (boolean female : new boolean[] {false, true}) {
                for (boolean helmeted : new boolean[] {false, true}) {
                    String key = key(role, female, helmeted);
                    MESHES.put(
                            key,
                            new GeneratedOutfit(
                                    key,
                                    () -> {
                                        var converted =
                                                new VanillaModelTransformer()
                                                        .transformArmorModel(
                                                                new AssociationNpcModel<>(
                                                                        role, female, helmeted));
                                        return new LayeredHumanoidMesh(converted);
                                    }));
                }
            }
        }
        yesman.epicfight.api.client.event.EpicFightClientEventHooks.Registry.ADD_PATCHED_ENTITY
                .registerEvent(
                        event -> {
                            event.addPatchedEntityRenderer(
                                    AssociationEntities.STAFF.get(),
                                    type ->
                                            new PHumanoidRenderer<
                                                    AssociationNpc,
                                                    AssociationCombatPatch,
                                                    AssociationNpcModel<AssociationNpc>,
                                                    AssociationNpcRenderer,
                                                    HumanoidMesh>(
                                                    MESHES.get(
                                                            key(
                                                                    AssociationNpc.Role
                                                                            .RECEPTIONIST,
                                                                    false,
                                                                    false)),
                                                    event.getContext(),
                                                    type) {
                                                @Override
                                                public AssetAccessor<HumanoidMesh> getMeshProvider(
                                                        AssociationCombatPatch patch) {
                                                    var npc = patch.getOriginal();
                                                    return MESHES.get(
                                                            key(
                                                                    npc.role(),
                                                                    npc.appearance().female(),
                                                                    AssociationNpcRenderer.helmeted(
                                                                            npc)));
                                                }
                                            });
                            event.addPatchedEntityRenderer(
                                    AssociationEntities.RESIDENT.get(),
                                    type ->
                                            new PHumanoidRenderer<
                                                    VillageResident,
                                                    VillageResidentPatch,
                                                    AssociationNpcModel<VillageResident>,
                                                    VillageResidentRenderer<VillageResident>,
                                                    HumanoidMesh>(
                                                    outfit(
                                                            AssociationNpc.Role.PEASANT,
                                                            false,
                                                            false),
                                                    event.getContext(),
                                                    type) {
                                                @Override
                                                public AssetAccessor<HumanoidMesh> getMeshProvider(
                                                        VillageResidentPatch patch) {
                                                    var npc = patch.getOriginal();
                                                    return outfit(
                                                            npc.role(),
                                                            npc.appearance().female(),
                                                            AssociationNpcRenderer.helmeted(npc));
                                                }
                                            });
                            event.addPatchedEntityRenderer(
                                    AssociationEntities.MERCHANT.get(),
                                    type ->
                                            new PHumanoidRenderer<
                                                    WanderingMerchant,
                                                    WanderingMerchantPatch,
                                                    AssociationNpcModel<WanderingMerchant>,
                                                    VillageResidentRenderer<WanderingMerchant>,
                                                    HumanoidMesh>(
                                                    outfit(
                                                            AssociationNpc.Role.QUARTERMASTER,
                                                            false,
                                                            false),
                                                    event.getContext(),
                                                    type) {
                                                @Override
                                                public AssetAccessor<HumanoidMesh> getMeshProvider(
                                                        WanderingMerchantPatch patch) {
                                                    var npc = patch.getOriginal();
                                                    return outfit(
                                                            npc.role(),
                                                            npc.appearance().female(),
                                                            AssociationNpcRenderer.helmeted(npc));
                                                }
                                            });
                        });
    }

    public static AssetAccessor<HumanoidMesh> outfit(
            AssociationNpc.Role role, boolean female, boolean helmeted) {
        return MESHES.get(key(role, female, helmeted));
    }

    private AssociationNpcMeshes() {}
}
