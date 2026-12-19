package net.minheur.betterosc.deathban;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minheur.betterosc.Betterosc;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class DeathBannedState extends PersistentState {
    private static final String DATA_ID = "betterosc_deathbanned";

    // DATA
    private final Set<BanEntry> deathBanned;
    private final Set<UUID> tagged;

    private static final Codec<DeathBannedState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    BanEntry.CODEC.listOf().<Set<BanEntry>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("death_banned")
                            .forGetter(state -> state.deathBanned),
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("tagged")
                            .forGetter(state -> state.tagged)
            ).apply(instance, DeathBannedState::new));

    private static final PersistentStateType<DeathBannedState> TYPE =
            new PersistentStateType<>(DATA_ID, DeathBannedState::new, CODEC, null);

    public DeathBannedState() {
        this(new HashSet<>(), new HashSet<>());
    }
    public DeathBannedState(Set<BanEntry> deathBanned, Set<UUID> tagged) {
        this.deathBanned = new HashSet<>(deathBanned);
        this.tagged = new HashSet<>(tagged);
    }

    public static DeathBannedState get(@NonNull MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) throw new IllegalStateException("Overworld unavailable");
        return overworld.getPersistentStateManager().getOrCreate(TYPE);
    }

    public boolean addBanned(UUID uuid, String name) {
        for (BanEntry entry : deathBanned) if (entry.uuid.equals(uuid)) return false;
        if (deathBanned.add(new BanEntry(uuid, name, LocalDateTime.now()))) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean unban(UUID uuid) {
        BanEntry correctEntry = null;
        for (BanEntry entry : deathBanned) if (entry.uuid.equals(uuid)) correctEntry = entry;
        if (correctEntry == null) return false;
        if (deathBanned.remove(correctEntry)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean isBanned(UUID uuid) {
        for (BanEntry entry : deathBanned) if (entry.uuid.equals(uuid)) return true;
        return false;
    }
    public @Nullable LocalDateTime getBannedAt(UUID uuid) {
        for (BanEntry entry : deathBanned) if (entry.uuid.equals(uuid)) return entry.bannedAt;
        return null;
    }
    public @Nullable String getName(UUID uuid) {
        for (BanEntry entry : deathBanned) if (entry.uuid.equals(uuid)) return entry.lastSeenName;
        return null;
    }

    public boolean tag(UUID uuid) {
        if (tagged.add(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean untag(UUID uuid) {
        if (tagged.remove(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean isTagged(UUID uuid) {
        return tagged.contains(uuid);
    }

    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<BanEntry> getDeathBanned() {
        return Set.copyOf(deathBanned);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getTagged() {
        return Set.copyOf(tagged);
    }

    public record BanEntry(UUID uuid, String lastSeenName, LocalDateTime bannedAt) {
        public static final Codec<BanEntry> CODEC =
                RecordCodecBuilder.create(instance -> instance.group(
                        Uuids.CODEC.fieldOf("uuid").forGetter(state -> state.uuid),
                        Codec.STRING.fieldOf("last_seen_name").forGetter(state -> state.lastSeenName),
                        Betterosc.LOCAL_DATE_TIME_CODEC.fieldOf("banned_at").forGetter(state -> state.bannedAt)
                ).apply(instance, BanEntry::new));
    }

}
