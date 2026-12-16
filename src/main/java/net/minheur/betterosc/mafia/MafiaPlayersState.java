package net.minheur.betterosc.mafia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class MafiaPlayersState extends PersistentState {
    private static final String DATA_ID = "betterosc_mafia_players";

    // DATA
    private final Set<UUID> mafiaLeaders;
    private final Set<Invite> invites;
    private final Set<UUID> mafiaPlayers;
    private final Set<UUID> shallDie;
    private final Set<UUID> immune;

    private static final Codec<MafiaPlayersState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("mafia_leaders")
                            .forGetter(state -> state.mafiaLeaders),
                    Invite.CODEC.listOf().<Set<Invite>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("invites")
                            .forGetter(state -> state.invites),
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("mafia_players")
                            .forGetter(state -> state.mafiaPlayers),
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("shall_die")
                            .forGetter(state -> state.shallDie),
                    Uuids.CODEC.listOf().<Set<UUID>>xmap(HashSet::new, ArrayList::new)
                            .fieldOf("immune")
                            .forGetter(state -> state.immune)
            ).apply(instance, MafiaPlayersState::new));

    private static final PersistentStateType<MafiaPlayersState> TYPE =
            new PersistentStateType<>(DATA_ID, MafiaPlayersState::new, CODEC, null);

    public MafiaPlayersState() {
        this(new HashSet<>(), new HashSet<>(), new HashSet<>(),  new HashSet<>(), new HashSet<>());
    }
    public MafiaPlayersState(Set<UUID> mafiaLeaders, Set<Invite> invites, Set<UUID> mafiaPlayers, Set<UUID> shallDie, Set<UUID> immune) {
        this.mafiaLeaders = new HashSet<>(mafiaLeaders);
        this.invites = new HashSet<>(invites);
        this.mafiaPlayers = new HashSet<>(mafiaPlayers);
        this.shallDie = new HashSet<>(shallDie);
        this.immune = new HashSet<>(immune);
    }

    public static MafiaPlayersState get(@NonNull MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) throw new IllegalStateException("Overworld unavailable");
        return overworld.getPersistentStateManager().getOrCreate(TYPE);
    }

    // modifiers
    public boolean addMafiaPlayer(UUID uuid) {
        if (!mafiaPlayers.contains(uuid)) {
            mafiaPlayers.add(uuid);
            markDirty();
            return true;
        } else return false;
    }
    public ChangeResult removeMafiaPlayer(UUID uuid) {
        if (mafiaLeaders.contains(uuid)) return ChangeResult.LEADER;
        if (mafiaPlayers.remove(uuid)) {
            markDirty();
            return ChangeResult.SUCCESS;
        } else return ChangeResult.ALREADY;
    }
    public boolean isMafiaPlayer(UUID uuid) {
        return mafiaPlayers.contains(uuid);
    }

    public ChangeResult addMafiaLeader(UUID uuid) {
        if (!mafiaPlayers.contains(uuid)) return ChangeResult.NOT_MAFIA;
        if (!mafiaLeaders.contains(uuid)) {
            mafiaLeaders.add(uuid);
            markDirty();
            return ChangeResult.SUCCESS;
        } else return ChangeResult.ALREADY;
    }
    public boolean removeMafiaLeader(UUID uuid) {
        if (mafiaLeaders.remove(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean isMafiaLeader(UUID uuid) {
        return mafiaLeaders.contains(uuid);
    }

    public boolean isInvited(UUID player) {
        for (Invite invite : invites) if (invite.invited.equals(player)) return true;
        return false;
    }
    public ChangeResult addInvite(UUID invited, UUID inviter) {
        if (mafiaPlayers.contains(invited)) return ChangeResult.ALREADY;
        if (isInvited(invited)) return ChangeResult.INVITED;
        invites.add(new Invite(invited, inviter));
        markDirty();
        return ChangeResult.SUCCESS;
    }
    public boolean removeInvite(UUID invited) {
        for (Invite invite : invites) if (invite.invited.equals(invited)) {
            invites.remove(invite);
            markDirty();
            return true;
        }
        return false;
    }
    public @Nullable UUID getInviter(UUID invited) {
        for (Invite i : invites) if (i.invited.equals(invited)) return i.inviter;
        return null;
    }

    public boolean flagDeath(UUID uuid) {
        if (shallDie.add(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean unflagDeath(UUID uuid) {
        if (shallDie.remove(uuid)) {
            markDirty();
            return true;
        } else return false;
    }
    public boolean shallDie(UUID uuid) {
        return shallDie.contains(uuid);
    }

    public ChangeResult immune(UUID uuid) {
        if (!mafiaPlayers.contains(uuid)) return ChangeResult.NOT_MAFIA;
        if (BetterOscConfig.immuneMafiaLeaders.get() && mafiaLeaders.contains(uuid)) return ChangeResult.LEADER;
        if (immune.add(uuid)) {
            markDirty();
            return ChangeResult.SUCCESS;
        } else return ChangeResult.ALREADY;
    }
    public ChangeResult unimmune(UUID uuid) {
        if (!mafiaPlayers.contains(uuid)) return ChangeResult.NOT_MAFIA;
        if (immune.remove(uuid)) {
            markDirty();
            return ChangeResult.SUCCESS;
        } else return ChangeResult.ALREADY;
    }
    public boolean isImmune(UUID uuid) {
        return immune.contains(uuid);
    }

    // full getters
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getMafiaPlayers() {
        return Set.copyOf(mafiaPlayers);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<Invite> getInvites() {
        return Set.copyOf(invites);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getLeaders() {
        return Set.copyOf(mafiaLeaders);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable Set<UUID> getImmune() {
        return Set.copyOf(immune);
    }

    public enum ChangeResult {
        SUCCESS,
        NOT_MAFIA,
        ALREADY,
        LEADER,
        INVITED
    }

    public record Invite(UUID invited, UUID inviter) {
        public static final Codec<Invite> CODEC =
                RecordCodecBuilder.create(instance -> instance.group(
                        Uuids.CODEC.fieldOf("invited").forGetter(Invite::invited),
                        Uuids.CODEC.fieldOf("inviter").forGetter(Invite::inviter)
                ).apply(instance, Invite::new));
    }

}
