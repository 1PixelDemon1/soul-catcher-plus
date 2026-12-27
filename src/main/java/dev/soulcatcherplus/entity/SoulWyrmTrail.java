// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.entity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.minecraft.world.phys.Vec3;

/** Independently posed sections share a distance-sampled trail of the head. */
final class SoulWyrmTrail {
    // Distances between root pivots in the authored model, in Blockbench units.
    private static final double[] LINKS = SoulWyrmLayout.LINKS;
    // Turn out just behind the saddle, wrap around the mask and finish beside the neck.
    private static final double[] COIL_DEGREES = {0, 0, 94, 151, 194, 235, 276, 317, 356, 394};
    private static final double REST_HEAD_PITCH = Math.toRadians(23);
    private static final int REST_DELAY = 14, STEPS_PER_ARC = 5;
    private static final int LOOP_END = REST_DELAY + LINKS.length * STEPS_PER_ARC;
    private static final double RETURN_SPEED = .18;
    // Pivot to underside of skull_core and undershell_01. The tail tapers above this line.
    private static final double HEAD_HEIGHT = 4.64 / 16, SPINE_HEIGHT = 4.25 / 16;
    private static final double SAMPLE_STEP_SQR = .045 * .045, DISCONTINUITY_SQR = 1.6 * 1.6;
    private static final int MAX_SAMPLES = 256;
    private final Deque<Vec3> points = new ArrayDeque<>();
    private Vec3 lastForward;
    private Vec3 travelHeading;
    private Vec3 anchor;
    private Vec3 offset = Vec3.ZERO, nextOffset = Vec3.ZERO;
    private Vec3[] route;
    private int stillTicks;

    void clear() {
        points.clear();
        lastForward = null;
        travelHeading = null;
        anchor = null;
        offset = nextOffset = Vec3.ZERO;
        route = null;
        stillTicks = 0;
    }

    void record(Vec3 point, Vec3 facing, boolean canRest) {
        if (anchor == null || point.distanceToSqr(anchor) > DISCONTINUITY_SQR) {
            clear();
            anchor = point;
            travelHeading = facing;
            if (!canRest) {
                // With no previous path, extend the body straight behind the head.
                points.addFirst(point);
                lastForward = facing;
                return;
            }
            route = coilRoute(facing);
            stillTicks = LOOP_END;
            for (Vec3 step : route) points.addFirst(point.add(step));
            route = null;
            lastForward = raised(facing);
            return;
        }

        // Only the rendered head circles the stationary mount. Feed its actual path to
        // the same distance sampler used while riding, including an interrupted loop.
        offset = nextOffset;
        Vec3 head = point.add(offset);
        Vec3 motion = head.subtract(points.getFirst());
        if (motion.lengthSqr() >= SAMPLE_STEP_SQR) {
            lastForward = motion.normalize();
            points.addFirst(head);
            if (points.size() > MAX_SAMPLES) points.removeLast();
        }
        boolean moving = point.distanceToSqr(anchor) >= SAMPLE_STEP_SQR;
        if (canRest && !moving && stillTicks == LOOP_END && route == null) return;
        if (!canRest || moving) {
            if (moving) {
                // Ignore the visual offset when riding away during a partial loop.
                Vec3 flat = new Vec3(point.x - anchor.x, 0, point.z - anchor.z);
                travelHeading = flat.lengthSqr() > 1e-8 ? flat.normalize() : facing;
            }
            anchor = point;
            stillTicks = 0;
            route = null;
            double distance = offset.length();
            nextOffset = distance <= RETURN_SPEED ? Vec3.ZERO : offset.scale(1 - RETURN_SPEED / distance);
            return;
        }
        if (stillTicks < REST_DELAY) {
            stillTicks++;
            nextOffset = offset.lengthSqr() < SAMPLE_STEP_SQR ? Vec3.ZERO : offset.scale(.65);
            return;
        }
        if (route == null) route = coilRoute(travelHeading);
        int index = stillTicks - REST_DELAY;
        if (index < route.length - 1) {
            nextOffset = route[index + 1];
            stillTicks++;
        } else {
            lastForward = raised(travelHeading);
            route = null;
        }
    }

    private static Vec3 raised(Vec3 facing) {
        return facing.scale(Math.cos(REST_HEAD_PITCH)).add(0, Math.sin(REST_HEAD_PITCH), 0);
    }

