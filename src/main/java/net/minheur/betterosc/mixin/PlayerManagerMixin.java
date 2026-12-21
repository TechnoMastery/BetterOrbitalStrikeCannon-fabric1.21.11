package net.minheur.betterosc.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerConfigEntry;
import net.minecraft.server.PlayerManager;
import net.minecraft.text.Text;
import net.minheur.betterosc.config.DeathBanConfig;
import net.minheur.betterosc.deathban.DeathBanType;
import net.minheur.betterosc.deathban.DeathBannedState;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.SocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Mixin(PlayerManager.class)
public abstract class PlayerManagerMixin {

    @Inject(
            method = "checkCanJoin",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerManager;getMaxPlayerCount()I"
            ),
            cancellable = true
    )
    private void betterosc$checkDeathBanned(
            SocketAddress address,
            @NonNull PlayerConfigEntry configEntry,
            CallbackInfoReturnable<Text> ci
    ) {
        UUID targetUUID = configEntry.id();
        PlayerManager manager = (PlayerManager) (Object) this;
        MinecraftServer server = manager.getServer();
        DeathBannedState state = DeathBannedState.get(server);
        if (server.isSingleplayer()) return; // cannot kick - otherwise crash
        // not deathbanned
        if (!state.isBanned(targetUUID)) return;
        // deathbanned : check opped / tagged / etc
        DeathBanType banType;
        long duration;
        if (manager.isOperator(configEntry)) {
            banType = DeathBanConfig.opBanType.get();
            duration = DeathBanConfig.opBanDuration.get();
        } else if (state.isTagged(targetUUID)) {
            banType = DeathBanConfig.taggedBanType.get();
            duration = DeathBanConfig.taggedBanDuration.get();
        } else {
            banType = DeathBanConfig.basicBanType.get();
            duration = DeathBanConfig.basicBanDuration.get();
        }
        // apply
        switch (banType) {
            case BAN -> ci.setReturnValue(Text.literal("You died and are now banned."));
            case DURATION -> {
                LocalDateTime bannedAt = state.getBannedAt(targetUUID);
                assert bannedAt != null;
                LocalDateTime unbanTime = bannedAt.plusSeconds(duration);
                if (unbanTime.isBefore(LocalDateTime.now())) {
                    // unban
                    state.unban(targetUUID);
                    return; // let player log in
                }
                ci.setReturnValue(Text.literal("You died and are now banned.")
                        .append(Text.literal("You will get unbanned the "))
                        .append(Text.literal(unbanTime.format(DateTimeFormatter.ofPattern("dd MM yyyy 'at' HH:mm")))));
            }
            case IGNORE -> state.unban(targetUUID); // if you should ignore banned, unban
        } // other is SPECTATOR : we pass here
    }

}
