// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.soulcatcherplus.client.model.SoulShamanModel.Material;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayList;
import java.util.List;


import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class SoulWyrmModel {
    public static final float COIL_DIAMETER = 3.5f;
    private final SoulWyrmEntity.Section[] resting = SoulWyrmEntity.restingSections();
    private final List<CuboidModelPart<Material>> roots = new ArrayList<>();


    public SoulWyrmModel() {

        // The exporter emits roots in spine order. The tip is already a child of the tail.
        var parts = SoulWyrmGeometry.create();
        parts.remove("tail_tip");
        roots.addAll(parts.values());
    }

    public void setupAnim(SoulWyrmEntity.Section[] sections, Vec3 origin, float bodyYaw, float yaw) {
        if (sections == null) sections = resting;
        float inverseYaw = (bodyYaw - 180) * ((float) Math.PI / 180);
        for (int i = 0; i < sections.length; i++) {
            Vec3 local = sections[i].position().subtract(origin).yRot(inverseYaw).scale(16);
            Vec3 direction = sections[i].forward().yRot(inverseYaw);
            CuboidModelPart<Material> part = roots.get(i);
            part.place((float)-local.x, (float)local.y, (float)local.z);
            double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
            part.rx = (float)Math.toDegrees(Math.atan2(direction.y, horizontal));
            part.ry = horizontal > 1e-5 ? (float)Math.toDegrees(Math.atan2(direction.x, -direction.z))
                : yaw - bodyYaw;
        }
    }

    public void render(Material material, PoseStack pose, VertexConsumer buffer, int light,
            int overlay, float red, float green, float blue, float alpha) {
        pose.pushPose();
        pose.translate(0, 1.501, 0);
        CuboidModelPart.reflectY(pose);
        for (CuboidModelPart<Material> root : roots) root.render(material, pose, buffer, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }
}
