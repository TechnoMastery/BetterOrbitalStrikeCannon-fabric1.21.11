package net.minheur.betterosc.mafia;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minheur.betterosc.CommandRegister;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class MafiaCommands {
    private static LiteralArgumentBuilder<ServerCommandSource> inviteCommand;
    private static LiteralArgumentBuilder<ServerCommandSource> removeInviteCommand;

    private static LiteralArgumentBuilder<ServerCommandSource> markLeader;
    private static LiteralArgumentBuilder<ServerCommandSource> unmarkLeader;

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {

            LiteralCommandNode<ServerCommandSource> main = dispatcher.register(literal("invisMafia"));
            LiteralCommandNode<ServerCommandSource> admin = literal("admin").requires(CommandRegister::isOpped).build();
            LiteralCommandNode<ServerCommandSource> leader = literal("leader").requires(MafiaCommands::isLeader).build();
            main.addChild(admin);
            main.addChild(leader);

            defInvites();
            defLeaders();

            registerGlobal(main);
            registerLeader(leader);
            registerAdmin(admin);
        });
    }

    private static void defInvites() {
        inviteCommand = literal("invite").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            MafiaPlayersState state = MafiaPlayersState.get(server);
            assert source.getSource().getEntity() != null;
            UUID inviter = source.getSource().getEntity().getUuid();
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            int passed = 0, member = 0, invited = 0;
            for (ServerPlayerEntity target : targets) {
                if (state.isMafiaPlayer(target.getUuid())) { member++; continue; }
                if (state.isInvited(target.getUuid())) { invited++; continue; }
                state.addInvite(target.getUuid(), inviter);
                target.sendMessage(Text.literal("You were invited to the Invis Mafia. Do /invisMafia accept or /invisMafia decline"));
                passed++;
            }
            final int finalPassed = passed, finalMembers = member, finalInvited = invited;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players invited to the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(", "))
                            .append(Text.literal(finalMembers + " players already in the Mafia").formatted(Formatting.RED))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalInvited + " players already invited to the Mafia.").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        }));
        removeInviteCommand = literal("removeInvite").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            MafiaPlayersState state = MafiaPlayersState.get(server);
            assert source.getSource().getEntity() != null;
            UUID player = source.getSource().getEntity().getUuid();
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            int passed = 0, failed = 0;
            for (ServerPlayerEntity target : targets) {
                UUID inviter = state.getInviter(target.getUuid());
                if (inviter == null || !inviter.equals(player)) { failed++; continue; }
                state.removeInvite(target.getUuid());
                passed++;
            }
            final int finalPassed = passed, finalFailed = failed;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " invites removed").formatted(Formatting.GREEN))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalFailed + " players were not invited by you.").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        }));
    }
    private static void defLeaders() {
        markLeader = literal("markLeader").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            MafiaPlayersState state = MafiaPlayersState.get(server);
            int passed = 0, already = 0, notMafia = 0;
            for (ServerPlayerEntity target : targets) switch (state.addMafiaLeader(target.getUuid())) {
                case SUCCESS -> passed++;
                case ALREADY -> already++;
                case NOT_MAFIA -> notMafia++;
            }
            final int finalPassed = passed, finalAlready = already, finalNotMafia = notMafia;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players marked as leader of the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(", "))
                            .append(Text.literal(finalAlready + " players were already leaders of the Mafia").formatted(Formatting.RED))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalNotMafia + " players were not in the Mafia (cannot add).").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        }));
        unmarkLeader = literal("unmarkLeader").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            MafiaPlayersState state = MafiaPlayersState.get(server);
            int passed = 0, failed = 0;
            for (ServerPlayerEntity target : targets) if (state.removeMafiaLeader(target.getUuid())) passed++; else failed++;
            final int finalPassed = passed, finalFailed = failed;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players unmarked as leaders of the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalFailed + " players were not leaders of the Mafia.").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        }));
    }

    private static void registerGlobal(@NonNull LiteralCommandNode<ServerCommandSource> main) {
        main.addChild(literal("accept").executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            ServerPlayerEntity player = source.getSource().getPlayer();
            assert player != null;
            MafiaPlayersState state = MafiaPlayersState.get(server);
            if (state.isMafiaPlayer(player.getUuid())) {
                source.getSource().sendError(Text.literal("You already are in the Invis Mafia."));
                return 0;
            }
            if (!state.isInvited(player.getUuid())) {
                source.getSource().sendError(Text.literal("You are not invited to the Invis Mafia."));
                return 0;
            }
            state.removeInvite(player.getUuid());
            state.addMafiaPlayer(player.getUuid());
            player.addStatusEffect(MafiaInvisHandler.getStartupInvisEffect());
            source.getSource().sendFeedback(() -> Text.literal("You joined the Invis Mafia. Here is 15min of free invis."), true);
            return 1;
        }).build());
        main.addChild(literal("decline").executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            ServerPlayerEntity player = source.getSource().getPlayer();
            assert player != null;
            MafiaPlayersState state = MafiaPlayersState.get(server);
            state.removeInvite(player.getUuid());
            source.getSource().sendFeedback(() -> Text.literal("Declined any incoming invites from the Mafia."), false);
            return 1;
        }).build());
    }
    private static void registerLeader(@NonNull LiteralCommandNode<ServerCommandSource> leaderNode) {
        // invites
        leaderNode.addChild(inviteCommand.build());
        leaderNode.addChild(removeInviteCommand.build());
        // leaders
        if (BetterOscConfig.mafiaLeadersTagLeaders.get()) {
            leaderNode.addChild(markLeader.build());
            leaderNode.addChild(unmarkLeader.build());
        }
    }
    private static void registerAdmin(@NonNull LiteralCommandNode<ServerCommandSource> adminNode) {
        // add / remove mafia players
        adminNode.addChild(literal("add").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            MafiaPlayersState state = MafiaPlayersState.get(server);
            int passed = 0, failed = 0;
            for (ServerPlayerEntity target : targets) if (state.addMafiaPlayer(target.getUuid())) {
                target.sendMessage(Text.literal("You have been added to the Invis Mafia. Here is 15 mins of free invis."));
                target.addStatusEffect(MafiaInvisHandler.getStartupInvisEffect());
                passed++;
            } else failed++;
            final int finalPassed = passed, finalFailed = failed;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players added to the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalFailed + " players already in the Mafia.").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        })).build());
        adminNode.addChild(literal("remove").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            MafiaPlayersState state = MafiaPlayersState.get(server);
            int passed = 0, already = 0, leaders = 0;
            for (ServerPlayerEntity target : targets) switch (state.removeMafiaPlayer(target.getUuid())) {
                case SUCCESS -> passed++;
                case ALREADY -> already++;
                case LEADER -> leaders++;
            }
            final int finalPassed = passed, finalAlready = already, finalLeaders = leaders;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players removed from the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(", "))
                            .append(Text.literal(finalAlready + " players not in the Mafia").formatted(Formatting.RED))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalLeaders + " leaders of the Mafia (cannot remove).").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        })).build());
        // add / remove leaders
        adminNode.addChild(markLeader.build());
        adminNode.addChild(unmarkLeader.build());
        // invites
        adminNode.addChild(inviteCommand.build());
        adminNode.addChild(removeInviteCommand.build());
        // immune
        adminNode.addChild(literal("immune").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            MafiaPlayersState state = MafiaPlayersState.get(server);
            int passed = 0, failed = 0;
            for (ServerPlayerEntity target : targets) {
                MafiaPlayersState.ChangeResult result = state.immune(target.getUuid());
                if (result == MafiaPlayersState.ChangeResult.SUCCESS) {
                    target.sendMessage(Text.literal("You are immune in the Invis Mafia."));
                    passed++;
                } else failed++;
            }
            final int finalPassed = passed, finalFailed = failed;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players now immune in the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalFailed + " players could not be marked immune in the Mafia.").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        })).build());
        adminNode.addChild(literal("unimmune").then(argument("players", EntityArgumentType.players()).executes(source -> {
            MinecraftServer server = getServer(source);
            if (server == null) return 0;
            Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(source, "players");
            MafiaPlayersState state = MafiaPlayersState.get(server);
            int passed = 0, failed = 0;
            for (ServerPlayerEntity target : targets) if (state.unimmune(target.getUuid()) == MafiaPlayersState.ChangeResult.SUCCESS) {
                target.sendMessage(Text.literal("You are not immune in the Invis Mafia anymore."));
                passed++;
            } else failed++;
            final int finalPassed = passed, finalFailed = failed;
            source.getSource().sendFeedback(() -> Text.literal("Operation completed ! ")
                            .append(Text.literal(finalPassed + " players removed as immune in from the Mafia").formatted(Formatting.GREEN))
                            .append(Text.literal(" and "))
                            .append(Text.literal(finalFailed + " platers could not be unmarked.").formatted(Formatting.RED)),
                    passed > 0);
            return 1;
        })).build());
    }

    private static boolean isLeader(@NonNull ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        MafiaPlayersState state = MafiaPlayersState.get(server);
        return state.isMafiaLeader(player.getUuid());
    }
    private static @Nullable MinecraftServer getServer(@NonNull CommandContext<ServerCommandSource> source) {
        if (!(source.getSource().getEntity() instanceof ServerPlayerEntity player)) return null;
        return player.getEntityWorld().getServer();
    }
}
