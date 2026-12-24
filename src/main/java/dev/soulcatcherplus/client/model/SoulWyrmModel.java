// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import dev.soulcatcherplus.client.model.SoulShamanModel.Material;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;

public final class SoulWyrmModel extends EntityModel<SoulWyrmEntity> {
    public static final float COIL_DIAMETER = 3.5f;
    private final SoulWyrmEntity.Section[] resting = SoulWyrmEntity.restingSections();
    private final List<CuboidModelPart<Material>> roots = new ArrayList<>();
    private float partialTick;

    public SoulWyrmModel() {
        super(RenderType::entityTranslucentCull);
        // The exporter emits roots in spine order. The tip is already a child of the tail.
        var parts = SoulWyrmGeometry.create();
        parts.remove("tail_tip");
        roots.addAll(parts.values());
    }

    @Override public void prepareMobModel(SoulWyrmEntity wyrm, float swing, float amount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override public void setupAnim(SoulWyrmEntity wyrm, float swing, float amount, float age, float yaw, float pitch) {
        boolean inWorld = wyrm.isAddedToWorld();
        Vector3d origin = inWorld ? wyrm.getPosition(partialTick) : Vector3d.ZERO;
        SoulWyrmEntity.Section[] sections = inWorld ? wyrm.sections(partialTick) : resting;
        // Undo the entity renderer's body yaw, then compensate for its X reflection.
        float bodyYaw = MathHelper.rotLerp(partialTick, wyrm.yBodyRotO, wyrm.yBodyRot);
        float inverseYaw = (bodyYaw - 180) * ((float) Math.PI / 180);
        for (int i = 0; i < sections.length; i++) {
            Vector3d local = sections[i].position().subtract(origin).yRot(inverseYaw).scale(16);
            Vector3d direction = sections[i].forward().yRot(inverseYaw);
            CuboidModelPart<Material> part = roots.get(i);
            part.place((float)-local.x, (float)local.y, (float)local.z);
            double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
            part.rx = (float)Math.toDegrees(Math.atan2(direction.y, horizontal));
            part.ry = horizontal > 1e-5 ? (float)Math.toDegrees(Math.atan2(direction.x, -direction.z))
                : wyrm.yRot - bodyYaw;
        }
    }

    @Override public void renderToBuffer(MatrixStack pose, IVertexBuilder buffer, int light,
            int overlay, float red, float green, float blue, float alpha) {
        render(Material.CLOTH, pose, buffer, light, overlay, red, green, blue, alpha);
    }

    public void render(Material material, MatrixStack pose, IVertexBuilder buffer, int light,
            int overlay, float red, float green, float blue, float alpha) {
        pose.pushPose();
        pose.translate(0, 1.501, 0);
        CuboidModelPart.reflectY(pose);
        for (CuboidModelPart<Material> root : roots) root.render(material, pose, buffer, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }
}
