// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.network;

import dev.soulcatcherplus.entity.SoulWyrmEntity;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.*;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.api.SoulAdapters;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class SoulNetwork {
    private static final int VERSION = 26;
    // Even two 256-character UTF-8 strings per row keep a part below 64 KiB.
    public static final int STATE_ROWS_PER_PART = 32;
    private static final int MAX_PREVIEW_BYTES = 16 * 1024;
    // Server-thread-only, weakly held session state: unlike world time this clock runs while paused.
    private static final Map<ServerPlayer, UiRateLimit> UI_RATE_LIMITS = new WeakHashMap<>();
    private static final class UiRateLimit {
        long action, preview, refresh, wheelRefresh, appearance;
    }
    public record Row(UUID id, String entityType, String name, int cost, double maxHealth, boolean active,
            long cooldown, String command, SummonRules.Status status, boolean favorite, boolean localizedFormName,
            int followTeleportDistance, int aggressionDistance, int defaultAggressionDistance) {
        public String displayName() {
            return localizedFormName ? Component.translatable(name).getString() : name;
        }
    }
    public record State(boolean openScreen, int energy, int cageCapacity, int cageSlot, int activeCount, int summonLimit,
            boolean commandMode, boolean group, CompanionBrain.Mode summonOrder, UUID selected, List<Row> rows) {
        static State read(FriendlyByteBuf b) {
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
        void write(FriendlyByteBuf b) {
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
    public record StatePart(UUID snapshot, int offset, int total, State state) implements CustomPacketPayload {
        static final Type<StatePart> TYPE = id("state_part");
        @Override public Type<StatePart> type() { return TYPE; }
        static StatePart read(FriendlyByteBuf b) {
            UUID snapshot = b.readUUID();
            int offset = b.readVarInt(), total = b.readVarInt();
            State state = State.read(b);
            if (total < 0 || total > PlayerSouls.MAX_ENTRIES || offset < 0 || offset > total
                    || offset + state.rows().size() > total || (total > 0 && state.rows().isEmpty()))
                throw new IllegalArgumentException("Invalid soul snapshot bounds");
            return new StatePart(snapshot, offset, total, state);
        }
        void write(FriendlyByteBuf b) {
            b.writeUUID(snapshot); b.writeVarInt(offset); b.writeVarInt(total); state.write(b);
        }
    }
    public enum Action { SELECT, SUMMON, RECALL, RECALL_ALL, FOLLOW, WAIT, GUARD, TOGGLE_MODE, TOGGLE_GROUP, REFRESH, OPEN, TOGGLE_FAVORITE, AGGRESSIVE, FORGET_FORM, TELEPORT }
    public record Request(Action action, UUID entry) implements CustomPacketPayload {
        static final Type<Request> TYPE = id("request");
        @Override public Type<Request> type() { return TYPE; }
        static Request read(FriendlyByteBuf b) {
            return new Request(b.readEnum(Action.class), b.readBoolean() ? b.readUUID() : null);
        }
        void write(FriendlyByteBuf b) { b.writeEnum(action); b.writeBoolean(entry != null); if (entry != null) b.writeUUID(entry); }
    }
    public enum WheelAction { OPEN, REFRESH, FOLLOW, WAIT, GUARD, RECALL, AGGRESSIVE, TELEPORT }
    public record WheelRequest(WheelAction action, UUID entry, boolean group) implements CustomPacketPayload {
        static final Type<WheelRequest> TYPE = id("wheel_request");
        @Override public Type<WheelRequest> type() { return TYPE; }
        public WheelRequest(WheelAction action, UUID entry) { this(action, entry, false); }
        static WheelRequest read(FriendlyByteBuf b) {
            return new WheelRequest(b.readEnum(WheelAction.class), b.readBoolean() ? b.readUUID() : null, b.readBoolean());
        }
        void write(FriendlyByteBuf b) {
            b.writeEnum(action); b.writeBoolean(entry != null); if (entry != null) b.writeUUID(entry);
            b.writeBoolean(group);
        }
    }
    public record Companion(UUID entry, String name, boolean localizedName, float health, float maxHealth, String command, boolean loaded) {}
    /** Active-only snapshot: health is live server data; unloaded companions have explicitly unknown HP. */
    public record WheelState(int energy, int cageCapacity, int cageSlot, List<Companion> companions) implements CustomPacketPayload {
        static final Type<WheelState> TYPE = id("wheel_state");
        @Override public Type<WheelState> type() { return TYPE; }
        static WheelState read(FriendlyByteBuf b) {
            int energy = b.readVarInt(), cageCapacity = b.readVarInt(), cageSlot = b.readInt(), size = b.readVarInt();
            if (size < 0 || size > PlayerSouls.MAX_ENTRIES) throw new IllegalArgumentException("Invalid companion count");
            List<Companion> companions = new ArrayList<>();
            for (int i = 0; i < size; i++) companions.add(new Companion(b.readUUID(), b.readUtf(256), b.readBoolean(),
                b.readFloat(), b.readFloat(), b.readUtf(16), b.readBoolean()));
            return new WheelState(energy, cageCapacity, cageSlot, com.google.common.collect.ImmutableList.copyOf(companions));
        }
        void write(FriendlyByteBuf b) {
            b.writeVarInt(energy); b.writeVarInt(cageCapacity); b.writeInt(cageSlot); b.writeVarInt(companions.size());
            for (Companion companion : companions) {
                b.writeUUID(companion.entry); b.writeUtf(companion.name, 256); b.writeBoolean(companion.localizedName);
                b.writeFloat(companion.health); b.writeFloat(companion.maxHealth);
                b.writeUtf(companion.command, 16); b.writeBoolean(companion.loaded);
            }
        }
    }
    public record Ghost(int entityId, UUID entityUuid, UUID owner, SoulAppearance appearance) implements CustomPacketPayload {
        static final Type<Ghost> TYPE = id("ghost");
        @Override public Type<Ghost> type() { return TYPE; }
        static Ghost read(FriendlyByteBuf b) {
            return new Ghost(b.readVarInt(), b.readUUID(), b.readUUID(), new SoulAppearance(b.readInt(), b.readFloat()));
        }
        void write(FriendlyByteBuf b) {
            b.writeVarInt(entityId); b.writeUUID(entityUuid); b.writeUUID(owner);
            b.writeInt(appearance.color()); b.writeFloat(appearance.opacity());
        }
    }
    /** C2S carries no owner UUID: a client can change only its own saved preference. */
    public record AppearanceRequest(SoulAppearance appearance) implements CustomPacketPayload {
        static final Type<AppearanceRequest> TYPE = id("appearance_request");
        @Override public Type<AppearanceRequest> type() { return TYPE; }
        static AppearanceRequest read(FriendlyByteBuf b) { return new AppearanceRequest(new SoulAppearance(b.readInt(), b.readFloat())); }
        void write(FriendlyByteBuf b) { b.writeInt(appearance.color()); b.writeFloat(appearance.opacity()); }
    }
    public record AppearanceState(UUID owner, SoulAppearance appearance) implements CustomPacketPayload {
        static final Type<AppearanceState> TYPE = id("appearance_state");
        @Override public Type<AppearanceState> type() { return TYPE; }
        static AppearanceState read(FriendlyByteBuf b) {
            return new AppearanceState(b.readUUID(), new SoulAppearance(b.readInt(), b.readFloat()));
        }
        void write(FriendlyByteBuf b) { b.writeUUID(owner); b.writeInt(appearance.color()); b.writeFloat(appearance.opacity()); }
    }
    public record ProjectorUpdate(int window, dev.soulcatcherplus.projector.ProjectorSettings settings) implements CustomPacketPayload {
        static final Type<ProjectorUpdate> TYPE = id("projector_update");
        @Override public Type<ProjectorUpdate> type() { return TYPE; }
        static ProjectorUpdate read(FriendlyByteBuf b) {
            return new ProjectorUpdate(b.readVarInt(), new dev.soulcatcherplus.projector.ProjectorSettings(
                b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readBoolean(), b.readUnsignedByte()));
        }
        void write(FriendlyByteBuf b) {
            b.writeVarInt(window); b.writeInt(settings.scale()); b.writeInt(settings.color());
            b.writeInt(settings.angle()); b.writeInt(settings.opacity()); b.writeBoolean(settings.rotating());
            b.writeByte(settings.heightTenths());
        }
    }
    public record AltarInscribe(int window, UUID entry) implements CustomPacketPayload {
        static final Type<AltarInscribe> TYPE = id("altar_inscribe");
        @Override public Type<AltarInscribe> type() { return TYPE; }
        static AltarInscribe read(FriendlyByteBuf b) { return new AltarInscribe(b.readVarInt(), b.readUUID()); }
        void write(FriendlyByteBuf b) { b.writeVarInt(window); b.writeUUID(entry); }
    }
    public record PreviewRequest(UUID entry) implements CustomPacketPayload {
        static final Type<PreviewRequest> TYPE = id("preview_request");
        @Override public Type<PreviewRequest> type() { return TYPE; }
        static PreviewRequest read(FriendlyByteBuf b) { return new PreviewRequest(b.readUUID()); }
        void write(FriendlyByteBuf b) { b.writeUUID(entry); }
    }
    public record Preview(UUID entry, String entityType, CompoundTag appearance) implements CustomPacketPayload {
        static final Type<Preview> TYPE = id("preview");
        @Override public Type<Preview> type() { return TYPE; }
        static Preview read(FriendlyByteBuf b) {
            UUID entry = b.readUUID();
            String type = b.readUtf(256);
            var appearance = b.readNbt(NbtAccounter.create(2 * 1024 * 1024));
            return new Preview(entry, type, appearance instanceof CompoundTag tag ? tag : new CompoundTag());
        }
        void write(FriendlyByteBuf b) { b.writeUUID(entry); b.writeUtf(entityType, 256); b.writeNbt(appearance); }
    }
    /** Visual-only departure; includes a fallback envelope if the entity is already untracked. */
    public record Dissolve(int entityId, UUID entityUuid, Identifier dimension,
            double x, double y, double z, float width, float height) implements CustomPacketPayload {
        static final Type<Dissolve> TYPE = id("dissolve");
        @Override public Type<Dissolve> type() { return TYPE; }
        static Dissolve read(FriendlyByteBuf b) {
            return new Dissolve(b.readVarInt(), b.readUUID(), b.readIdentifier(),
                b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat());
        }
        void write(FriendlyByteBuf b) {
            b.writeVarInt(entityId); b.writeUUID(entityUuid); b.writeIdentifier(dimension);
            b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); b.writeFloat(width); b.writeFloat(height);
        }
    }
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, "v" + VERSION + "/" + path));
    }

    private static void send(Iterable<ServerPlayer> players, CustomPacketPayload packet) {
        for (ServerPlayer player : players) ServerPlayNetworking.send(player, packet);
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(StatePart.TYPE, StreamCodec.ofMember(StatePart::write, StatePart::read));
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, StreamCodec.ofMember(Request::write, Request::read));
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (packet, context) -> request(packet, context.player()));
        PayloadTypeRegistry.clientboundPlay().register(Ghost.TYPE, StreamCodec.ofMember(Ghost::write, Ghost::read));
        PayloadTypeRegistry.serverboundPlay().register(PreviewRequest.TYPE, StreamCodec.ofMember(PreviewRequest::write, PreviewRequest::read));
        ServerPlayNetworking.registerGlobalReceiver(PreviewRequest.TYPE, (packet, context) -> previewRequest(packet, context.player()));
        PayloadTypeRegistry.clientboundPlay().register(Preview.TYPE, StreamCodec.ofMember(Preview::write, Preview::read));
        PayloadTypeRegistry.clientboundPlay().register(Dissolve.TYPE, StreamCodec.ofMember(Dissolve::write, Dissolve::read));
        PayloadTypeRegistry.serverboundPlay().register(WheelRequest.TYPE, StreamCodec.ofMember(WheelRequest::write, WheelRequest::read));
        ServerPlayNetworking.registerGlobalReceiver(WheelRequest.TYPE, (packet, context) -> wheelRequest(packet, context.player()));
        PayloadTypeRegistry.clientboundPlay().register(WheelState.TYPE, StreamCodec.ofMember(WheelState::write, WheelState::read));
        PayloadTypeRegistry.serverboundPlay().register(AppearanceRequest.TYPE, StreamCodec.ofMember(AppearanceRequest::write, AppearanceRequest::read));
        ServerPlayNetworking.registerGlobalReceiver(AppearanceRequest.TYPE, (packet, context) -> appearanceRequest(packet, context.player()));
        PayloadTypeRegistry.clientboundPlay().register(AppearanceState.TYPE, StreamCodec.ofMember(AppearanceState::write, AppearanceState::read));
        PayloadTypeRegistry.serverboundPlay().register(ProjectorUpdate.TYPE, StreamCodec.ofMember(ProjectorUpdate::write, ProjectorUpdate::read));
        ServerPlayNetworking.registerGlobalReceiver(ProjectorUpdate.TYPE, (packet, context) -> projectorUpdate(packet, context.player()));
        PayloadTypeRegistry.serverboundPlay().register(AltarInscribe.TYPE, StreamCodec.ofMember(AltarInscribe::write, AltarInscribe::read));
        ServerPlayNetworking.registerGlobalReceiver(AltarInscribe.TYPE, (packet, context) -> altarInscribe(packet, context.player()));
        PayloadTypeRegistry.clientboundPlay().register(TotemFlash.TYPE, StreamCodec.unit(TotemFlash.SHOW));
        PayloadTypeRegistry.serverboundPlay().register(SoulDistanceRequest.TYPE, StreamCodec.ofMember(SoulDistanceRequest::write, SoulDistanceRequest::read));
        ServerPlayNetworking.registerGlobalReceiver(SoulDistanceRequest.TYPE, (packet, context) -> soulDistanceRequest(packet, context.player()));
        PayloadTypeRegistry.serverboundPlay().register(WyrmPhaseToggle.TYPE, StreamCodec.ofMember(WyrmPhaseToggle::write, WyrmPhaseToggle::read));
        ServerPlayNetworking.registerGlobalReceiver(WyrmPhaseToggle.TYPE, (packet, context) -> wyrmPhaseToggle(packet, context.player()));
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static final class Client {
        public static void register() {
            ClientPlayNetworking.registerGlobalReceiver(StatePart.TYPE, (packet, context) -> dev.soulcatcherplus.client.ClientPackets.statePart(packet));
            ClientPlayNetworking.registerGlobalReceiver(Ghost.TYPE, (packet, context) -> dev.soulcatcherplus.client.ClientPackets.ghost(packet, context.player().connection.getConnection()));
            ClientPlayNetworking.registerGlobalReceiver(Preview.TYPE, (packet, context) -> dev.soulcatcherplus.client.ClientPackets.preview(packet));
            ClientPlayNetworking.registerGlobalReceiver(Dissolve.TYPE, (packet, context) -> dev.soulcatcherplus.client.ClientPackets.dissolve(packet));
            ClientPlayNetworking.registerGlobalReceiver(WheelState.TYPE, (packet, context) -> dev.soulcatcherplus.client.ClientPackets.wheel(packet));
            ClientPlayNetworking.registerGlobalReceiver(AppearanceState.TYPE, (packet, context) -> dev.soulcatcherplus.client.SoulAppearances.receive(packet.owner, packet.appearance, context.player().connection.getConnection()));
            ClientPlayNetworking.registerGlobalReceiver(TotemFlash.TYPE, (packet, context) -> dev.soulcatcherplus.client.ClientPackets.showSacrificeTotem());
        }
    }
    public record WyrmPhaseToggle(int mountId) implements CustomPacketPayload {
        static final Type<WyrmPhaseToggle> TYPE = id("wyrm_phase_toggle");
        @Override public Type<WyrmPhaseToggle> type() { return TYPE; }
        static WyrmPhaseToggle read(FriendlyByteBuf b) { return new WyrmPhaseToggle(b.readVarInt()); }
        void write(FriendlyByteBuf b) { b.writeVarInt(mountId); }
    }
    private static void wyrmPhaseToggle(WyrmPhaseToggle packet, ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        if (player.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.getId() == packet.mountId())
            wyrm.togglePhase(player);
}
    public record SoulDistanceRequest(UUID entry, boolean aggression, int distance) implements CustomPacketPayload {
        static final Type<SoulDistanceRequest> TYPE = id("soul_distance_request");
        @Override public Type<SoulDistanceRequest> type() { return TYPE; }
        static SoulDistanceRequest read(FriendlyByteBuf b) { return new SoulDistanceRequest(b.readUUID(), b.readBoolean(), b.readVarInt()); }
        void write(FriendlyByteBuf b) { b.writeUUID(entry); b.writeBoolean(aggression); b.writeVarInt(distance); }
    }
    private static void soulDistanceRequest(SoulDistanceRequest packet, ServerPlayer player) {
            if (player == null || !player.isAlive() || player.isSpectator()) return;
            SoulEntry entry = SoulService.data(player).entries.get(packet.entry);
            if (entry == null) return;
            boolean changed = packet.aggression ? entry.setAggressionDistance(packet.distance)
                : entry.setFollowTeleportDistance(packet.distance);
            if (changed) SoulService.changed(player);
        }
    public static void sendAltarCollection(ServerPlayer player) { sendState(player, false); }
    private enum TotemFlash implements CustomPacketPayload {
        SHOW;
        static final Type<TotemFlash> TYPE = id("totem_flash");
        @Override public Type<TotemFlash> type() { return TYPE; }
    }

    public static void showSacrificeTotem(ServerPlayer player) {
        ServerPlayNetworking.send(player, TotemFlash.SHOW);
    }

    private static void altarInscribe(AltarInscribe packet, ServerPlayer player) {
        if (player != null
                && player.containerMenu instanceof dev.soulcatcherplus.altar.SoulAltarMenu menu
                && menu.containerId == packet.window()) menu.inscribe(player, packet.entry());
    }

    private static void projectorUpdate(ProjectorUpdate packet, ServerPlayer player) {
        if (player != null
                && player.containerMenu instanceof dev.soulcatcherplus.projector.SoulProjectorContainer menu
                && menu.containerId == packet.window() && packet.settings().valid()) menu.queueSettings(packet.settings());
    }

    private static void appearanceRequest(AppearanceRequest packet, ServerPlayer player) {
        if (player == null || !packet.appearance.valid()) return;
        UiRateLimit rate = UI_RATE_LIMITS.computeIfAbsent(player, ignored -> new UiRateLimit());
        long now = System.nanoTime();
        if (rate.appearance != 0 && now - rate.appearance < 0) return;
        rate.appearance = now + 200_000_000L;
        var data = SoulService.data(player);
        if (packet.appearance.equals(data.appearance)) {
            ServerPlayNetworking.send(player, new AppearanceState(player.getUUID(), data.appearance));
            return;
        }
        data.appearance = packet.appearance;
        SoulService.changed(player);
        send(PlayerLookup.all(player.level().getServer()), new AppearanceState(player.getUUID(), data.appearance));
    }


    public static void open(ServerPlayer player) {
        if (SoulService.holdsScythe(player)) sendState(player, true);
    }
    private static void sendState(ServerPlayer player, boolean openScreen) {
        PlayerSouls data = SoulService.data(player);
        SoulCages.Pool pool = SoulCages.pool(player);
        SummonRules.Context availabilityContext = SoulService.summonContext(player, pool);
        List<Row> rows = data.entries.values().stream().map(e -> {
            Mob active = SoulService.activeMob(player, e);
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
            ServerPlayNetworking.send(player, new StatePart(snapshot, offset, rows.size(), part));
        }
    }
    public static void ghost(ServerPlayer player, Entity entity) {
        ServerPlayNetworking.send(player, ghostPacketFor(entity));
    }
    public static void ghost(Entity entity) {
        send(PlayerLookup.tracking(entity), ghostPacketFor(entity));
    }
    private static Ghost ghostPacketFor(Entity entity) {
        UUID owner = CompanionBrain.owner(entity);
        return new Ghost(entity.getId(), entity.getUUID(), owner, SoulLedger.get(entity.level().getServer()).player(owner).appearance);
    }

    public static void dissolve(Mob mob) {
        if (mob.level().isClientSide() || dev.soulcatcherplus.SoulData.of(mob).getBooleanOr("scp_dissolving", false)) return;
        dev.soulcatcherplus.SoulData.of(mob).putBoolean("scp_dissolving", true);
        // Send before the removal packet; clients retain a short-lived visual echo only.
        send(PlayerLookup.tracking(mob), new Dissolve(mob.getId(), mob.getUUID(),
            mob.level().dimension().identifier(), mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth(), mob.getBbHeight()));
    }
    private static void request(Request packet, ServerPlayer player) {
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
            case RECALL -> { SoulEntry entry = data.entries.get(packet.entry); if (entry != null) SoulService.recall(player.level().getServer(), entry); }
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
    }
    private static void sendWheelState(ServerPlayer player) {
        PlayerSouls data = SoulService.data(player);
        SoulCages.Pool pool = SoulCages.pool(player);
        List<Companion> companions = data.entries.values().stream().filter(e -> e.activeEntity != null).map(entry -> {
            Mob mob = SoulService.activeMob(player, entry);
            boolean loaded = mob != null && Float.isFinite(mob.getHealth()) && Float.isFinite(mob.getMaxHealth());
            boolean localizedName = entry.entityType.startsWith(SoulCatcherPlus.ID + ":") && !entry.hasCustomName();
            var form = entry.forgottenForm();
            String name = !localizedName ? abbreviate(entry.name)
                : form != null ? form.nameKey() : "entity." + entry.entityType.replace(':', '.');
            return new Companion(entry.id, name, localizedName, loaded ? Math.max(0, mob.getHealth()) : 0,
                loaded ? Math.max(1, mob.getMaxHealth()) : 0, loaded ? currentCommand(mob) : "", loaded);
        }).collect(com.google.common.collect.ImmutableList.toImmutableList());
        ServerPlayNetworking.send(player, new WheelState(pool.energy(), pool.capacity(), pool.displaySlot(), companions));
    }
    private static void wheelRequest(WheelRequest packet, ServerPlayer player) {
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
                else SoulService.recall(player.level().getServer(), entry);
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
    }
    private static void previewRequest(PreviewRequest packet, ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        long now = System.nanoTime();
        UiRateLimit rate = UI_RATE_LIMITS.computeIfAbsent(player, p -> new UiRateLimit());
        if (rate.preview != 0 && now - rate.preview < 0) return;
        rate.preview = now + 100_000_000L;
        SoulEntry entry = SoulService.data(player).entries.get(packet.entry);
        if (entry == null) return;
        CompoundTag appearance = new CompoundTag();
        try {
            CompoundTag visual = SoulAdapters.get(Identifier.parse(entry.entityType)).previewData(entry.snapshot());
            // Never transmit identity, ownership, health, passengers, or the full server snapshot.
            visual = SoulSnapshots.sanitize(visual);
            visual.remove("soulcatcherplus:data"); visual.remove("ForgeCaps");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            NbtIo.write(visual, new DataOutputStream(bytes));
            if (bytes.size() <= MAX_PREVIEW_BYTES) appearance = visual;
            else org.apache.logging.log4j.LogManager.getLogger().warn("Soul preview data too large for {}", entry.entityType);
        } catch (RuntimeException | IOException error) {
            org.apache.logging.log4j.LogManager.getLogger().warn("Unable to prepare soul preview for {}", entry.entityType, error);
        }
        ServerPlayNetworking.send(player, new Preview(entry.id, entry.entityType, appearance));
    }
    private static String currentCommand(Mob mob) {
        return mob != null && SoulAdapters.get(mob).usesStandardBrain(mob)
            ? CompanionBrain.mode(mob).name() : "";
    }
    private static String abbreviate(String name) { return name.length() <= 256 ? name : name.substring(0, 256); }
    private SoulNetwork() {}
}