    // Trace the resting shape in reverse, from the tail around the outside to the
    // center. Merge the tiny head-to-saddle link into the final straight approach.
    private static Vec3[] coilRoute(Vec3 facing) {
        Vec3[] knots = new Vec3[LINKS.length + 1];
        knots[0] = knots[LINKS.length] = Vec3.ZERO;
        Vec3 joint = Vec3.ZERO;
        for (int i = 0; i < LINKS.length; i++) {
            Vec3 direction = facing.yRot((float)Math.toRadians(COIL_DEGREES[i]));
            joint = joint.subtract(direction.scale(LINKS[i] / 16));
            if (i > 0) knots[LINKS.length - i] = joint;
        }
        Vec3[] path = new Vec3[LINKS.length * STEPS_PER_ARC + 1];
        for (int i = 0; i < LINKS.length; i++) {
            Vec3 from = knots[i], to = knots[i + 1];
            Vec3 after = i + 2 < knots.length ? knots[i + 2] : facing;
            Vec3 start = i == 0 ? facing : to.subtract(knots[i - 1]).scale(.5);
            Vec3 end = after.subtract(from).scale(.5);
            for (int j = 0; j < STEPS_PER_ARC; j++) {
                double t = (double)j / STEPS_PER_ARC;
                path[i * STEPS_PER_ARC + j] = from.add(to.subtract(from).scale(t * t * (3 - 2 * t)))
                    .add(start.scale(t * (1 - t) * (1 - t))).subtract(end.scale(t * t * (1 - t)));
            }
        }
        path[path.length - 1] = Vec3.ZERO;
        return path;
    }

    SoulWyrmEntity.Section[] sample(Vec3 origin, Vec3 fallback, float partialTick, boolean canRest) {
        // A newly tracked entity can render before its first client tick.
        if (anchor == null || origin.distanceToSqr(anchor) > DISCONTINUITY_SQR) {
            SoulWyrmTrail initial = new SoulWyrmTrail();
            initial.record(origin, fallback, canRest);
            return initial.samplePath(origin, initial.lastForward);
        }
        Vec3 head = origin.add(offset).add(nextOffset.subtract(offset).scale(partialTick));
        Vec3 motion = head.subtract(points.getFirst());
        Vec3 forward = motion.lengthSqr() >= SAMPLE_STEP_SQR ? motion.normalize() : lastForward;
        if (route != null) {
            Vec3 tangent = nextOffset.subtract(offset).normalize();
            if (stillTicks == LOOP_END) tangent = raised(travelHeading);
            forward = lastForward.scale(1 - partialTick).add(tangent.scale(partialTick)).normalize();
        }
        return samplePath(head, forward);
    }

    private SoulWyrmEntity.Section[] samplePath(Vec3 origin, Vec3 forward) {
        Iterator<Vec3> samples = points.iterator();
        Vec3 cursor = origin;
        Vec3 next = samples.hasNext() ? samples.next() : null;
        Vec3 backward = forward.scale(-1);
        Vec3[] joints = new Vec3[LINKS.length + 1];
        joints[0] = origin;
        for (int i = 0; i < LINKS.length; i++) {
            double length = LINKS[i] / 16;
            Vec3 joint = joints[i];
            while (next != null && next.distanceToSqr(joint) < length * length) {
                if (next.distanceToSqr(cursor) > 1e-8) backward = next.subtract(cursor).normalize();
                cursor = next;
                next = samples.hasNext() ? samples.next() : null;
            }
            if (next != null) backward = next.subtract(cursor).normalize();
            // Intersect the earlier path with a sphere around the previous joint.
            // A corner can bend a link but cannot squeeze its length.
            Vec3 gap = cursor.subtract(joint);
            double along = gap.dot(backward);
            double toJoint = -along + Math.sqrt(Math.max(0, along * along + length * length - gap.lengthSqr()));
            cursor = cursor.add(backward.scale(toJoint));
            joints[i + 1] = cursor;
        }

        SoulWyrmEntity.Section[] sections = new SoulWyrmEntity.Section[joints.length];
        sections[0] = new SoulWyrmEntity.Section(joints[0].add(0, HEAD_HEIGHT, 0), forward);
        for (int i = 1; i < joints.length; i++) {
            Vec3 direction = i + 1 < joints.length ? joints[i].subtract(joints[i + 1])
                : joints[i - 1].subtract(joints[i]);
            sections[i] = new SoulWyrmEntity.Section(joints[i].add(0, SPINE_HEIGHT, 0), direction.normalize());
        }
        return sections;
    }

}
