package net.minheur.betterosc.mixin;

import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minheur.betterosc.mafia.MafiaPlayersState;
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

        // check if already dead
        if (state.shallDie(uuid)) {
            if (!player.isAlive()) return; // still cannot die...
            player.damage(serverWorld, serverWorld.getDamageSources().outOfWorld(), 10000f); // kill
            state.unflagDeath(uuid); // mark as can live
            return; // pass everything else - we know it isn't affected this round
        }

        // check if mafia
        if (!state.isMafiaPlayer(uuid)) return;
        // check invis status
        if (player.hasStatusEffect(StatusEffects.INVISIBILITY)) return;
        // mafia player + no invis : kill
        player.requestTeleport(player.getX(), -70, player.getZ());
        // remove from mafia (not tp loop, already doomed)
        if (state.isMafiaLeader(uuid)) state.removeMafiaLeader(uuid); // check leader
        state.removeMafiaPlayer(uuid);
        // kill him a second later
        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                server.execute(() -> {
                    if (player.isAlive())
                        player.damage(serverWorld, serverWorld.getDamageSources().outOfWorld(), 10000f);
                    else state.flagDeath(uuid);
                });
            }
        }, 1000);
    }
}
