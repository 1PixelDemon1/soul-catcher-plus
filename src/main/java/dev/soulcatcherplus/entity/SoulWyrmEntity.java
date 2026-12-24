// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.entity;

import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.pylon.PylonSouls;
import javax.annotation.Nullable;
import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.Pose;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

/** Ridden movement uses vanilla steering input and is simulated by the server. */
public final class SoulWyrmEntity extends CreatureEntity {
    public static final float MODEL_LENGTH = 8;
    private static final double SPEED = .27, FLIGHT_SPEED = SPEED * 1.30, PHASE_RANGE = 12;
    private static final double SURFACE_DEPTH = .4;
    private static final double SADDLE_BACK = .33, SADDLE_UP = .30;
    // Standing player box is 1.8 blocks high. The model is posed separately on the saddle.
    private static final double RIDER_BOX_HEIGHT_OFFSET = .10;
    private static final DataParameter<Boolean> PHASING =
        EntityDataManager.defineId(SoulWyrmEntity.class, DataSerializers.BOOLEAN);
    @Nullable private Vector3d phaseEntry;
    private final SoulWyrmTrail trail = new SoulWyrmTrail();
    private double phaseRemaining;
    private boolean blockReentry;
    private float entryYaw;

    private enum RideSpace { OPEN, BLOCKED, UNAVAILABLE }

    public SoulWyrmEntity(EntityType<? extends SoulWyrmEntity> type, World world) {
        super(type, world);
        maxUpStep = 1;
        setPersistenceRequired();
    }

    public static AttributeModifierMap createAttributes() {
        return MobEntity.createMobAttributes().add(Attributes.MAX_HEALTH, 20)
            .add(Attributes.MOVEMENT_SPEED, .26).add(Attributes.FOLLOW_RANGE, 32).build();
    }

    @Override protected void registerGoals() {
        // SwimGoal's random jumps would repeatedly reverse the pitch of the head.
        goalSelector.addGoal(0, new SwimGoal(this) {
            @Override public boolean canUse() { return isInLava() && !isVehicle(); }
        });
    }

