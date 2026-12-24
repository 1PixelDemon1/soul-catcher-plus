// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.entity;

import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.pylon.PylonSouls;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;


/** Ridden movement uses vanilla steering input and is simulated by the server. */
public final class SoulWyrmEntity extends PathfinderMob {
    public static final float MODEL_LENGTH = 8;
    private static final double SPEED = .27, FLIGHT_SPEED = SPEED * 1.30, PHASE_RANGE = 12;
    private static final double SURFACE_DEPTH = .4;
    private static final double SADDLE_BACK = .33, SADDLE_UP = .30;
    // Standing player box is 1.8 blocks high. The model is posed separately on the saddle.
    private static final double RIDER_BOX_HEIGHT_OFFSET = .10;
    private static final EntityDataAccessor<Boolean> PHASING =
        SynchedEntityData.defineId(SoulWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private Vec3 phaseEntry;
    private final SoulWyrmTrail trail = new SoulWyrmTrail();
    private double phaseRemaining;
    private boolean blockReentry;
    private float entryYaw;

    private enum RideSpace { OPEN, BLOCKED, UNAVAILABLE }

    public SoulWyrmEntity(EntityType<? extends SoulWyrmEntity> type, Level world) {
        super(type, world);

        setPersistenceRequired();
    }

    public static AttributeSupplier createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20)
            .add(Attributes.STEP_HEIGHT, 1).add(Attributes.MOVEMENT_SPEED, .26).add(Attributes.FOLLOW_RANGE, 32).build();
    }

    @Override protected void registerGoals() {
        // FloatGoal's random jumps would repeatedly reverse the pitch of the head.
        goalSelector.addGoal(0, new FloatGoal(this) {
            @Override public boolean canUse() { return isInLava() && !isVehicle(); }
        });
    }

    @Override public boolean canBeRiddenUnderFluidType(net.minecraftforge.fluids.FluidType fluid, Entity passenger) { return fluid == net.minecraftforge.common.ForgeMod.WATER_TYPE.get(); }
    @Override public boolean canBreatheUnderwater() { return true; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASING, false);
    }

    public boolean isPhasing() { return entityData.get(PHASING); }

    private boolean mayRide(Entity rider) {
        return rider instanceof Player player && !player.isSpectator() && isAlive()
            && CompanionBrain.isSoul(this) && CompanionBrain.owner(this).equals(player.getUUID())
            && !PylonSouls.isPylon(this);
    }

    @Override protected boolean canAddPassenger(Entity rider) { return super.canAddPassenger(rider) && mayRide(rider); }

    public boolean acceptsMountInteraction(Player player) {
        return !player.isSecondaryUseActive() && !isVehicle() && mayRide(player);
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!acceptsMountInteraction(player)) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!canRideAt(player, position())) {
            player.sendOverlayMessage(Component.translatable("message.soulcatcherplus.soul_wyrm.seat_blocked"));
            return InteractionResult.CONSUME;
        }
        if (!player.startRiding(this)) return InteractionResult.PASS;
        getNavigation().stop();
        return InteractionResult.CONSUME;
    }

    public record Section(Vec3 position, Vec3 forward) {}

    private boolean canCoil() {
        if (isVehicle() || isInWater() || isPhasing()) return false;
        // The first client frame can precede the initial water-contact update.
        return tickCount > 1 || !level().getFluidState(blockPosition()).is(FluidTags.WATER);
    }

    @Override public void tick() {
        // commonTick already advanced interpolation. Start the trail at the same
        // tick boundary as getPosition(partialTick), or the head points backwards.
        if (level().isClientSide()) trail.record(getPosition(0), forward(getYRot()), canCoil());
        super.tick();
    }

    @Override public void teleportTo(double x, double y, double z) {
        trail.clear();
        super.teleportTo(x, y, z);
    }

    public static Section[] restingSections() {
        return new SoulWyrmTrail().sample(Vec3.ZERO, forward(0), 0, true);
    }

    public Section[] sections(float partialTick) {
        return trail.sample(getPosition(partialTick), forward(getYRot()), partialTick, canCoil());
    }

    private static Vec3 forward(float yaw) {
        float angle = yaw * ((float) Math.PI / 180);
        return new Vec3(-Mth.sin(angle), 0, Mth.cos(angle));
    }

    @Override public void travel(Vec3 input) {
        Entity passenger = isVehicle() ? getPassengers().get(0) : null;
        if (!(passenger instanceof Player rider)) {
            if (phaseEntry != null) cancelPhase();
            if (isInWater() && !level().isClientSide()) {
                Vec3 velocity = getDeltaMovement();
                double rise = Mth.clamp(getFluidHeight(FluidTags.WATER) - SURFACE_DEPTH, -.08, .1);
                setDeltaMovement(velocity.x, rise, velocity.z);
            }
            super.travel(input);
            return;
        }
        // Keep getControllingPassenger unset so clients send inputs, not authoritative vehicle positions.
        if (level().isClientSide()) return;
        if (!mayRide(rider) || !rider.isAlive()) {
            ejectPassengers();
            cancelPhase();
            return;
        }
        getNavigation().stop();
        rider.setSprinting(false);
        if (isPhasing()) phaseTravel(rider);
        else if (isInWater()) swim(rider);
        else drive(rider);
    }

    private static Vec3 movementInput(Player rider) {
        if (!(rider instanceof net.minecraft.server.level.ServerPlayer server)) return Vec3.ZERO;
        var keys = server.getLastClientInput();
        return new Vec3((keys.left() ? 1 : 0) - (keys.right() ? 1 : 0), 0,
            (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0));
    }

    private static Vec3 steering3d(Player rider) {
        Vec3 input = movementInput(rider);
        Vec3 right = new Vec3(input.x, 0, 0).yRot(-rider.getYRot() * ((float) Math.PI / 180));
        Vec3 direction = rider.getLookAngle().scale(input.z).add(right);
        return direction.lengthSqr() > 1 ? direction.normalize() : direction;
    }

    private void swim(Player rider) {
        Vec3 step = steering3d(rider).scale(SPEED);
        double depth = getFluidHeight(FluidTags.WATER);
        double vertical = Math.min(step.y, Math.max(0, depth - SURFACE_DEPTH));
        boolean nearShore = depth <= SURFACE_DEPTH + .02 && vertical >= 0;
        moveMounted(rider, new Vec3(step.x, vertical, step.z), nearShore);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
    }

    private void drive(Player rider) {
        Vec3 steering = movementInput(rider);
        if (steering.lengthSqr() > 1) steering = steering.normalize();
        Vec3 step = steering.yRot(-rider.getYRot() * ((float) Math.PI / 180)).scale(SPEED);
        double fall = (getDeltaMovement().y - .08) * .98;
        moveMounted(rider, new Vec3(step.x, fall, step.z), false);
        setDeltaMovement(0, onGround() || verticalCollision ? 0 : fall, 0);
    }

    private void moveMounted(Player rider, Vec3 step, boolean nearShore) {
        Vec3 start = position();
        boolean grounded = onGround();
        // Allow vanilla step-up onto the shore, without climbing underwater walls.
        if (nearShore) setOnGround(true);
        move(MoverType.SELF, step);
        if (!canRideAt(rider, position())) {
            setPos(start.x, start.y, start.z);
            setOnGround(grounded);
        } else {
            face(heading(step));
        }
    }

    private void face(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private float heading(Vec3 step) {
        return step.x * step.x + step.z * step.z > 1e-5
            ? (float) Math.toDegrees(Math.atan2(-step.x, step.z)) : getYRot();
    }

    public void togglePhase(Player rider) {
        if (level().isClientSide() || rider.getVehicle() != this || !mayRide(rider) || !rider.isAlive()) return;
        if (isPhasing()) {
            cancelPhase();
        } else if (canRideAt(rider, position())) {
            phaseEntry = position();
            entryYaw = getYRot();
            phaseRemaining = PHASE_RANGE;
            setDeltaMovement(Vec3.ZERO);
            entityData.set(PHASING, true);
        }
    }

    private void phaseTravel(Player rider) {
        Vec3 direction = steering3d(rider);
        double length = direction.length();
        if (length < 1e-4) {
            blockReentry = false;
            return;
        }
        double distance = Math.min(phaseRemaining, FLIGHT_SPEED * length);
        Vec3 step = direction.scale(distance / length);
        float yaw = heading(step);
        Vec3 target = position().add(step);
        RideSpace space = rideSpace(rider, target);
        if (space == RideSpace.UNAVAILABLE) return;
        // After a failed crossing, allow steering away but don't loop back into the wall on held input.
        if (blockReentry && space == RideSpace.BLOCKED) return;
        blockReentry = false;

        face(yaw);
        noPhysics = true;
        try { move(MoverType.SELF, step); }
        finally { noPhysics = false; }
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        positionRider(rider);
        if (space == RideSpace.OPEN) {
            phaseEntry = position();
            entryYaw = getYRot();
            phaseRemaining = PHASE_RANGE;
            return;
        }
        phaseRemaining -= distance;
        if (phaseRemaining <= 1e-5) {
            returnToPhaseEntry();
            phaseRemaining = PHASE_RANGE;
            blockReentry = true;
            rider.sendOverlayMessage(Component.translatable("message.soulcatcherplus.soul_wyrm.phase_limit"));
        }
    }

    private void returnToPhaseEntry() {
        if (phaseEntry != null) {
            if (position().distanceToSqr(phaseEntry) > 1e-6) trail.clear();
            setPos(phaseEntry.x, phaseEntry.y, phaseEntry.z);
            face(entryYaw);
            Entity rider = isVehicle() ? getPassengers().get(0) : null;
            if (rider != null) positionRider(rider);
        }
    }

    private void cancelPhase() {
        returnToPhaseEntry();
        blockReentry = false;
        phaseEntry = null;
        phaseRemaining = 0;
        entityData.set(PHASING, false);
    }

    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        Vec3 feet = riderFeet(position());
        move.accept(passenger, feet.x, feet.y, feet.z);
        passenger.fallDistance = 0;
    }

    public record RiderPose(Vec3 hips, Vec3 heading, float pitch) {}

    public RiderPose riderPose(Entity passenger, float partialTick) {
        Section saddle = sections(partialTick)[1];
        Vec3 direction = saddle.forward();
        Vec3 flat = new Vec3(direction.x, 0, direction.z);
        double horizontal = flat.length();
        Vec3 heading = horizontal > 1e-5 ? flat.scale(1 / horizontal) : forward(getYRot());
        Vec3 up = new Vec3(-heading.x * direction.y, horizontal, -heading.z * direction.y);
        Vec3 hips = saddle.position().subtract(direction.scale(SADDLE_BACK))
            .add(up.scale(SADDLE_UP));
        return new RiderPose(hips, heading, (float)Math.toDegrees(Math.atan2(-direction.y, horizontal)));
    }

    private static Vec3 riderFeet(Vec3 mount) {
        // Share the mount's center so a bent saddle cannot push the rider into the side wall.
        return mount.add(0, RIDER_BOX_HEIGHT_OFFSET, 0);
    }

    private static AABB playerBounds(LivingEntity passenger, Vec3 feet) {
        var size = passenger.getDimensions(Pose.STANDING);
        double radius = size.width() * .5;
        return new AABB(feet.x - radius, feet.y, feet.z - radius,
            feet.x + radius, feet.y + size.height(), feet.z + radius);
    }

    private boolean canRideAt(Player rider, Vec3 point) {
        return rideSpace(rider, point) == RideSpace.OPEN;
    }

    private RideSpace rideSpace(Player rider, Vec3 mount) {
        AABB mountBox = getBoundingBox().move(mount.subtract(position()));
        AABB riderBox = playerBounds(rider, riderFeet(mount));
        if (!accessible(mountBox.minmax(riderBox))) return RideSpace.UNAVAILABLE;
        return blocksClear(this, mountBox) && blocksClear(rider, riderBox) ? RideSpace.OPEN : RideSpace.BLOCKED;
    }

    private boolean blocksClear(Entity entity, AABB bounds) {
        return !level().getBlockCollisions(entity, bounds.deflate(1e-5)).iterator().hasNext();
    }

    private boolean accessible(AABB bounds) {
        var border = level().getWorldBorder();
        return bounds.minY >= level().getMinY() && bounds.maxY <= level().getMaxY() + 1
            && bounds.minX >= border.getMinX() && bounds.maxX <= border.getMaxX()
            && bounds.minZ >= border.getMinZ() && bounds.maxZ <= border.getMaxZ()
            && level().hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ));
    }

    @Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        if (phaseEntry != null) {
            // Recover at the last open position if a save occurs inside a wall.
            tag.store("Pos", Vec3.CODEC, phaseEntry);
            tag.store("Rotation", net.minecraft.world.phys.Vec2.CODEC,
                new net.minecraft.world.phys.Vec2(entryYaw, getXRot()));
        }
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 base = phaseEntry == null ? position() : phaseEntry;
        float yaw = phaseEntry == null ? getYRot() : entryYaw;
        for (int height = 0; height <= 2; height++) {
            for (int side = 0; side < 4; side++) {
                double angle = (yaw + 90 * side) * Math.PI / 180;
                Vec3 point = base.add(Math.cos(angle), height, Math.sin(angle));
                AABB bounds = playerBounds(passenger, point);
                if (accessible(bounds) && blocksClear(passenger, bounds)) return point;
            }
        }
        Vec3 feet = riderFeet(base);
        AABB bounds = playerBounds(passenger, feet);
        return accessible(bounds) && blocksClear(passenger, bounds) ? feet : super.getDismountLocationForPassenger(passenger);
    }

    @Override protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide() && phaseEntry != null) cancelPhase();
    }

    @Override public void remove(RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy() && isVehicle()) {
            cancelPhase();
            ejectPassengers();
            if (isVehicle()) return;
        }
        super.remove(reason);
    }

    /** Include the forward saddle in picking while keeping a compact collision box. */
    @Override public float getPickRadius() { return .5f; }


    @Override public boolean canAttack(LivingEntity target) { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

}
