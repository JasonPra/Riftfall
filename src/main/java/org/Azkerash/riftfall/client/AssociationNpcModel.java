package org.Azkerash.riftfall.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;

import org.Azkerash.riftfall.association.AssociationNpc;
import org.Azkerash.riftfall.association.AssociationNpc.Role;

/** Every garment is articulated geometry, with sleeves/coat panels following their own limbs. */
public final class AssociationNpcModel extends HumanoidModel<AssociationNpc> {
    public AssociationNpcModel(Role role, boolean female) {
        super(layer(role, female).bakeRoot());
    }

    private static PartDefinition cube(
            PartDefinition parent,
            String name,
            int u,
            int v,
            float x,
            float y,
            float z,
            float w,
            float h,
            float d) {
        return parent.addOrReplaceChild(
                name,
                CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d),
                PartPose.ZERO);
    }

    public static LayerDefinition layer(Role role, boolean female) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head =
                root.addOrReplaceChild(
                        "head",
                        CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8),
                        PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        float torso = female ? 7 : 8, arm = female ? 3 : 4, shoulder = female ? 4.5f : 5;
        var body =
                root.addOrReplaceChild(
                        "body",
                        CubeListBuilder.create()
                                .texOffs(16, 16)
                                .addBox(-torso / 2, 0, -2, torso, 12, 4),
                        PartPose.ZERO);
        var right =
                root.addOrReplaceChild(
                        "right_arm",
                        CubeListBuilder.create()
                                .texOffs(40, 16)
                                .addBox(1 - arm, -2, -2, arm, 12, 4),
                        PartPose.offset(-shoulder, 2, 0));
        var left =
                root.addOrReplaceChild(
                        "left_arm",
                        CubeListBuilder.create()
                                .texOffs(40, 16)
                                .mirror()
                                .addBox(-1, -2, -2, arm, 12, 4),
                        PartPose.offset(shoulder, 2, 0));
        var rl =
                root.addOrReplaceChild(
                        "right_leg",
                        CubeListBuilder.create().texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4),
                        PartPose.offset(-1.9f, 12, 0));
        var ll =
                root.addOrReplaceChild(
                        "left_leg",
                        CubeListBuilder.create()
                                .texOffs(0, 16)
                                .mirror()
                                .addBox(-2, 0, -2, 4, 12, 4),
                        PartPose.offset(1.9f, 12, 0));
        cube(head, "hair_crown", 64, 64, -4.2f, -8.35f, -4.15f, 8.4f, 1.8f, 8.3f);
        cube(head, "hair_back", 64, 64, -4.15f, -6.6f, 2.9f, 8.3f, 5.3f, 1.4f);
        if (female) {
            cube(head, "tied_hair", 64, 64, -2, -5.5f, 3.9f, 4, 3.5f, 2);
            cube(head, "side_lock", 64, 64, 3.3f, -5, 2.6f, 1, 5, 1.4f);
        }
        boolean mage = role == Role.MAGE,
                apron = role == Role.BLACKSMITH || role == Role.ALCHEMIST || role == Role.TAILOR;
        float width = torso + .7f;
        cube(body, "outer_tunic", 64, 0, -width / 2, -.2f, -2.3f, width, 11.5f, 4.6f);
        cube(body, "collar", 64, 96, -3, -.4f, -2.7f, 6, 1.4f, 5.4f);
        cube(body, "belt", 64, 32, -width / 2 - .2f, 9, -2.65f, width + .4f, 1.3f, 5.3f);
        cube(body, "buckle", 96, 32, -.8f, 9.05f, -2.95f, 1.6f, 1.1f, .4f);
        for (var limb : new PartDefinition[] {right, left}) {
            boolean r = limb == right;
            float x = r ? 1 - arm : -1;
            cube(
                    limb,
                    "layered_sleeve",
                    64,
                    0,
                    x - .2f,
                    -2.25f,
                    -2.25f,
                    arm + .4f,
                    mage ? 10 : 8,
                    4.5f);
            cube(
                    limb,
                    "turned_cuff",
                    96,
                    0,
                    x - .45f,
                    mage ? 6.5f : 4.5f,
                    -2.5f,
                    arm + .9f,
                    1.8f,
                    5);
        }
        for (var leg : new PartDefinition[] {rl, ll}) {
            cube(leg, "leather_boot", 64, 32, -2.15f, 8.4f, -2.6f, 4.3f, 3.7f, 4.8f);
            cube(leg, "boot_cuff", 64, 32, -2.35f, 8, -2.45f, 4.7f, 1.1f, 4.9f);
            if (role != Role.GUARD) {
                cube(
                        leg,
                        "coat_panel",
                        mage ? 64 : 96,
                        0,
                        -2.12f,
                        -.5f,
                        -2.6f,
                        4.24f,
                        mage ? 9.2f : role == Role.PEASANT ? 2.4f : 5.5f,
                        5.2f);
                if (mage) { cube(leg, "robe_hem", 96, 0, -2.5f, 7.5f, -2.85f, 5, 2.6f, 5.7f); }
            }
            if (apron)
                { cube(
                        leg,
                        "apron_skirt",
                        role == Role.TAILOR ? 64 : 64,
                        role == Role.TAILOR ? 96 : 32,
                        -2.1f,
                        -.3f,
                        -3.15f,
                        4.2f,
                        6.6f,
                        .65f); }
        }
        if (apron) {
            cube(
                    body,
                    "craft_apron",
                    64,
                    role == Role.TAILOR ? 96 : 32,
                    -3,
                    1.7f,
                    -3.1f,
                    6,
                    10.3f,
                    .75f);
            for (int side : new int[] {-1, 1})
                { cube(
                        body,
                        "apron_strap_" + side,
                        64,
                        32,
                        side * 2.25f - .45f,
                        -.4f,
                        -3.2f,
                        .9f,
                        6,
                        .6f); }
            cube(body, "tool_pocket", 64, 32, 1, 6, -4, 2.2f, 2.7f, 1.2f);
            if (role == Role.ALCHEMIST)
                { for (int side : new int[] {-1, 1})
                    { cube(body, "vial_" + side, 96, 96, side * 2 - 0.5f, 8, -4, .9f, 2, 1); } }
            if (role == Role.TAILOR)
                { cube(body, "measuring_tape", 104, 64, -2, .3f, -3.45f, 1, 8, .35f); }
        }
        if (role == Role.QUARTERMASTER || role == Role.GUARD) {
            for (int side : new int[] {-1, 1})
                { cube(
                        body,
                        "belt_pouch_" + side,
                        64,
                        32,
                        side * 3.7f - 1.1f,
                        8,
                        -3.9f,
                        2.2f,
                        3,
                        1.8f); }
            body.addOrReplaceChild(
                    "shoulder_strap",
                    CubeListBuilder.create()
                            .texOffs(64, 32)
                            .addBox(-.55f, 0, -3.15f, 1.1f, 11, .45f),
                    PartPose.rotation(0, 0, .35f));
        }
        if (role == Role.RECEPTIONIST || role == Role.APPRAISER || mage) {
            cube(body, "shoulder_mantle", 96, 0, -4.9f, -.35f, -3, 9.8f, 2.5f, 6);
            cube(body, "back_drape", 96, 0, -4.6f, 1, 2.45f, 9.2f, mage ? 14 : 7, .7f);
        }
        if (role == Role.RECEPTIONIST) {
            cube(head, "soft_cap", 64, 0, -4.5f, -9, -4.4f, 9, 2.2f, 8.8f);
            cube(head, "cap_fold", 64, 0, -4, -10, -3.8f, 7, 1.6f, 7.6f);
        }
        if (role == Role.APPRAISER) {
            for (int side : new int[] {-1, 1}) {
                float x = side < 0 ? -3.2f : 1;
                cube(head, "spectacle_top_" + side, 96, 32, x, -5, -4.6f, 2.2f, .35f, .45f);
                cube(head, "spectacle_bottom_" + side, 96, 32, x, -3.2f, -4.6f, 2.2f, .35f, .45f);
                cube(
                        head,
                        "spectacle_edge_" + side,
                        96,
                        32,
                        side < 0 ? x : x + 1.9f,
                        -4.8f,
                        -4.6f,
                        .35f,
                        1.8f,
                        .45f);
            }
            cube(head, "spectacle_bridge", 96, 32, -1, -4.5f, -4.7f, 2, .35f, .4f);
        }
        if (mage) {
            cube(body, "embroidered_tabard", 96, 0, -1.2f, 9.8f, -3.35f, 2.4f, 12.2f, .5f);
            var hat =
                    head.addOrReplaceChild(
                            "wizard_hat", CubeListBuilder.create(), PartPose.rotation(0, 0, .08f));
            cube(hat, "brim", 64, 0, -5.6f, -9, -5.6f, 11.2f, 1, 11.2f);
            cube(hat, "crown", 64, 0, -4.4f, -12, -4.4f, 8.8f, 3.5f, 8.8f);
            cube(hat, "tip1", 64, 0, -3.2f, -15, -3.2f, 6.4f, 3.5f, 6.4f);
            cube(hat, "tip2", 64, 0, -2, -18, -2, 4, 3.5f, 4);
            cube(hat, "tip3", 64, 0, -1, -20, -1, 2, 2.5f, 2);
        }
        if (role == Role.PEASANT) {
            cube(body, "patched_vest", 96, 0, -width / 2 - .1f, .5f, -2.65f, width + .2f, 7, 5.3f);
            cube(head, "linen_coif", 64, 96, -4.4f, -8.6f, -3.4f, 8.8f, 1.1f, 7.8f);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
