package net.minheur.betterosc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minheur.betterosc.executors.*;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ExecutorHandler {

    public static final List<String> PAYLOAD_TYPES = List.of(
            BlueSkull.TYPE_MOBILE, BlueSkull.TYPE_FIXED,
            ConcentratedShot.TYPE_MOBILE, ConcentratedShot.TYPE_FIXED,
            CrashPig.TYPE, Darkness.TYPE, InstantCart.TYPE,
            EntityCannon.TYPE_MOBILE, EntityCannon.TYPE_FIXED,
            Nuke.TYPE_MOBILE, Nuke.TYPE_FIXED,
            Railgun.TYPE_360, Railgun.TYPE_STRAIGHT,
            Stab.TYPE_MOBILE, Stab.TYPE_FIXED,
            TotemStasis.TYPE_MOBILE, TotemStasis.TYPE_FIXED,
            TpStasis.TYPE_MOBILE, TpStasis.TYPE_FIXED,
            Wolves.TYPE_MOBILE, Wolves.TYPE_FIXED
    );
    @Contract(pure = true)
    public static @NonNull SuggestionProvider<ServerCommandSource> getPayloadSuggestions() {
        return (context, builder) -> {
            PAYLOAD_TYPES.forEach(builder::suggest);
            return builder.buildFuture();
        };
    }

    public static void give(ServerPlayerEntity player, @NonNull String type, int amount, JsonObject extra) {
        for (int i = 0; i < amount; i++) {
            ItemStack stack = make(player, type, extra);
            if (!player.giveItemStack(stack))
                player.dropItem(stack, true);
        }
    }
    public static @Nullable ItemStack make(ServerPlayerEntity player, @NonNull String type, JsonObject extra) {
        return switch (type) {
            case BlueSkull.TYPE_FIXED -> {
                JsonElement skullAmountEle = extra.get("skullAmount");
                JsonElement maxSkullAngleEle = extra.get("skullAngle");
                JsonElement wavesEle = extra.get("waves");
                JsonElement waveDelayEle = extra.get("waveDelay");

                // optional fields (null if not specified)
                Integer skullAmount = skullAmountEle == null ? null : skullAmountEle.getAsInt();
                Double maxSkullAngle = maxSkullAngleEle == null ? null : maxSkullAngleEle.getAsDouble();
                Integer waves = wavesEle == null ? null : wavesEle.getAsInt();
                Double waveDelay = waveDelayEle == null ? null : waveDelayEle.getAsDouble();

                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                yield BlueSkull.create(x, z, targetWorld, skullAmount, maxSkullAngle, waves, waveDelay);
            }
            case BlueSkull.TYPE_MOBILE -> {
                JsonElement skullAmountEle = extra.get("skullAmount");
                JsonElement maxSkullAngleEle = extra.get("skullAngle");
                JsonElement wavesEle = extra.get("waves");
                JsonElement waveDelayEle = extra.get("waveDelay");

                // optional fields
                Integer skullAmount = skullAmountEle == null ? null : skullAmountEle.getAsInt();
                Double maxSkullAngle = maxSkullAngleEle == null ? null : maxSkullAngleEle.getAsDouble();
                Integer waves = wavesEle == null ? null : wavesEle.getAsInt();
                Double waveDelay = waveDelayEle == null ? null : waveDelayEle.getAsDouble();

                // no coords (mobile)
                yield BlueSkull.create(null, null, null,
                        skullAmount, maxSkullAngle, waves, waveDelay);
            }
            case ConcentratedShot.TYPE_FIXED -> {
                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                // optional fields
                Integer tntAmount = extra.has("tntAmount") ? extra.get("tntAmount").getAsInt() : null;

                yield ConcentratedShot.create(x, z, tntAmount, targetWorld);
            }
            case ConcentratedShot.TYPE_MOBILE -> {
                // no coords
                if (!extra.has("tntAmount")) yield ConcentratedShot.create(null); // no args
                yield ConcentratedShot.create(extra.get("tntAmount").getAsInt()); // only tnt amount
            }
            case CrashPig.TYPE -> {
                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int y = extra.has("y") ? extra.get("y").getAsInt() : player.getBlockY();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                // optionals
                Integer pigAmount = extra.has("pigAmount") ? extra.get("pigAmount").getAsInt() : null;

                yield CrashPig.create(x, y, z, targetWorld, pigAmount);
            }
            case Darkness.TYPE -> {
                // all fields are optionals
                Integer radius = extra.has("radius") ? extra.get("radius").getAsInt() : null;
                Integer duration = extra.has("duration") ? extra.get("duration").getAsInt() : null;

                yield Darkness.create(radius, duration);
            }
            case EntityCannon.TYPE_FIXED -> {
                // required
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();
                int amount = extra.has("amount") ? extra.get("amount").getAsInt() : 1;
                String entityTypeStr = extra.has("entity") ? extra.get("entity").getAsString() : null;
                if (entityTypeStr == null) entityTypeStr = "minecraft:armor_stand";

                Identifier entityTypeId = Identifier.tryParse(entityTypeStr);
                EntityType<?> entityType = entityTypeId == null ? EntityType.ARMOR_STAND :
                        Registries.ENTITY_TYPE.get(entityTypeId);

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                // optionals
                String snbt = extra.has("snbt") ? extra.get("snbt").getAsString() : null;

                yield EntityCannon.create(x, z, targetWorld, amount, entityType, snbt);
            }
            case EntityCannon.TYPE_MOBILE -> {
                // required
                int amount = extra.has("amount") ? extra.get("amount").getAsInt() : 1;
                String entityTypeStr = extra.has("entity") ? extra.get("entity").getAsString() : null;
                if (entityTypeStr == null) entityTypeStr = "minecraft:armor_stand";

                Identifier entityTypeId = Identifier.tryParse(entityTypeStr);
                EntityType<?> entityType = entityTypeId == null ? EntityType.ARMOR_STAND :
                        Registries.ENTITY_TYPE.get(entityTypeId);

                // optionals
                String snbt = extra.has("snbt") ? extra.get("snbt").getAsString() : null;

                yield EntityCannon.create(null, null, null, amount, entityType, snbt);
            }
            case InstantCart.TYPE -> InstantCart.create();
            case Nuke.TYPE_FIXED -> {
                // required
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                // optionals
                Integer ringAmount = extra.has("ringAmount") ? extra.get("ringAmount").getAsInt() : null;

                yield Nuke.create(ringAmount, x, z, targetWorld);
            }
            case Nuke.TYPE_MOBILE -> {
                // only optional
                Integer ringAmount = extra.has("ringAmount") ? extra.get("ringAmount").getAsInt() : null;
                yield Nuke.create(ringAmount, null, null, null);
            }
            case Railgun.TYPE_STRAIGHT, Railgun.TYPE_360 -> {
                Double radius = extra.has("radius") ? extra.get("radius").getAsDouble() : null;
                yield Railgun.create(radius, type);
            }
            case Stab.TYPE_FIXED -> {
                // required
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                yield Stab.create(x, z, targetWorld);
            }
            case Stab.TYPE_MOBILE -> Stab.create();
            case TotemStasis.TYPE_FIXED -> {
                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int y = extra.has("y") ? extra.get("y").getAsInt() : player.getBlockY();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                // optionals
                UUID target = extra.has("target") ?
                        UUID.fromString(extra.get("target").getAsString()) :
                        player.getUuid();

                yield TotemStasis.createFixed(target, x, y, z, targetWorld);
            }
            case TotemStasis.TYPE_MOBILE -> {
                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int y = extra.has("y") ? extra.get("y").getAsInt() : player.getBlockY();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                yield TotemStasis.createMobile(x, y, z, targetWorld);
            }
            case TpStasis.TYPE_FIXED -> {
                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int y = extra.has("y") ? extra.get("y").getAsInt() : player.getBlockY();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                // optionals
                UUID target = extra.has("target") ?
                        UUID.fromString(extra.get("target").getAsString()) :
                        player.getUuid();

                yield TpStasis.createFixed(target, x, y, z, targetWorld);
            }
            case TpStasis.TYPE_MOBILE -> {
                // required fields
                int x = extra.has("x") ? extra.get("x").getAsInt() : player.getBlockX();
                int y = extra.has("y") ? extra.get("y").getAsInt() : player.getBlockY();
                int z = extra.has("z") ? extra.get("z").getAsInt() : player.getBlockZ();

                String dim = extra.has("dim") ? extra.get("dim").getAsString() : null;
                RegistryKey<World> targetWorld = dim == null ? player.getEntityWorld().getRegistryKey() :
                        RegistryKey.of(RegistryKeys.WORLD,
                                Identifier.tryParse(dim));

                yield TpStasis.createMobile(x, y, z, targetWorld);
            }
            case Wolves.TYPE_MOBILE -> {
                JsonElement wolvesAmount = extra.get("amount");
                if (wolvesAmount == null) yield Wolves.createMobile();
                yield Wolves.createMobile(wolvesAmount.getAsInt());
            }
            case Wolves.TYPE_FIXED ->  {
                // optional
                Integer wolvesAmount = extra.has("amount") ? extra.get("amount").getAsInt() : null;
                // required
                UUID target = extra.has("target") ?
                        UUID.fromString(extra.get("target").getAsString()) :
                        player.getUuid();

                yield Wolves.createFixed(target, wolvesAmount);
            }
            default -> null;
        };
    }

    public static void registerUsage() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            ItemStack stack = player.getStackInHand(hand);

            NbtComponent nbtCompo = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (nbtCompo == null) return ActionResult.PASS;
            NbtCompound nbt = nbtCompo.copyNbt();

            String uuidString = nbt.getString("uuid").orElse(null);
            if (uuidString == null) return ActionResult.PASS;

            UUID uuid;
            try {
                uuid = UUID.fromString(uuidString);
            } catch (Exception e) {
                return ActionResult.PASS;
            }

            String type = nbt.getString("oc_type").orElse(null);
            if (type == null) return ActionResult.PASS;

            // CROSSBOW
            if (stack.getItem() == Items.CROSSBOW) {
                ChargedProjectilesComponent charged = stack.get(DataComponentTypes.CHARGED_PROJECTILES);
                if (charged == null || charged.isEmpty()) return ActionResult.PASS;

                return switch (type) {
                    case Railgun.TYPE_STRAIGHT, Railgun.TYPE_360 -> Railgun.handle(serverPlayer, uuid, nbt, stack, hand);
                    default -> ActionResult.PASS;
                };
            }

            // ROD
            if (stack.getItem() == Items.FISHING_ROD)
                return switch (type) {
                    case ConcentratedShot.TYPE_FIXED, ConcentratedShot.TYPE_MOBILE ->
                            ConcentratedShot.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Nuke.TYPE_FIXED, Nuke.TYPE_MOBILE -> Nuke.handle(serverPlayer, uuid, nbt, hand, stack);
                    case BlueSkull.TYPE_FIXED, BlueSkull.TYPE_MOBILE ->
                            BlueSkull.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Stab.TYPE_FIXED, Stab.TYPE_MOBILE -> Stab.handle(serverPlayer, uuid, nbt, hand, stack);
                    case TpStasis.TYPE_FIXED, TpStasis.TYPE_MOBILE ->
                            TpStasis.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Wolves.TYPE_MOBILE, Wolves.TYPE_FIXED -> Wolves.handle(serverPlayer, uuid, nbt, hand, stack);
                    case EntityCannon.TYPE_FIXED, EntityCannon.TYPE_MOBILE ->
                            EntityCannon.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Darkness.TYPE -> Darkness.handle(serverPlayer, uuid, nbt, hand, stack);
                    case CrashPig.TYPE -> CrashPig.handle(serverPlayer, uuid, nbt, hand, stack);
                    case InstantCart.TYPE -> InstantCart.handle(serverPlayer, uuid, hand, stack);
                    default -> ActionResult.PASS;
                };

            return ActionResult.PASS;
        });
    }

}
