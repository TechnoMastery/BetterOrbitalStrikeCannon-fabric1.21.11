package net.minheur.betterosc.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class DeathBannedState extends PersistentState {
    private static final String DATA_ID = "betterosc_deathbanned";

    // DATA
    private final Set<UUID> deathBanned;
    private final Set<UUID> tagged;

    private static final Codec<DeathBannedState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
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
    public DeathBannedState(Set<UUID> deathBanned, Set<UUID> tagged) {
        this.deathBanned = new HashSet<>(deathBanned);
        this.tagged = new HashSet<>(tagged);
    }

    public static DeathBannedState get(@NonNull MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) throw new IllegalStateException("Overworld unavailable");
        return overworld.getPersistentStateManager().getOrCreate(TYPE);
    }

    public boolean addBanned(UUID uuid) {
        if (deathBanned.add(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean unban(UUID uuid) {
        if (deathBanned.remove(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean isBanned(UUID uuid) {
        return deathBanned.contains(uuid);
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
    public @NonNull @Unmodifiable Set<UUID> getDeathBanned() {
        return Set.copyOf(deathBanned);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getTagged() {
        return Set.copyOf(tagged);
    }

}
