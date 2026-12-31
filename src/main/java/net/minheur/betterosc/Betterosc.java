package net.minheur.betterosc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.GameMode;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.rule.GameRules;
import net.minheur.betterosc.config.BetterOscConfig;
import net.minheur.betterosc.config.DeathBanConfig;
import net.minheur.betterosc.deathban.DeathBanCommands;
import net.minheur.betterosc.deathban.DeathBanType;
import net.minheur.betterosc.deathban.DeathBannedState;
import net.minheur.betterosc.mafia.MafiaCommands;
import net.minheur.betterosc.mafia.MafiaPlayersState;
import net.minheur.betterosc.plugin.DefaultRecipesHandler;
import net.minheur.betterosc.plugin.CommandCrafterPlugin;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Betterosc implements ModInitializer {

    public static final String MODID = "betterosc";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public static final AtomicBoolean isCommandCrafterModPresent = new AtomicBoolean(false);

    @Override
    public void onInitialize() {
        BetterOscConfig.init();
        DeathBanConfig.init();

        if (FabricLoader.getInstance().isModLoaded("craftbycommands")) isCommandCrafterModPresent.set(true);

        if (isCommandCrafterModPresent.get()) {
            DefaultRecipesHandler.checkAndCreate();
            new CommandCrafterPlugin();
        }

        ExecutorHandler.registerUsage();
        DeathBanCommands.register();

        CommandRegister.register();
        MafiaCommands.register();

        // immediate respawn enforce gamerule
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!DeathBanConfig.enable.get()) return; // check enabled
            LoggerFactory.getLogger("betterosc/deathban").warn("Immediate respawn was off with DeathBan enabled !");
            LoggerFactory.getLogger("betterosc/deathban").warn("Enabled immediate respawn.");
            server.getOverworld().getGameRules()
                    .setValue(GameRules.DO_IMMEDIATE_RESPAWN, true, server);
        });
        // kick dead players
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return; // player check
            if (!DeathBanConfig.enable.get()) return; // DeathBan check
            // playsound
            if (DeathBanConfig.playDeathSound.get())
                player.getEntityWorld().syncGlobalEvent(
                        WorldEvents.WITHER_SPAWNS,
                        player.getBlockPos(),
                        0
                );
            // ban
            MinecraftServer server = player.getEntityWorld().getServer();
            UUID uuid = player.getUuid();
            if (server != null) {
                DeathBannedState state = DeathBannedState.get(server);
                state.addBanned(uuid, player.getStringifiedName());

                // if mafia & not immune : remove (no double kill)
                MafiaPlayersState mafiaState = MafiaPlayersState.get(server);
                if (mafiaState.isMafiaPlayer(uuid) && !mafiaState.isImmune(uuid) && // is mafia & not immune
                        // if leaders immune, check not leader
                        !(BetterOscConfig.immuneMafiaLeaders.get() && mafiaState.isMafiaLeader(uuid))) {
                    // remove leader
                    if (mafiaState.isMafiaLeader(uuid)) mafiaState.removeMafiaLeader(uuid);
                    // remove mafia
                    mafiaState.removeMafiaPlayer(uuid);
                }
            }
            // kick
            player.networkHandler.disconnect(Text.literal("You died with DeathBan enabled.\n" +
                    "You might be able to re-log, depending on your status."));
        });

        // reg welcome message
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!BetterOscConfig.displayWelcomeMessage.get()
                    || (!server.isSingleplayer() && !server.getPlayerManager().isOperator(handler.player.getPlayerConfigEntry())))
                return; // no message
            // else send message depending on installed mods:
            ServerPlayerEntity player = handler.player;
            server.execute(() -> {
                player.sendMessage(Text.literal("Thank you for using BetterOSC !"));
                player.sendMessage(Text.literal("You can join our discord here !")
                                .formatted(Formatting.BLUE)
                        .styled(style -> style.withClickEvent(new ClickEvent.OpenUrl(
                                URI.create("https://discord.gg/Hvr5Pa22NW")
                        )).withUnderline(true)));
                player.sendMessage(Text.literal("You can disable this message in the config."));
                if (!(FabricLoader.getInstance().isModLoaded("craftbycommands")
                        || FabricLoader.getInstance().isModLoaded("itemtanks"))) {
                    player.sendMessage(Text.literal("The BetterOSC team recommends installing these mods (integrated for a better gameplay):"));
                    if (!FabricLoader.getInstance().isModLoaded("craftbycommands"))
                        player.sendMessage(Text.literal("- CraftByCommands (or CommandCrafter) by minheur2000"));
                    if (!FabricLoader.getInstance().isModLoaded("itemtanks"))
                        player.sendMessage(Text.literal("- ItemTanks by minheur2000"));
                }
            });
        });
        // death ban spectator check
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            UUID targetUUID = handler.getPlayer().getUuid();
            DeathBannedState state = DeathBannedState.get(server);
            if (!state.isBanned(targetUUID)) return; // not banned
            // banned and singleplayer : spec because kick would crash
            if (server.isSingleplayer()) {
                handler.getPlayer().changeGameMode(GameMode.SPECTATOR);
                handler.getPlayer().sendMessage(Text.literal("You died and are now in spectator!"));
                return;
            }
            // get ban type
            DeathBanType banType;
            if (server.getPlayerManager().isOperator(handler.getPlayer().getPlayerConfigEntry()))
                banType = DeathBanConfig.opBanType.get();
            else if (state.isTagged(targetUUID)) banType = DeathBanConfig.taggedBanType.get();
            else banType = DeathBanConfig.basicBanType.get();
            // check we are in spectator
            if (banType != DeathBanType.SPECTATOR) return;
            // put in spectator
            handler.getPlayer().changeGameMode(GameMode.SPECTATOR);
            handler.getPlayer().sendMessage(Text.literal("You died and are now in spectator!"));
        });
    }

    public static void breakOrbitalCallItem(@NonNull ServerPlayerEntity player, Hand hand, @NonNull ItemStack stack) {
        player.sendEquipmentBreakStatus(stack.getItem(), hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        if (hand == Hand.MAIN_HAND) {
            player.getInventory().setStack(player.getInventory().getSlotWithStack(stack), ItemStack.EMPTY);
        } else {
            player.getInventory().setStack(player.getInventory().size() - 1, ItemStack.EMPTY);
        }

    }

    public static final Codec<LocalDateTime> LOCAL_DATE_TIME_CODEC =
            Codec.STRING.comapFlatMap(value -> {
                        try {
                            return DataResult.success(
                                    LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                            );
                        } catch (DateTimeParseException e) {
                            return DataResult.error(() -> "Invalid date/time: " + value);
                        }
                    }, value -> value.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            );
}
