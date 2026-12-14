package net.minheur.betterosc;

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

public final class UsedItemsState extends PersistentState {
    private static final String DATA_ID = "betterosc_used_items";

    // DATA
    private final Set<UUID> usedItems;
    private final Set<UUID> castedRods;

    private static final Codec<UsedItemsState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("used_items")
                            .forGetter(state -> state.usedItems),
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("casted_rods")
                            .forGetter(state -> state.castedRods)
            ).apply(instance, UsedItemsState::new));

    private static final PersistentStateType<UsedItemsState> TYPE =
            new PersistentStateType<>(DATA_ID, UsedItemsState::new, CODEC, null);

    public UsedItemsState() {
        this.usedItems = new HashSet<>();
        this.castedRods = new HashSet<>();
    }
    public UsedItemsState(Set<UUID> usedItems, Set<UUID> castedRods) {
        this.usedItems = usedItems;
        this.castedRods = castedRods;
    }

    public static UsedItemsState get(@NonNull MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) throw new IllegalStateException("Overworld unavailable");
        return overworld.getPersistentStateManager().getOrCreate(TYPE);
    }

    // modifiers
    public boolean markCasted(UUID uuid) {
        if (castedRods.add(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean unmarkCasted(UUID uuid) {
        if (castedRods.remove(uuid)) {
            markDirty();
            return true;
        } else return false;
    }

    public boolean markUsed(UUID uuid) {
        if (usedItems.add(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean unmarkUsed(UUID uuid) {
        if (usedItems.remove(uuid)) {
            markDirty();
            return true;
        } else return false;
    }

    // getters
    public boolean isCasted(UUID uuid) {
        return castedRods.contains(uuid);
    }
    public boolean isUsed(UUID uuid) {
        return usedItems.contains(uuid);
    }

    // full
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getCastedRods() {
        return Set.copyOf(castedRods);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getUsedItems() {
        return Set.copyOf(usedItems);
    }
}
