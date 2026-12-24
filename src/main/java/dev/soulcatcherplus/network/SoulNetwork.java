// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.network;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.altar.SoulAltarMenu;
import dev.soulcatcherplus.companion.*;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import dev.soulcatcherplus.api.SoulAdapters;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.PacketBuffer;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public final class SoulNetwork {
    private static final String VERSION = "26";
    // Even two 256-character UTF-8 strings per row keep a part below 64 KiB.
    public static final int STATE_ROWS_PER_PART = 32;
    // Server-thread-only, weakly held session state: unlike world time this clock runs while paused.
    private static final Map<ServerPlayerEntity, UiRateLimit> UI_RATE_LIMITS = new WeakHashMap<>();
    private static final class UiRateLimit {
        long action, preview, refresh, wheelRefresh, appearance;
    }
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(SoulCatcherPlus.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    @com.github.bsideup.jabel.Desugar
    public record Row(UUID id, String entityType, String name, int cost, double maxHealth, boolean active,
            long cooldown, String command, SummonRules.Status status, boolean favorite, boolean localizedFormName,
            int followTeleportDistance, int aggressionDistance, int defaultAggressionDistance) {
        public String displayName() {
            return localizedFormName ? new net.minecraft.util.text.TranslationTextComponent(name).getString() : name;
        }
    }
    @com.github.bsideup.jabel.Desugar
    public record State(boolean openScreen, int energy, int cageCapacity, int cageSlot, int activeCount, int summonLimit,
            boolean commandMode, boolean group, CompanionBrain.Mode summonOrder, UUID selected, List<Row> rows) {
        static State read(PacketBuffer b) {
            boolean open = b.readBoolean();
            int energy = b.readVarInt(), cageCapacity = b.readVarInt(), cageSlot = b.readInt();
            int activeCount = b.readVarInt(), limit = b.readVarInt();
            boolean mode = b.readBoolean(), group = b.readBoolean();
            CompanionBrain.Mode summonOrder = b.readEnum(CompanionBrain.Mode.class);
            UUID selected = b.readBoolean() ? b.readUUID() : null;
            int size = b.readVarInt();
            if (size < 0 || size > STATE_ROWS_PER_PART) throw new IllegalArgumentException("Invalid soul state part size");
            List<Row> rows = new ArrayList<>();
            for (int i = 0; i < size; i++) rows.add(new Row(b.readUUID(), b.readUtf(256), b.readUtf(256), b.readVarInt(),
                b.readDouble(), b.readBoolean(), b.readVarLong(), b.readUtf(16), b.readEnum(SummonRules.Status.class),
                b.readBoolean(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
            return new State(open, energy, cageCapacity, cageSlot, activeCount, limit, mode, group, summonOrder, selected, com.google.common.collect.ImmutableList.copyOf(rows));
        }
        void write(PacketBuffer b) {
            if (rows.size() > STATE_ROWS_PER_PART) throw new IllegalArgumentException("Soul state part too large");
            b.writeBoolean(openScreen);
            b.writeVarInt(energy); b.writeVarInt(cageCapacity); b.writeInt(cageSlot);
            b.writeVarInt(activeCount); b.writeVarInt(summonLimit);
            b.writeBoolean(commandMode); b.writeBoolean(group); b.writeEnum(summonOrder);
            b.writeBoolean(selected != null); if (selected != null) b.writeUUID(selected);
            b.writeVarInt(rows.size());
            for (Row row : rows) { b.writeUUID(row.id); b.writeUtf(row.entityType, 256); b.writeUtf(row.name, 256); b.writeVarInt(row.cost);
                b.writeDouble(row.maxHealth); b.writeBoolean(row.active); b.writeVarLong(row.cooldown);
                b.writeUtf(row.command, 16); b.writeEnum(row.status); b.writeBoolean(row.favorite);
                b.writeBoolean(row.localizedFormName); b.writeVarInt(row.followTeleportDistance);
                b.writeVarInt(row.aggressionDistance); b.writeVarInt(row.defaultAggressionDistance); }
        }
    }
    @com.github.bsideup.jabel.Desugar
    public record StatePart(UUID snapshot, int offset, int total, State state) {
        static StatePart read(PacketBuffer b) {
            UUID snapshot = b.readUUID();
            int offset = b.readVarInt(), total = b.readVarInt();
            State state = State.read(b);
            if (total < 0 || total > PlayerSouls.MAX_ENTRIES || offset < 0 || offset > total
                    || offset + state.rows().size() > total || (total > 0 && state.rows().isEmpty()))
                throw new IllegalArgumentException("Invalid soul snapshot bounds");
            return new StatePart(snapshot, offset, total, state);
        }
        void write(PacketBuffer b) {
            b.writeUUID(snapshot); b.writeVarInt(offset); b.writeVarInt(total); state.write(b);
        }
    }
    public enum Action { SELECT, SUMMON, RECALL, RECALL_ALL, FOLLOW, WAIT, GUARD, TOGGLE_MODE, TOGGLE_GROUP, REFRESH, OPEN, TOGGLE_FAVORITE, AGGRESSIVE, FORGET_FORM, TELEPORT }
    @com.github.bsideup.jabel.Desugar
    public record Request(Action action, UUID entry) {
        static Request read(PacketBuffer b) {
            return new Request(b.readEnum(Action.class), b.readBoolean() ? b.readUUID() : null);
        }
        void write(PacketBuffer b) { b.writeEnum(action); b.writeBoolean(entry != null); if (entry != null) b.writeUUID(entry); }
    }
    public enum WheelAction { OPEN, REFRESH, FOLLOW, WAIT, GUARD, RECALL, AGGRESSIVE, TELEPORT }
    @com.github.bsideup.jabel.Desugar
    public record WheelRequest(WheelAction action, UUID entry, boolean group) {
        public WheelRequest(WheelAction action, UUID entry) { this(action, entry, false); }
        static WheelRequest read(PacketBuffer b) {
            return new WheelRequest(b.readEnum(WheelAction.class), b.readBoolean() ? b.readUUID() : null, b.readBoolean());
        }
        void write(PacketBuffer b) {
            b.writeEnum(action); b.writeBoolean(entry != null); if (entry != null) b.writeUUID(entry);
            b.writeBoolean(group);
        }
    }
    @com.github.bsideup.jabel.Desugar
    public record Companion(UUID entry, String name, boolean localizedName, float health, float maxHealth, String command, boolean loaded) {}
    /** Active-only snapshot: health is live server data; unloaded companions have explicitly unknown HP. */
    @com.github.bsideup.jabel.Desugar
    public record WheelState(int energy, int cageCapacity, int cageSlot, List<Companion> companions) {
        static WheelState read(PacketBuffer b) {
            int energy = b.readVarInt(), cageCapacity = b.readVarInt(), cageSlot = b.readInt(), size = b.readVarInt();
            if (size < 0 || size > PlayerSouls.MAX_ENTRIES) throw new IllegalArgumentException("Invalid companion count");
            List<Companion> companions = new ArrayList<>();
            for (int i = 0; i < size; i++) companions.add(new Companion(b.readUUID(), b.readUtf(256), b.readBoolean(),
                b.readFloat(), b.readFloat(), b.readUtf(16), b.readBoolean()));
            return new WheelState(energy, cageCapacity, cageSlot, com.google.common.collect.ImmutableList.copyOf(companions));
        }
        void write(PacketBuffer b) {
            b.writeVarInt(energy); b.writeVarInt(cageCapacity); b.writeInt(cageSlot); b.writeVarInt(companions.size());
            for (Companion companion : companions) {
                b.writeUUID(companion.entry); b.writeUtf(companion.name, 256); b.writeBoolean(companion.localizedName);
                b.writeFloat(companion.health); b.writeFloat(companion.maxHealth);
                b.writeUtf(companion.command, 16); b.writeBoolean(companion.loaded);
            }
        }
    }
    @com.github.bsideup.jabel.Desugar
    public record Ghost(int entityId, UUID entityUuid, UUID owner, SoulAppearance appearance) {
        static Ghost read(PacketBuffer b) {
            return new Ghost(b.readVarInt(), b.readUUID(), b.readUUID(), new SoulAppearance(b.readInt(), b.readFloat()));
        }
        void write(PacketBuffer b) {
            b.writeVarInt(entityId); b.writeUUID(entityUuid); b.writeUUID(owner);
            b.writeInt(appearance.color()); b.writeFloat(appearance.opacity());
        }
    }
    /** C2S carries no owner UUID: a client can change only its own saved preference. */
    @com.github.bsideup.jabel.Desugar
    public record AppearanceRequest(SoulAppearance appearance) {
        static AppearanceRequest read(PacketBuffer b) { return new AppearanceRequest(new SoulAppearance(b.readInt(), b.readFloat())); }
        void write(PacketBuffer b) { b.writeInt(appearance.color()); b.writeFloat(appearance.opacity()); }
    }
    @com.github.bsideup.jabel.Desugar
    public record AppearanceState(UUID owner, SoulAppearance appearance) {
        static AppearanceState read(PacketBuffer b) {
            return new AppearanceState(b.readUUID(), new SoulAppearance(b.readInt(), b.readFloat()));
        }
        void write(PacketBuffer b) { b.writeUUID(owner); b.writeInt(appearance.color()); b.writeFloat(appearance.opacity()); }
    }
    @com.github.bsideup.jabel.Desugar
    public record ProjectorUpdate(int window, dev.soulcatcherplus.projector.ProjectorSettings settings) {
        static ProjectorUpdate read(PacketBuffer b) {
            return new ProjectorUpdate(b.readVarInt(), new dev.soulcatcherplus.projector.ProjectorSettings(
                b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readBoolean(), b.readUnsignedByte()));
        }
        void write(PacketBuffer b) {
            b.writeVarInt(window); b.writeInt(settings.scale()); b.writeInt(settings.color());
            b.writeInt(settings.angle()); b.writeInt(settings.opacity()); b.writeBoolean(settings.rotating()); b.writeByte(settings.heightTenths());
        }
    }
    @com.github.bsideup.jabel.Desugar
    public record AltarInscribe(int window, UUID entry) {
        static AltarInscribe read(PacketBuffer b) { return new AltarInscribe(b.readVarInt(), b.readUUID()); }
        void write(PacketBuffer b) { b.writeVarInt(window); b.writeUUID(entry); }
    }
    @com.github.bsideup.jabel.Desugar
    public record PreviewRequest(UUID entry) {
        static PreviewRequest read(PacketBuffer b) { return new PreviewRequest(b.readUUID()); }
        void write(PacketBuffer b) { b.writeUUID(entry); }
    }
    @com.github.bsideup.jabel.Desugar
    public record Preview(UUID entry, String entityType, CompoundNBT appearance) {
        static Preview read(PacketBuffer b) {
            UUID entry = b.readUUID();
            String type = b.readUtf(256);
            CompoundNBT appearance = b.readNbt(new NBTSizeTracker(2 * 1024 * 1024));
            return new Preview(entry, type, appearance == null ? new CompoundNBT() : appearance);
        }
        void write(PacketBuffer b) { b.writeUUID(entry); b.writeUtf(entityType, 256); b.writeNbt(appearance); }
    }
    /** Visual-only departure; includes a fallback envelope if the entity is already untracked. */
    @com.github.bsideup.jabel.Desugar
    public record Dissolve(int entityId, UUID entityUuid, ResourceLocation dimension,
            double x, double y, double z, float width, float height) {
        static Dissolve read(PacketBuffer b) {
            return new Dissolve(b.readVarInt(), b.readUUID(), b.readResourceLocation(),
                b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat());
        }
        void write(PacketBuffer b) {
            b.writeVarInt(entityId); b.writeUUID(entityUuid); b.writeResourceLocation(dimension);
            b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); b.writeFloat(width); b.writeFloat(height);
        }
    }
    @com.github.bsideup.jabel.Desugar
    public record WyrmPhaseToggle(int mountId) {
        static WyrmPhaseToggle read(PacketBuffer b) { return new WyrmPhaseToggle(b.readVarInt()); }
        void write(PacketBuffer b) { b.writeVarInt(mountId); }
    }

    public static void register() {
        CHANNEL.registerMessage(0, StatePart.class, StatePart::write, StatePart::read, SoulNetwork::state,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Request.class, Request::write, Request::read, SoulNetwork::request,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, Ghost.class, Ghost::write, Ghost::read, SoulNetwork::ghostPacket,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, PreviewRequest.class, PreviewRequest::write, PreviewRequest::read, SoulNetwork::previewRequest,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, Preview.class, Preview::write, Preview::read, SoulNetwork::previewPacket,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, Dissolve.class, Dissolve::write, Dissolve::read, SoulNetwork::dissolvePacket,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6, WheelRequest.class, WheelRequest::write, WheelRequest::read, SoulNetwork::wheelRequest,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7, WheelState.class, WheelState::write, WheelState::read, SoulNetwork::wheelState,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(8, AppearanceRequest.class, AppearanceRequest::write, AppearanceRequest::read, SoulNetwork::appearanceRequest,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(9, AppearanceState.class, AppearanceState::write, AppearanceState::read, SoulNetwork::appearanceState,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(10, ProjectorUpdate.class, ProjectorUpdate::write, ProjectorUpdate::read, SoulNetwork::projectorUpdate,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(11, AltarInscribe.class, AltarInscribe::write, AltarInscribe::read, SoulNetwork::altarInscribe,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(12, TotemFlash.class, (packet, buffer) -> {}, buffer -> TotemFlash.SHOW,
            (packet, context) -> {
                NetworkEvent.Context ctx = context.get();
                ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> dev.soulcatcherplus.client.ClientPackets::showSacrificeTotem));
                ctx.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(13, SoulDistanceRequest.class, SoulDistanceRequest::write,
            SoulDistanceRequest::read, SoulNetwork::soulDistanceRequest, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(14, WyrmPhaseToggle.class, WyrmPhaseToggle::write, WyrmPhaseToggle::read,
            (packet, supplier) -> {
                NetworkEvent.Context context = supplier.get();
                context.enqueueWork(() -> {
                    ServerPlayerEntity rider = context.getSender();
                    if (rider != null && rider.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.getId() == packet.mountId())
                        wyrm.togglePhase(rider);
                });
                context.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    @com.github.bsideup.jabel.Desugar
    public record SoulDistanceRequest(UUID entry, boolean aggression, int distance) {
        static SoulDistanceRequest read(PacketBuffer b) { return new SoulDistanceRequest(b.readUUID(), b.readBoolean(), b.readVarInt()); }
        void write(PacketBuffer b) { b.writeUUID(entry); b.writeBoolean(aggression); b.writeVarInt(distance); }
    }
    private static void soulDistanceRequest(SoulDistanceRequest packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !player.isAlive() || player.isSpectator()) return;
            SoulEntry entry = SoulService.data(player).entries.get(packet.entry);
            if (entry == null) return;
            boolean changed = packet.aggression ? entry.setAggressionDistance(packet.distance)
                : entry.setFollowTeleportDistance(packet.distance);
            if (changed) SoulService.changed(player);
        });
        context.setPacketHandled(true);
    }
    private enum TotemFlash { SHOW }
    public static void showSacrificeTotem(ServerPlayerEntity player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), TotemFlash.SHOW);
    }
    private static void altarInscribe(AltarInscribe packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayerEntity player = ctx.getSender();
            if (player != null && player.containerMenu instanceof SoulAltarMenu menu && menu.containerId == packet.window())
                menu.inscribe(player, packet.entry());
        });
        ctx.setPacketHandled(true);
    }
    public static void sendAltarCollection(ServerPlayerEntity player) { sendState(player, false); }
    public static void open(ServerPlayerEntity player) {
        if (SoulService.holdsScythe(player)) sendState(player, true);
    }
    private static void sendState(ServerPlayerEntity player, boolean openScreen) {
        PlayerSouls data = SoulService.data(player);
        SoulCages.Pool pool = SoulCages.pool(player);
        SummonRules.Context availabilityContext = SoulService.summonContext(player, pool);
        List<Row> rows = data.entries.values().stream().map(e -> {
            MobEntity active = SoulService.activeMob(player, e);
            String command = currentCommand(active);
            SummonRules.Availability availability = SummonRules.inspect(availabilityContext, e);
            var form = e.forgottenForm();
            boolean localizedForm = form != null && !e.hasCustomName();
            return new Row(e.id, e.entityType, localizedForm ? form.nameKey() : abbreviate(e.name),
                e.cost, e.maxHealth, e.activeEntity != null, availability.recoverySeconds(), command,
                availability.status(), data.isFavorite(e.entityType), localizedForm, e.followTeleportDistance(),
                e.aggressionDistance(), (int)Math.round(CompanionBrain.defaultAggressionDistance(active)));
        }).collect(com.google.common.collect.ImmutableList.toImmutableList());
        UUID snapshot = UUID.randomUUID();
        // Always send one part, including an empty collection. Clients apply only a complete snapshot.
        for (int offset = 0; offset < Math.max(1, rows.size()); offset += STATE_ROWS_PER_PART) {
            State part = new State(openScreen, pool.energy(), pool.capacity(), pool.displaySlot(), availabilityContext.activeCount(), availabilityContext.limit(),
                data.commandMode, data.commandGroup, data.summonOrder, data.selected,
                com.google.common.collect.ImmutableList.copyOf(rows.subList(offset, Math.min(rows.size(), offset + STATE_ROWS_PER_PART))));
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StatePart(snapshot, offset, rows.size(), part));
        }
    }
    public static void ghost(ServerPlayerEntity player, Entity entity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), ghostState(entity));
    }
    public static void ghost(Entity entity) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), ghostState(entity));
    }
    private static Ghost ghostState(Entity entity) {
        UUID owner = CompanionBrain.owner(entity);
        return new Ghost(entity.getId(), entity.getUUID(), owner, SoulLedger.get(entity.getServer()).player(owner).appearance);
    }
    private static void appearanceRequest(AppearanceRequest packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !packet.appearance.valid()) return;
            long now = System.nanoTime();
            UiRateLimit rate = UI_RATE_LIMITS.computeIfAbsent(player, p -> new UiRateLimit());
            if (rate.appearance != 0 && now - rate.appearance < 0) return;
            rate.appearance = now + 200_000_000L;
            PlayerSouls data = SoulService.data(player);
            if (packet.appearance.equals(data.appearance)) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AppearanceState(player.getUUID(), data.appearance));
                return;
            }
            data.appearance = packet.appearance;
            SoulService.changed(player);
            // One small owner update, not a scan or packet per summoned creature.
            CHANNEL.send(PacketDistributor.ALL.noArg(), new AppearanceState(player.getUUID(), data.appearance));
        });
        context.setPacketHandled(true);
    }
    private static void appearanceState(AppearanceState packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> dev.soulcatcherplus.client.SoulAppearances.receive(packet.owner, packet.appearance, context.getNetworkManager())));
        context.setPacketHandled(true);
    }
    private static void projectorUpdate(ProjectorUpdate packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player != null && !player.isSpectator() && packet.settings.valid()
                    && player.containerMenu instanceof dev.soulcatcherplus.projector.SoulProjectorContainer menu
                    && menu.containerId == packet.window && menu.stillValid(player)) menu.queueSettings(packet.settings);
        });
        context.setPacketHandled(true);
    }
    public static void dissolve(MobEntity mob) {
        if (mob.level.isClientSide || mob.getPersistentData().getBoolean("scp_dissolving")) return;
        mob.getPersistentData().putBoolean("scp_dissolving", true);
        // Send before the removal packet; clients retain a short-lived visual echo only.
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> mob), new Dissolve(mob.getId(), mob.getUUID(),
            mob.level.dimension().location(), mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth(), mob.getBbHeight()));
    }
    private static void request(Request packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !player.isAlive() || player.isSpectator()) return;
            // Per-player throttle; packet state is never accepted as authority.
            long now = System.nanoTime();
            UiRateLimit rate = UI_RATE_LIMITS.computeIfAbsent(player, p -> new UiRateLimit());
            if (packet.action == Action.REFRESH) {
                if (rate.refresh == 0 || now - rate.refresh >= 0) {
                    rate.refresh = now + 1_000_000_000L;
                    sendState(player, false);
                }
                return;
            }
            if (rate.action != 0 && now - rate.action < 0) return;
            rate.action = now + 100_000_000L;
            PlayerSouls data = SoulService.data(player);
            if (packet.action != Action.TOGGLE_FAVORITE && packet.action != Action.FORGET_FORM
                    && data.entries.containsKey(packet.entry)) data.selected = packet.entry;
            switch (packet.action) {
                case SELECT -> { if (data.entries.containsKey(packet.entry)) data.selected = packet.entry; }
                case SUMMON -> { if (packet.entry != null) SoulService.summon(player, packet.entry); }
                case RECALL -> { SoulEntry entry = data.entries.get(packet.entry); if (entry != null) SoulService.recall(player.server, entry); }
                case RECALL_ALL -> SoulService.recallAll(player);
                case FOLLOW -> SoulService.command(player, CompanionBrain.Mode.FOLLOW);
                case WAIT -> SoulService.command(player, CompanionBrain.Mode.WAIT);
                case GUARD -> SoulService.command(player, CompanionBrain.Mode.GUARD);
                case AGGRESSIVE -> SoulService.command(player, CompanionBrain.Mode.AGGRESSIVE);
                case TELEPORT -> SoulService.teleport(player);
                case TOGGLE_MODE -> data.commandMode = !data.commandMode;
                case TOGGLE_GROUP -> data.commandGroup = !data.commandGroup;
                case TOGGLE_FAVORITE -> data.toggleFavorite(packet.entry);
                case FORGET_FORM -> SoulService.forgetForm(player, packet.entry);
                case OPEN -> { open(player); return; }
                case REFRESH -> { return; }
            }
            SoulService.changed(player);
            sendState(player, false);
        });
        context.setPacketHandled(true);
    }
    private static void state(StatePart packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> dev.soulcatcherplus.client.ClientPackets.statePart(packet)));
        context.setPacketHandled(true);
    }
    private static void sendWheelState(ServerPlayerEntity player) {
        PlayerSouls data = SoulService.data(player);
        SoulCages.Pool pool = SoulCages.pool(player);
        List<Companion> companions = data.entries.values().stream().filter(e -> e.activeEntity != null).map(entry -> {
            MobEntity mob = SoulService.activeMob(player, entry);
            boolean loaded = mob != null && Float.isFinite(mob.getHealth()) && Float.isFinite(mob.getMaxHealth());
            boolean localizedName = entry.entityType.startsWith(SoulCatcherPlus.ID + ":") && !entry.hasCustomName();
            var form = entry.forgottenForm();
            String name = !localizedName ? abbreviate(entry.name)
                : form != null ? form.nameKey() : "entity." + entry.entityType.replace(':', '.');
            return new Companion(entry.id, name, localizedName, loaded ? Math.max(0, mob.getHealth()) : 0,
                loaded ? Math.max(1, mob.getMaxHealth()) : 0, loaded ? currentCommand(mob) : "", loaded);
        }).collect(com.google.common.collect.ImmutableList.toImmutableList());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WheelState(pool.energy(), pool.capacity(), pool.displaySlot(), companions));
    }
    private static void wheelRequest(WheelRequest packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !player.isAlive() || player.isSpectator()) return;
            if (!SoulService.holdsScythe(player)) return;
            long now = System.nanoTime();
            UiRateLimit rate = UI_RATE_LIMITS.computeIfAbsent(player, p -> new UiRateLimit());
            if (packet.action == WheelAction.OPEN || packet.action == WheelAction.REFRESH) {
                if (rate.wheelRefresh != 0 && now - rate.wheelRefresh < 0) return;
                rate.wheelRefresh = now + 250_000_000L;
            } else {
                if (rate.action != 0 && now - rate.action < 0) return;
                rate.action = now + 100_000_000L;
                SoulEntry entry = packet.group ? null : SoulService.data(player).entries.get(packet.entry);
                if (!packet.group && (entry == null || entry.activeEntity == null)) return;
                if (packet.action == WheelAction.RECALL) {
                    if (packet.group) SoulService.recallAll(player);
                    else SoulService.recall(player.server, entry);
                } else if (packet.action == WheelAction.TELEPORT) {
                    if (packet.group) SoulService.teleportAll(player);
                    else SoulService.teleportOne(player, entry.id);
                } else {
                    CompanionBrain.Mode mode = switch (packet.action) {
                        case FOLLOW -> CompanionBrain.Mode.FOLLOW;
                        case WAIT -> CompanionBrain.Mode.WAIT;
                        case GUARD -> CompanionBrain.Mode.GUARD;
                        case AGGRESSIVE -> CompanionBrain.Mode.AGGRESSIVE;
                        default -> null;
                    };
                    if (mode == null) return;
                    if (packet.group) SoulService.commandAll(player, mode);
                    else SoulService.commandOne(player, entry.id, mode);
                }
            }
            sendWheelState(player);
        });
        context.setPacketHandled(true);
    }
    private static void wheelState(WheelState packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> dev.soulcatcherplus.client.ClientPackets.wheel(packet)));
        context.setPacketHandled(true);
    }
    private static void ghostPacket(Ghost packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> dev.soulcatcherplus.client.ClientPackets.ghost(packet, context.getNetworkManager())));
        context.setPacketHandled(true);
    }
    private static void previewRequest(PreviewRequest packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !player.isAlive() || player.isSpectator()) return;
            long now = System.nanoTime();
            UiRateLimit rate = UI_RATE_LIMITS.computeIfAbsent(player, p -> new UiRateLimit());
            if (rate.preview != 0 && now - rate.preview < 0) return;
            rate.preview = now + 100_000_000L;
            SoulEntry entry = SoulService.data(player).entries.get(packet.entry);
            if (entry == null) return;
            CompoundNBT appearance = new CompoundNBT();
            try {
                appearance = SoulSnapshots.preview(entry);
            } catch (RuntimeException | IOException error) {
                org.apache.logging.log4j.LogManager.getLogger().warn("Unable to prepare soul preview for {}", entry.entityType, error);
            }
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Preview(entry.id, entry.entityType, appearance));
        });
        context.setPacketHandled(true);
    }
    private static void previewPacket(Preview packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> dev.soulcatcherplus.client.ClientPackets.preview(packet)));
        context.setPacketHandled(true);
    }
    private static void dissolvePacket(Dissolve packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> dev.soulcatcherplus.client.ClientPackets.dissolve(packet)));
        context.setPacketHandled(true);
    }
    private static String currentCommand(MobEntity mob) {
        return mob != null && SoulAdapters.get(mob).usesStandardBrain(mob)
            ? CompanionBrain.mode(mob).name() : "";
    }
    private static String abbreviate(String name) { return name.length() <= 256 ? name : name.substring(0, 256); }
    private SoulNetwork() {}
}