    @Override public boolean rideableUnderWater() { return true; }
    @Override public boolean canBreatheUnderwater() { return true; }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASING, false);
    }

    public boolean isPhasing() { return entityData.get(PHASING); }

    private boolean mayRide(Entity rider) {
        return rider instanceof PlayerEntity player && !player.isSpectator() && isAlive()
            && CompanionBrain.isSoul(this) && CompanionBrain.owner(this).equals(player.getUUID())
            && !PylonSouls.isPylon(this);
    }

    @Override protected boolean canAddPassenger(Entity rider) { return super.canAddPassenger(rider) && mayRide(rider); }

    public boolean acceptsMountInteraction(PlayerEntity player) {
        return !player.isSecondaryUseActive() && !isVehicle() && mayRide(player);
    }

    @Override protected ActionResultType mobInteract(PlayerEntity player, Hand hand) {
        if (!acceptsMountInteraction(player)) return ActionResultType.PASS;
        if (level.isClientSide) return ActionResultType.SUCCESS;
        if (!canRideAt(player, position())) {
            player.displayClientMessage(new TranslationTextComponent("message.soulcatcherplus.soul_wyrm.seat_blocked"), true);
            return ActionResultType.CONSUME;
        }
        if (!player.startRiding(this)) return ActionResultType.PASS;
        getNavigation().stop();
        return ActionResultType.CONSUME;
    }

    @com.github.bsideup.jabel.Desugar
    public record Section(Vector3d position, Vector3d forward) {}

    private boolean canCoil() {
        if (isVehicle() || isInWater() || isPhasing()) return false;
        // The first client frame can precede the initial water-contact update.
        return tickCount > 1 || !level.getFluidState(blockPosition()).is(FluidTags.WATER);
    }

    @Override public void tick() {
        if (level.isClientSide) trail.record(position(), forward(yRot), canCoil());
        super.tick();
    }

    @Override public void teleportTo(double x, double y, double z) {
        trail.clear();
        super.teleportTo(x, y, z);
    }

    public static Section[] restingSections() {
        return new SoulWyrmTrail().sample(Vector3d.ZERO, forward(0), 0, true);
    }

    public Section[] sections(float partialTick) {
        return trail.sample(getPosition(partialTick), forward(yRot), partialTick, canCoil());
    }

    private static Vector3d forward(float yaw) {
        float angle = yaw * ((float) Math.PI / 180);
        return new Vector3d(-MathHelper.sin(angle), 0, MathHelper.cos(angle));
    }

    @Override public void travel(Vector3d input) {
        Entity passenger = isVehicle() ? getPassengers().get(0) : null;
        if (!(passenger instanceof PlayerEntity rider)) {
            if (phaseEntry != null) cancelPhase();
            if (isInWater() && !level.isClientSide) {
                Vector3d velocity = getDeltaMovement();
                double rise = MathHelper.clamp(getFluidHeight(FluidTags.WATER) - SURFACE_DEPTH, -.08, .1);
                setDeltaMovement(velocity.x, rise, velocity.z);
            }
            super.travel(input);
            return;
        }
        // Keep getControllingPassenger unset so clients send inputs, not authoritative vehicle positions.
        if (level.isClientSide) return;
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

    private static Vector3d steering3d(PlayerEntity rider) {
        Vector3d right = new Vector3d(rider.xxa, 0, 0).yRot(-rider.yRot * ((float) Math.PI / 180));
        Vector3d direction = rider.getLookAngle().scale(rider.zza).add(right);
        return direction.lengthSqr() > 1 ? direction.normalize() : direction;
    }

    private void swim(PlayerEntity rider) {
        Vector3d step = steering3d(rider).scale(SPEED);
        double depth = getFluidHeight(FluidTags.WATER);
        double vertical = Math.min(step.y, Math.max(0, depth - SURFACE_DEPTH));
        boolean nearShore = depth <= SURFACE_DEPTH + .02 && vertical >= 0;
        moveMounted(rider, new Vector3d(step.x, vertical, step.z), nearShore);
        setDeltaMovement(Vector3d.ZERO);
        fallDistance = 0;
    }

    private void drive(PlayerEntity rider) {
        Vector3d steering = new Vector3d(rider.xxa, 0, rider.zza);
        if (steering.lengthSqr() > 1) steering = steering.normalize();
        Vector3d step = steering.yRot(-rider.yRot * ((float) Math.PI / 180)).scale(SPEED);
        double fall = (getDeltaMovement().y - .08) * .98;
        moveMounted(rider, new Vector3d(step.x, fall, step.z), false);
        setDeltaMovement(0, isOnGround() || verticalCollision ? 0 : fall, 0);
    }

    private void moveMounted(PlayerEntity rider, Vector3d step, boolean nearShore) {
        Vector3d start = position();
        boolean grounded = isOnGround();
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
        yRot = yaw;
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private float heading(Vector3d step) {
        return step.x * step.x + step.z * step.z > 1e-5
            ? (float) Math.toDegrees(Math.atan2(-step.x, step.z)) : yRot;
    }

    public void togglePhase(PlayerEntity rider) {
        if (level.isClientSide || rider.getVehicle() != this || !mayRide(rider) || !rider.isAlive()) return;
        if (isPhasing()) {
            cancelPhase();
        } else if (canRideAt(rider, position())) {
            phaseEntry = position();
            entryYaw = yRot;
            phaseRemaining = PHASE_RANGE;
            setDeltaMovement(Vector3d.ZERO);
            entityData.set(PHASING, true);
        }
    }

    private void phaseTravel(PlayerEntity rider) {
        Vector3d direction = steering3d(rider);
        double length = direction.length();
        if (length < 1e-4) {
            blockReentry = false;
            return;
        }
        double distance = Math.min(phaseRemaining, FLIGHT_SPEED * length);
        Vector3d step = direction.scale(distance / length);
        float yaw = heading(step);
        Vector3d target = position().add(step);
        RideSpace space = rideSpace(rider, target);
        if (space == RideSpace.UNAVAILABLE) return;
        // After a failed crossing, allow steering away but don't loop back into the wall on held input.
        if (blockReentry && space == RideSpace.BLOCKED) return;
        blockReentry = false;

        face(yaw);
        noPhysics = true;
        try { move(MoverType.SELF, step); }
        finally { noPhysics = false; }
        setDeltaMovement(Vector3d.ZERO);
        fallDistance = 0;
        positionRider(rider);
        if (space == RideSpace.OPEN) {
            phaseEntry = position();
            entryYaw = yRot;
            phaseRemaining = PHASE_RANGE;
            return;
        }
        phaseRemaining -= distance;
        if (phaseRemaining <= 1e-5) {
            returnToPhaseEntry();
            phaseRemaining = PHASE_RANGE;
            blockReentry = true;
            rider.displayClientMessage(new TranslationTextComponent("message.soulcatcherplus.soul_wyrm.phase_limit"), true);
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

    @Override public void positionRider(Entity passenger) {
        if (!hasPassenger(passenger)) return;
        Vector3d feet = riderFeet(position());
        passenger.setPos(feet.x, feet.y, feet.z);
        passenger.fallDistance = 0;
    }

    @com.github.bsideup.jabel.Desugar
    public record RiderPose(Vector3d hips, Vector3d heading, float pitch) {}

    public RiderPose riderPose(Entity passenger, float partialTick) {
        Section saddle = sections(partialTick)[1];
        Vector3d direction = saddle.forward();
        Vector3d flat = new Vector3d(direction.x, 0, direction.z);
        double horizontal = flat.length();
        Vector3d heading = horizontal > 1e-5 ? flat.scale(1 / horizontal) : forward(yRot);
        Vector3d up = new Vector3d(-heading.x * direction.y, horizontal, -heading.z * direction.y);
        Vector3d hips = saddle.position().subtract(direction.scale(SADDLE_BACK))
            .add(up.scale(SADDLE_UP + passenger.getMyRidingOffset() + .35));
        return new RiderPose(hips, heading, (float)Math.toDegrees(Math.atan2(-direction.y, horizontal)));
    }

    private static Vector3d riderFeet(Vector3d mount) {
        // Share the mount's center so a bent saddle cannot push the rider into the side wall.
        return mount.add(0, RIDER_BOX_HEIGHT_OFFSET, 0);
    }

    private static AxisAlignedBB playerBounds(LivingEntity passenger, Vector3d feet) {
        var size = passenger.getDimensions(Pose.STANDING);
        double radius = size.width * .5;
        return new AxisAlignedBB(feet.x - radius, feet.y, feet.z - radius,
            feet.x + radius, feet.y + size.height, feet.z + radius);
    }

    private boolean canRideAt(PlayerEntity rider, Vector3d point) {
        return rideSpace(rider, point) == RideSpace.OPEN;
    }

    private RideSpace rideSpace(PlayerEntity rider, Vector3d mount) {
        AxisAlignedBB mountBox = getBoundingBox().move(mount.subtract(position()));
        AxisAlignedBB riderBox = playerBounds(rider, riderFeet(mount));
        if (!accessible(mountBox.minmax(riderBox))) return RideSpace.UNAVAILABLE;
        return blocksClear(this, mountBox) && blocksClear(rider, riderBox) ? RideSpace.OPEN : RideSpace.BLOCKED;
    }

    private boolean blocksClear(Entity entity, AxisAlignedBB bounds) {
        return !level.getBlockCollisions(entity, bounds.deflate(1e-5)).findAny().isPresent();
    }

    private boolean accessible(AxisAlignedBB bounds) {
        var border = level.getWorldBorder();
        return bounds.minY >= 0 && bounds.maxY <= level.getMaxBuildHeight()
            && bounds.minX >= border.getMinX() && bounds.maxX <= border.getMaxX()
            && bounds.minZ >= border.getMinZ() && bounds.maxZ <= border.getMaxZ()
            && level.hasChunksAt(new BlockPos(bounds.minX, bounds.minY, bounds.minZ),
                new BlockPos(bounds.maxX, bounds.maxY, bounds.maxZ));
    }

    @Override public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        if (phaseEntry != null) {
            // Recover at the last open position if a save occurs inside a wall.
            tag.put("Pos", newDoubleList(phaseEntry.x, phaseEntry.y, phaseEntry.z));
            tag.put("Rotation", newFloatList(entryYaw, xRot));
        }
    }

    @Override public Vector3d getDismountLocationForPassenger(LivingEntity passenger) {
        Vector3d base = phaseEntry == null ? position() : phaseEntry;
        float yaw = phaseEntry == null ? yRot : entryYaw;
        for (int height = 0; height <= 2; height++) {
            for (int side = 0; side < 4; side++) {
                double angle = (yaw + 90 * side) * Math.PI / 180;
                Vector3d point = base.add(Math.cos(angle), height, Math.sin(angle));
                AxisAlignedBB bounds = playerBounds(passenger, point);
                if (accessible(bounds) && blocksClear(passenger, bounds)) return point;
            }
        }
        Vector3d feet = riderFeet(base);
        AxisAlignedBB bounds = playerBounds(passenger, feet);
        return accessible(bounds) && blocksClear(passenger, bounds) ? feet : super.getDismountLocationForPassenger(passenger);
    }

    @Override protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level.isClientSide && phaseEntry != null) cancelPhase();
    }

    @Override public void remove(boolean keepData) {
        if (!level.isClientSide && !keepData && isVehicle()) {
            cancelPhase();
            ejectPassengers();
            if (isVehicle()) return;
        }
        super.remove(keepData);
    }

    /** Include the forward saddle in picking while keeping a compact collision box. */
    @Override public float getPickRadius() { return .5f; }

    @Override public AxisAlignedBB getBoundingBoxForCulling() { return getBoundingBox().inflate(MODEL_LENGTH - 1); }
    @Override public boolean canAttack(LivingEntity target) { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public IPacket<?> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
