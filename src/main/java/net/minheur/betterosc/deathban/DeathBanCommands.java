package net.minheur.betterosc.deathban;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minheur.betterosc.CommandRegister;

import java.util.UUID;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class DeathBanCommands {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {

            LiteralCommandNode<ServerCommandSource> main = dispatcher.register(literal("deathBan").requires(CommandRegister::isOpped));

            main.addChild(literal("unban").then(argument("player", StringArgumentType.word())
                    .suggests((context, builder) -> {
                        MinecraftServer server = context.getChild().getSource().getServer();
                        DeathBannedState state = DeathBannedState.get(server);
                        for (DeathBannedState.BanEntry entry : state.getDeathBanned())
                            builder.suggest(entry.lastSeenName());
                        return builder.buildFuture();
                    })
                    .executes(source -> {
                        MinecraftServer server = source.getSource().getServer();
                        DeathBannedState state = DeathBannedState.get(server);
                        String targetedPlayerName = StringArgumentType.getString(source, "player");
                        // get actual target
                        UUID target = null;
                        for (DeathBannedState.BanEntry entry : state.getDeathBanned())
                            if (entry.lastSeenName().equals(targetedPlayerName)) {
                                target = entry.uuid();
                                break;
                            }
                        // check target
                        if (target == null) {
                            source.getSource().sendError(Text.literal("No players with this username is currently banned."));
                            return 0;
                        }
                        // unban
                        state.unban(target);
                        source.getSource().sendFeedback(() -> Text.literal("Successfully unbanned " + targetedPlayerName + " !"), true);
                        return 1;
            })).build());
            main.addChild(literal("unbanAll").executes(source -> {
                MinecraftServer server = source.getSource().getServer();
                DeathBannedState state = DeathBannedState.get(server);
                int amount = state.getDeathBanned().size();
                for (DeathBannedState.BanEntry entry : state.getDeathBanned()) // .getDeathBanned() is a copy
                    state.unban(entry.uuid()); // we can modify original without bugging the thing out
                source.getSource().sendFeedback(() -> Text.literal("Unbanned " + amount + " players !"), true);
                return 1;
            }).build());

            main.addChild(literal("tag").then(argument("player", EntityArgumentType.player())
                    .executes(source -> {
                        MinecraftServer server = source.getSource().getServer();
                        DeathBannedState state = DeathBannedState.get(server);
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(source, "player");
                        if (!state.tag(target.getUuid())) {
                            source.getSource().sendError(Text.literal("This player is already tagged !"));
                            return 0;
                        } else {
                            source.getSource().sendFeedback(() -> Text.literal("Successfully tagged " + target.getUuid() + " !"), true);
                            return 1;
                        }
                    })).build());
            main.addChild(literal("untag").then(argument("player", EntityArgumentType.player())
                    .executes(source -> {
                        MinecraftServer server = source.getSource().getServer();
                        DeathBannedState state = DeathBannedState.get(server);
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(source, "player");
                        if (!state.untag(target.getUuid())) {
                            source.getSource().sendError(Text.literal("This player is not tagged !"));
                            return 0;
                        } else {
                            source.getSource().sendFeedback(() -> Text.literal("Successfully untagged " + target.getUuid() + " !"), true);
                            return 1;
                        }
                    })).build());
        });
    }

}
