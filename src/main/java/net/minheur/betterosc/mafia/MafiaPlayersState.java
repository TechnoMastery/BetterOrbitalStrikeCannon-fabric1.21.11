package net.minheur.betterosc.mafia;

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
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MafiaPlayersState extends PersistentState {
    private static final String DATA_ID = "betterosc_mafia_players";

    // DATA
    private final List<UUID> mafiaLeaders;
    private final List<Invite> invites;
    private final List<UUID> mafiaPlayers;

    private static final Codec<MafiaPlayersState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.list(Uuids.CODEC)
                            .fieldOf("mafia_leaders")
                            .forGetter(state -> state.mafiaLeaders),
                    Codec.list(Invite.CODEC)
                            .fieldOf("invites")
                            .forGetter(state -> state.invites),
                    Codec.list(Uuids.CODEC)
                            .fieldOf("mafia_players")
                            .forGetter(state -> state.mafiaPlayers)
            ).apply(instance, MafiaPlayersState::new));

    private static final PersistentStateType<MafiaPlayersState> TYPE =
            new PersistentStateType<>(DATA_ID, MafiaPlayersState::new, CODEC, null);

    public MafiaPlayersState() {
        this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }
    public MafiaPlayersState(List<UUID> mafiaLeaders, List<Invite> invites, List<UUID> mafiaPlayers) {
        this.mafiaLeaders = new ArrayList<>(mafiaLeaders);
        this.invites = new ArrayList<>(invites);
        this.mafiaPlayers = new ArrayList<>(mafiaPlayers);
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

    // full getters
    @Contract(pure = true)
    public @NonNull @Unmodifiable List<UUID> getMafiaPlayers() {
        return List.copyOf(mafiaPlayers);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable List<Invite> getInvites() {
        return List.copyOf(invites);
    }
    @Contract(pure = true)
    public @NonNull @Unmodifiable List<UUID> getLeaders() {
        return List.copyOf(mafiaLeaders);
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
