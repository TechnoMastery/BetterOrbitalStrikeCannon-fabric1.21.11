package net.minheur.betterosc.mixin;

import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minheur.betterosc.config.BetterOscConfig;
import net.minheur.betterosc.deathban.DeathBannedState;
import net.minheur.betterosc.mafia.MafiaPlayersState;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void betterosc$invisMafiaCheck(CallbackInfo ci) {
        // defs and gets
        PlayerEntity player = (PlayerEntity) (Object) this;
        UUID uuid = player.getUuid();
        World world = player.getEntityWorld();
        // if client : pass
        if (world.isClient()) return;
        ServerWorld serverWorld = (ServerWorld) world;
        MinecraftServer server = world.getServer();
        if (server == null) return;
        MafiaPlayersState state = MafiaPlayersState.get(server);
        DeathBannedState bannedState = DeathBannedState.get(server);

        // check if already dead
        if (state.shallDie(uuid)) {
            if (!player.isAlive()) return; // still cannot die...
            if (!player.damage(serverWorld, serverWorld.getDamageSources().outOfWorld(), 10000f)) // kill
                return; // if damage could not be applied, skip until so this repeats till can die
            state.unflagDeath(uuid); // mark as can live
            return; // pass everything else - we know it isn't affected this round
        }

        // check if mafia
        if (!state.isMafiaPlayer(uuid)) return;
        // check invis status
        if (player.hasStatusEffect(StatusEffects.INVISIBILITY)) return;
        // check if immune
        if (BetterOscConfig.immuneMafiaLeaders.get() && state.isMafiaLeader(uuid)) return;
        if (state.isImmune(uuid)) return;
        // mafia player + no invis
        // remove from mafia (not tp loop, already doomed)
        if (state.isMafiaLeader(uuid)) state.removeMafiaLeader(uuid); // check leader
        state.removeMafiaPlayer(uuid);
        // kill
        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                ServerPlayerEntity current = server.getPlayerManager().getPlayer(uuid);
                if (current == null || current != player) {
                    if (bannedState.isBanned(uuid)) return;
                    state.flagDeath(uuid);
                    return;
                }
                server.execute(() -> player.requestTeleport(player.getX(), -70, player.getZ()));
            }
        }, 5000);
        // kill him a second later
        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                server.execute(() -> {
                    if (state.shallDie(uuid)) return; // already logged out
                    ServerPlayerEntity current = server.getPlayerManager().getPlayer(uuid);
                    if (current == null || current != player) {
                        if (!bannedState.isBanned(uuid))
                            state.flagDeath(uuid);
                    }
                    else if (player.isAlive()) player.damage(serverWorld, serverWorld.getDamageSources().outOfWorld(), 10000f);
                    else if (!bannedState.isBanned(uuid)) state.flagDeath(uuid);
                });
            }
        }, 7000);
    }
}
