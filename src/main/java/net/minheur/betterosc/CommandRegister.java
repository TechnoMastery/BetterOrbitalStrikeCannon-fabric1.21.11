package net.minheur.betterosc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.Vec2ArgumentType;
import net.minecraft.command.argument.Vec3ArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minheur.betterosc.config.BetterOscConfig;
import net.minheur.betterosc.executors.*;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class CommandRegister {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {

            LiteralCommandNode<ServerCommandSource> main = dispatcher.register(literal("orbitalCannon").requires(CommandRegister::isOpped));
            LiteralCommandNode<ServerCommandSource> spawn = literal("spawn").build();
            LiteralCommandNode<ServerCommandSource> give = literal("give").build();
            main.addChild(spawn);
            main.addChild(give);

            regGive(give);
            regSpawn(spawn);

            dispatcher.register(literal("show").executes(source -> {
                if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;

                ItemStack stack = user.getMainHandStack();
                if (stack.isEmpty()) {
                    source.getSource().sendError(Text.literal("Please hold something in your main hand!"));
                    return 0;
                }

                Text toBroadcast = Text.empty().append(user.getName()).append(" displays ")
                                .append(stack.toHoverableText());
                source.getSource().getServer().getPlayerManager().broadcast(toBroadcast, false);
                return 1;
            }));
        });
    }

    private static void regGive(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(argument("payload", StringArgumentType.word())
                .suggests(ExecutorHandler.getPayloadSuggestions())
                .executes(source -> handleGive(source, false, false))
                .then(argument("amount", IntegerArgumentType.integer())
                        .executes(source -> handleGive(source, true, false))
                        .then(argument("extra", StringArgumentType.greedyString())
                                .executes(source -> handleGive(source, true, true)))
                ).build());

        /*
        buildGiveInstaCart(giveNode);
        buildGiveDarkness(giveNode);
        buildGiveRailgun(giveNode);
        buildGiveWither(giveNode);
        buildGiveNuke(giveNode);
        buildGiveStab(giveNode);
        buildGiveTotem(giveNode);
        buildGiveStasis(giveNode);
        buildGiveWolf(giveNode);
        buildGiveCrashPig(giveNode);
        buildGiveConcentrated(giveNode);
        */
    }
    private static void regSpawn(LiteralCommandNode<ServerCommandSource> spawnNode) {
        buildSpawnDarkness(spawnNode);
        buildSpawnRailgun(spawnNode);
        buildSpawnWither(spawnNode);
        buildSpawnNuke(spawnNode);
        buildSpawnStab(spawnNode);
        buildSpawnWolves(spawnNode);
        buildSpawnCrashPig(spawnNode);
    }

    private static int handleGive(@NonNull CommandContext<ServerCommandSource> source, boolean hasAmount, boolean hasExtra) {
        if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
        String type = StringArgumentType.getString(source, "payload");
        if (!ExecutorHandler.PAYLOAD_TYPES.contains(type)) {
            source.getSource().sendError(Text.literal("Could not find type " + type));
            return 0;
        }
        int amount = hasAmount ? intTo1(source, "amount") : 1;
        String extraStr = hasExtra ? StringArgumentType.getString(source, "extra") : "{}";
        JsonObject extra;
        try {
            extra = JsonParser.parseString(extraStr).getAsJsonObject();
        } catch (JsonSyntaxException e) {
            source.getSource().sendError(Text.literal("Could not parse extra data"));
            source.getSource().sendError(Text.literal("Defaulting"));
            extra = new JsonObject();
        }

        ExecutorHandler.give(user, type, amount, extra);
        source.getSource().sendFeedback(() -> Text.empty()
                        .append(Text.literal("Gave you ").formatted(Formatting.RED))
                        .append(Text.literal(String.valueOf(amount)).formatted(Formatting.RED, Formatting.UNDERLINE))
                        .append(Text.literal(" " + type + " !").formatted(Formatting.RED)),
                true
        );
        return 1;
    }

    // ---

    private static void buildSpawnDarkness(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("darkness").executes(source -> { // DARKNESS
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            int duration = BetterOscConfig.darknessDuration.get();
            int radius = BetterOscConfig.darknessRadius.get();
            Darkness.applyDarkness(user, radius, duration);
            source.getSource().sendFeedback(() -> Text.literal("Darkness applied for " + duration + " in " + radius + " blocks.").formatted(Formatting.DARK_GRAY), true);
            return 1;
        }).then(argument("duration", IntegerArgumentType.integer()).executes(source -> { // DARKNESS - duration
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            int radius = BetterOscConfig.darknessRadius.get();
            Darkness.applyDarkness(user, radius, intTo1(source, "duration"));
            source.getSource().sendFeedback(() -> Text.literal("Darkness applied for " + intTo1(source, "duration") + "s in " + radius + " blocks.").formatted(Formatting.DARK_GRAY), true);
            return 1;
        }).then(argument("radius", IntegerArgumentType.integer()).executes(source -> { // DARKNESS - duration & radius
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            Darkness.applyDarkness(user, intTo1(source, "radius"), intTo1(source, "duration"));
            source.getSource().sendFeedback(() -> Text.literal("Darkness applied for " + intTo1(source, "duration") + "s in " + intTo1(source, "radius") + " blocks.").formatted(Formatting.DARK_GRAY), true);
            return 1;
        }))).build());
    }
    private static void buildSpawnRailgun(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("railgun").then(literal("straight").executes(source -> { // RAILGUN
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            Railgun.fireStraight(user, user.getEyePos(), user.getRotationVec(1.0f), BetterOscConfig.railgunSpreadRadius.get(), BetterOscConfig.railgunStraightAmount.get());
            source.getSource().sendFeedback(() -> Text.literal("Railgun incoming...").formatted(Formatting.YELLOW), true);
            return 1;
        }).then(argument("radius", DoubleArgumentType.doubleArg()).executes(source -> { // RAILGUN - spread radius
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            Railgun.fireStraight(user, user.getEyePos(), user.getRotationVec(1.0f), DoubleArgumentType.getDouble(source, "radius"), BetterOscConfig.railgunStraightAmount.get());
            source.getSource().sendFeedback(() -> Text.literal("Railgun incoming...").formatted(Formatting.YELLOW), true);
            return 1;
        }))).build());
    }
    private static void buildSpawnWither(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("wither").executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            XYZWorldData target = XYZWorldData.mk(user);
            BlueSkull.spawn(source.getSource().getWorld(), target.x, target.z, BetterOscConfig.witherSkullAmount.get(), BetterOscConfig.witherMaximumAngle.get());
            messageSpawn(source, Formatting.DARK_BLUE, target, "Skull Nuke");
            return 1;
        }).build());
    }
    private static void buildSpawnNuke(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("nuke").executes(source -> { // NUKE
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            XYZWorldData target = XYZWorldData.mk(user);
            Nuke.spawn(source.getSource().getWorld(), target.x, target.z, BetterOscConfig.nukeRingAmount.get());
            messageSpawn(source, Formatting.DARK_RED, target, "Nuke");
            return 1;
        }).then(argument("target", Vec2ArgumentType.vec2()).executes(source -> { // NUKE - x z
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity player)) return 0;
            XYZWorldData target = XYZWorldData.unbox(player, Vec2ArgumentType.getVec2(source, "target"));
            Nuke.spawn(source.getSource().getWorld(), target.x, target.z, BetterOscConfig.nukeRingAmount.get());
            messageSpawn(source, Formatting.DARK_RED, target, "Nuke");
            return 1;
        }).then(argument("ringAmount", IntegerArgumentType.integer()).executes(source -> { // NUKE - x z & ring amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity player)) return 0;
            XYZWorldData target = XYZWorldData.unbox(player, Vec2ArgumentType.getVec2(source, "target"));
            Nuke.spawn(source.getSource().getWorld(), target.x, target.z, intTo1(source, "ringAmount"));
            messageSpawn(source, Formatting.DARK_RED, target, "Nuke");
            return 1;
        }))).build());
    }
    private static void buildSpawnStab(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("stab").executes(source -> { // STAB
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            XYZWorldData target = XYZWorldData.mk(user);
            Stab.spawn(source.getSource().getWorld(), target.x, target.z);
            messageSpawn(source, Formatting.RED, target, "Stab");
            return 1;
        }).then(argument("target", Vec2ArgumentType.vec2()).executes(source -> { // STAB - x z
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity player)) return 0;
            XYZWorldData target = XYZWorldData.unbox(player, Vec2ArgumentType.getVec2(source, "target"));
            Stab.spawn(source.getSource().getWorld(), target.x, target.z);
            messageSpawn(source, Formatting.RED, target, "Stab");
            return 1;
        })).build());
    }
    private static void buildSpawnWolves(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("wolves").executes(source -> { // WOLVES
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            int amount = BetterOscConfig.wolfAmount.get();
            Wolves.spawn(user, amount);
            source.getSource().sendFeedback(() -> Text.literal("A bone army of " + amount + " is coming").formatted(Formatting.AQUA), true);
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // WOLVES - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            Wolves.spawn(user, amount(source));
            source.getSource().sendFeedback(() -> Text.literal("A bone army of " + amount(source) + " is coming").formatted(Formatting.AQUA), true);
            return 1;
        })).build());
    }
    private static void buildSpawnCrashPig(@NonNull LiteralCommandNode<ServerCommandSource> spawnNode) {
        spawnNode.addChild(literal("crashPig").then(argument("target", Vec3ArgumentType.vec3()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            XYZWorldData target = XYZWorldData.unbox(user, Vec3ArgumentType.getVec3(source, "target"));
            int pigAmount = BetterOscConfig.pigAmount.get();
            CrashPig.spawn(user.getEntityWorld(), target.x, target.y, target.z, pigAmount);
            source.getSource().sendFeedback(() -> Text.literal("A pig army of " + pigAmount + " will crash your enemies...").formatted(Formatting.DARK_AQUA), true);
            return 1;
        }).then(argument("pigAmount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            XYZWorldData target = XYZWorldData.unbox(user, Vec3ArgumentType.getVec3(source, "target"));
            CrashPig.spawn(user.getEntityWorld(), target.x, target.y, target.z, intTo1(source, "pigAmount"));
            source.getSource().sendFeedback(() -> Text.literal("A pig army of " + intTo1(source, "pigAmount") + " will crash your enemies...").formatted(Formatting.DARK_AQUA), true);
            return 1;
        }))).build());
    }

    // ---

    private static void buildGiveInstaCart(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("instaCart").executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveInstaCart(user, 1);
            messageGive(source, Formatting.RED, 1, "Cart");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveInstaCart(user, amount(source));
            messageGive(source, Formatting.RED, amount(source), "Cart");
            return 1;
        })).build());
    }
    private static void giveInstaCart(ServerPlayerEntity player, int amount) {
        for (int i = 0; i < amount; i ++) give(player, InstantCart.create());
    }

    private static void buildGiveDarkness(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("darkness").executes(source -> { // DARKNESS
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveDarkness(user, 1, null, null);
            messageGive(source, Formatting.DARK_GRAY, amount(source), "Darkness rod");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // DARKNESS - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveDarkness(user, amount(source), null, null);
            messageGive(source, Formatting.DARK_GRAY, amount(source), "Darkness rod");
            return 1;
        }).then(argument("duration", IntegerArgumentType.integer()).executes(source -> { // DARKNESS - amount & duration
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveDarkness(user, amount(source), intTo1(source, "duration"), null);
            messageGive(source, Formatting.DARK_GRAY, amount(source), "Darkness rod");
            return 1;
        }).then(argument("radius", IntegerArgumentType.integer()).executes(source -> { // DARKNESS - amount & duration & radius
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveDarkness(user, amount(source), intTo1(source, "duration"), intTo1(source, "radius"));
            messageGive(source, Formatting.DARK_GRAY, amount(source), "Darkness rod");
            return 1;
        })))).build());
    }
    private static void giveDarkness(ServerPlayerEntity player, int amount, @Nullable Integer duration, @Nullable Integer radius) {
        for (int i = 0; i < amount; i++) give(player, Darkness.create(radius, duration));
    }

    private static void buildGiveRailgun(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("railgun").then(literal("straight").executes(source -> { // RAILGUN
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveRailgun(user, 1, null);
            messageGive(source, Formatting.YELLOW, 1, "Railgun");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // RAILGUN - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveRailgun(user, amount(source), null);
            messageGive(source, Formatting.YELLOW, amount(source), "Railgun");
            return 1;
        }).then(argument("radius", DoubleArgumentType.doubleArg()).executes(source -> { // RAILGUN - amount & radius
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveRailgun(user, amount(source), DoubleArgumentType.getDouble(source, "radius"));
            messageGive(source, Formatting.YELLOW, amount(source), "Railgun");
            return 1;
        })))).then(literal("360").executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            give(user, Railgun.create360());
            messageGive(source, Formatting.YELLOW, 1, "Railgun");
            return 1;
        })).build());
    }
    private static void giveRailgun(ServerPlayerEntity player, int amount, @Nullable Double radius) {
        for (int i = 0; i < amount; i++) give(player, Railgun.createStraight(radius));
    }

    private static void buildGiveWither(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("wither").executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveWither(user, 1, null);
            messageGive(source, Formatting.DARK_BLUE, 1, "Wither shot");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveWither(user, amount(source), null);
            messageGive(source, Formatting.DARK_BLUE, amount(source), "Wither shot");
            return 1;
        }).then(argument("waves", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveWither(user, amount(source), intTo1(source, "waves"));
            messageGive(source, Formatting.DARK_BLUE, amount(source), "Wither shot");
            return 1;
        }))).build());
    }
    private static void giveWither(ServerPlayerEntity player, int amount, @Nullable Integer waves) {
        for (int i = 0; i < amount; i++) give(player, BlueSkull.create(null, null, null, null, null, waves, null));
    }

    private static void buildGiveNuke(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("nuke").executes(source -> { // NUKE
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveNuke(user, 1, null, null);
            messageGive(source, Formatting.DARK_RED, 1, "Nuke shot");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // NUKE - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveNuke(user, amount(source), null, null);
            messageGive(source, Formatting.DARK_RED, amount(source), "Nuke shot");
            return 1;
        }).then(argument("rings", IntegerArgumentType.integer()).executes(source -> { // NUKE - amount & rings
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveNuke(user, amount(source), null, intTo1(source, "rings"));
            messageGive(source, Formatting.DARK_RED, amount(source), "Nuke shot");
            return 1;
        }).then(argument("target", Vec2ArgumentType.vec2()).executes(source -> { // NUKE - amount & ring & target
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveNuke(user, amount(source), Vec2ArgumentType.getVec2(source, "target"), intTo1(source, "rings"));
            messageGive(source, Formatting.DARK_RED, amount(source), "Nuke shot");
            return 1;
        })))).build());
    }
    private static void giveNuke(ServerPlayerEntity player, int amount, @Nullable Vec2f target, @Nullable Integer ringAmount) {
        XYZWorldData data = XYZWorldData.unbox(player, target);
        for (int i = 0; i < amount; i++) give(player, Nuke.create(ringAmount, data.x, data.y, data.world));
    }

    private static void buildGiveStab(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("stab").executes(source -> { // STAB
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveStab(user, 1, null);
            messageGive(source, Formatting.RED, 1, "Stab shot");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // STAB - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveStab(user, amount(source), null);
            messageGive(source, Formatting.RED, amount(source), "Stab shot");
            return 1;
        }).then(argument("target", Vec2ArgumentType.vec2()).executes(source -> { // STAB - amount & target
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveStab(user, amount(source), Vec2ArgumentType.getVec2(source, "target"));
            messageGive(source, Formatting.RED, amount(source), "Stab shot");
            return 1;
        }))).build());
    }
    private static void giveStab(ServerPlayerEntity player, int amount, @Nullable Vec2f target) {
        XYZWorldData data = XYZWorldData.unbox(player, target);
        for (int i = 0; i < amount; i++) give(player, Stab.create( data.x, data.y, data.world));
    }

    private static void buildGiveTotem(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("totemStasis").then(argument("pos", Vec3ArgumentType.vec3()).executes(source -> { // TOTEM
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveTotem(user, 1, null, Vec3ArgumentType.getVec3(source, "pos"));
            messageGive(source, Formatting.GOLD, 1, "Totem stasis");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // TOTEM - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveTotem(user, amount(source), null, Vec3ArgumentType.getVec3(source, "pos"));
            messageGive(source, Formatting.GOLD, amount(source), "Totem stasis");
            return 1;
        }).then(argument("target", EntityArgumentType.player()).executes(source -> { // TOTEM - amount & fixed
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveTotem(user, amount(source), EntityArgumentType.getPlayer(source, "target").getUuid(), Vec3ArgumentType.getVec3(source, "pos"));
            messageGive(source, Formatting.GOLD, amount(source), "Totem stasis");
            return 1;
        })))).build());
    }
    private static void giveTotem(ServerPlayerEntity player, int amount, @Nullable UUID target, @NonNull Vec3d loc) {
        XYZWorldData data = XYZWorldData.unbox(player, loc);
        for (int i = 0; i < amount; i++) give(player, TotemStasis.createFixed(target, data.x, data.y, data.z, data.world));
    }

    private static void buildGiveStasis(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("stasis").then(argument("pos", Vec3ArgumentType.vec3()).executes(source -> { // STASIS
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveStasis(user, 1, null, Vec3ArgumentType.getVec3(source, "pos"));
            messageGive(source, Formatting.GRAY, 1, "Stasis");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // STASIS - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveStasis(user, amount(source), null, Vec3ArgumentType.getVec3(source, "pos"));
            messageGive(source, Formatting.GRAY, amount(source), "Stasis");
            return 1;
        }).then(argument("target", EntityArgumentType.player()).executes(source -> { // STASIS - amount & target
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveStasis(user, amount(source), EntityArgumentType.getPlayer(source, "target").getUuid(), Vec3ArgumentType.getVec3(source, "pos"));
            messageGive(source, Formatting.GRAY, amount(source), "Stasis");
            return 1;
        })))).build());
    }
    private static void giveStasis(ServerPlayerEntity player, int amount, @Nullable UUID target, @NonNull Vec3d loc) {
        XYZWorldData data = XYZWorldData.unbox(player, loc);
        for (int i = 0; i < amount; i++) give(player, TpStasis.createFixed(target, data.x, data.y, data.z, data.world));
    }

    private static void buildGiveWolf(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("wolves").executes(source -> { // WOLVES
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveWolf(user, 1, null);
            messageGive(source, Formatting.GREEN, 1, "Wolves");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> { // WOLVES - amount
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveWolf(user, amount(source), null);
            messageGive(source, Formatting.GREEN, amount(source), "Wolves");
            return 1;
        }).then(argument("wolvesAmount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveWolf(user, amount(source), intTo1(source, "wolvesAmount"));
            messageGive(source, Formatting.GREEN, amount(source), "Wolves");
            return 1;
        }))).build());
    }
    private static void giveWolf(ServerPlayerEntity player, int amount, @Nullable Integer wolfAmount) {
        for (int i = 0; i < amount; i++) give(player, Wolves.createMobile(wolfAmount));
    }

    private static void buildGiveCrashPig(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("crashPig").then(argument("target", Vec3ArgumentType.vec3()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveCrashPig(user, 1, Vec3ArgumentType.getVec3(source, "target"), null);
            messageGive(source, Formatting.DARK_AQUA, 1, "CrashPig");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveCrashPig(user, amount(source), Vec3ArgumentType.getVec3(source, "target"), null);
            messageGive(source, Formatting.DARK_AQUA, amount(source), "CrashPig");
            return 1;
        }).then(argument("pigAmount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveCrashPig(user, amount(source), Vec3ArgumentType.getVec3(source, "target"), intTo1(source, "pigAmount"));
            messageGive(source, Formatting.DARK_AQUA, amount(source), "CrashPig");
            return 1;
        })))).build());
    }
    private static void giveCrashPig(ServerPlayerEntity player, int amount, @NonNull Vec3d target, @Nullable Integer pigAmount) {
        XYZWorldData data = XYZWorldData.unbox(player, target);
        for (int i = 0; i < amount; i++) give(player, CrashPig.create(data.x, data.y, data.z, data.world, pigAmount));
    }

    private static void buildGiveConcentrated(@NonNull LiteralCommandNode<ServerCommandSource> giveNode) {
        giveNode.addChild(literal("concentrated").executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveConcentrated(user, 1, null);
            messageGive(source, Formatting.BLUE, 1, "Concentrated Shot");
            return 1;
        }).then(argument("amount", IntegerArgumentType.integer()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveConcentrated(user, amount(source), null);
            messageGive(source, Formatting.BLUE, amount(source), "Concentrated Shot");
            return 1;
        }).then(argument("target", Vec2ArgumentType.vec2()).executes(source -> {
            if (!(source.getSource().getEntity() instanceof ServerPlayerEntity user)) return 0;
            giveConcentrated(user, amount(source), Vec2ArgumentType.getVec2(source, "target"));
            messageGive(source, Formatting.BLUE, amount(source), "Concentrated Shot");
            return 1;
        }))).build());
    }
    private static void giveConcentrated(ServerPlayerEntity player, int amount, @Nullable Vec2f target) {
        XYZWorldData data = XYZWorldData.unbox(player, target);
        for (int i = 0; i < amount; i++) give(player, ConcentratedShot.create(data.x, data.z, null, data.world));
    }

    // ---

    private static void messageGive(@NonNull CommandContext<ServerCommandSource> source, Formatting color, int amount, String name) {
        source.getSource().sendFeedback(() -> Text.empty()
                        .append(Text.literal("Gave you ").formatted(color))
                        .append(Text.literal(String.valueOf(amount)).formatted(color, Formatting.UNDERLINE))
                        .append(Text.literal(" " + name + " !").formatted(color)),
                true
        );
    }
    private static void messageSpawn(@NonNull CommandContext<ServerCommandSource> source, Formatting color, XYZWorldData target, String name) {
        source.getSource().sendFeedback(
                () -> Text.literal("<!> " + name + " Incoming <!> x " + target.x + " z " + target.z).formatted(color),
                true);
    }

    private static void give(@NonNull ServerPlayerEntity player, ItemStack stack) {
        if (!player.giveItemStack(stack))
            player.dropItem(stack, true);
    }
    public static boolean isOpped(@NonNull ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) return false;
        return source.getServer().getPlayerManager().isOperator(player.getPlayerConfigEntry());
    }
    public static int intTo1(CommandContext<ServerCommandSource> source, String arg) {
        return Math.max(IntegerArgumentType.getInteger(source, arg == null ? "amount": arg), 1);
    }
    public static int amount(CommandContext<ServerCommandSource> source) {
        return intTo1(source, null);
    }

    // ---

    private record XYZWorldData(Integer x, Integer y, Integer z, RegistryKey<World> world) {
        public static @NonNull XYZWorldData unbox(@NonNull ServerPlayerEntity player, Vec2f target) {
            Integer x = target == null ? null : (int) target.x;
            Integer z = target == null ? null : (int) target.y;
            RegistryKey<World> world = target == null ? null : player.getEntityWorld().getRegistryKey();
            return new XYZWorldData(x, null, z, world);
        }
        public static @NonNull XYZWorldData unbox(@NonNull ServerPlayerEntity player, Vec3d target) {
            Integer x = target == null ? null : (int) target.x;
            Integer y = target == null ? null : (int) target.y;
            Integer z = target == null ? null : (int) target.z;
            RegistryKey<World> world = player.getEntityWorld().getRegistryKey();
            return new XYZWorldData(x, y, z, world);
        }
        @Contract("_ -> new")
        public static @NonNull XYZWorldData mk(@NonNull ServerPlayerEntity player) {
            return new XYZWorldData(player.getBlockX(), player.getBlockY(), player.getBlockZ(), null);
        }
    }
}
