package net.minheur.betterosc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minheur.betterosc.config.BetterOscConfig;
import net.minheur.betterosc.executors.*;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class ExecutorHandler {

    public static final List<String> PAYLOAD_TYPES = List.of(
            BlueSkull.TYPE_MOBILE, BlueSkull.TYPE_FIXED,
            ConcentratedShot.TYPE_MOBILE, ConcentratedShot.TYPE_FIXED,
            CrashPig.TYPE, Darkness.TYPE, InstantCart.TYPE,
            Nuke.TYPE_MOBILE, Nuke.TYPE_FIXED,
            Railgun.TYPE_360, Railgun.TYPE_STRAIGHT,
            Stab.TYPE_FIXED, Stab.TYPE_MOBILE,
            TotemStasis.TYPE_FIXED, TotemStasis.TYPE_MOBILE,
            TpStasis.TYPE_FIXED, TpStasis.TYPE_MOBILE,
            Wolves.TYPE_FIXED, Wolves.TYPE_MOBILE
    );

    public static void give(ServerPlayerEntity player, @NonNull String type, int amount, JsonObject extra) {
        for (int i = 0; i < amount; i++) {
            ItemStack stack = make(player, type, extra);
            if (!player.giveItemStack(stack))
                player.dropItem(stack, true);
        }
    }
    public static @Nullable ItemStack make(ServerPlayerEntity player, @NonNull String type, JsonObject extra) {
        return switch (type) {
            case ConcentratedShot.TYPE_FIXED -> {
                int x = player.getBlockX();
                int z = player.getBlockZ();
                if (!extra.has("tntAmount"))
                    yield ConcentratedShot.create(x, z, null, player.getEntityWorld().getRegistryKey());
                int tntAmount = extra.get("tntAmount").getAsInt();
                yield ConcentratedShot.create(x, z, tntAmount, player.getEntityWorld().getRegistryKey());
            }
            case ConcentratedShot.TYPE_MOBILE -> {
                if (!extra.has("tntAmount")) yield ConcentratedShot.create(null);
                int tntAmount = extra.get("tntAmount").getAsInt();
                yield ConcentratedShot.create(tntAmount);
            }
            case CrashPig.TYPE -> {
                int x = player.getBlockX();
                int y = player.getBlockY();
                int z = player.getBlockZ();

                if (!extra.has("pigAmount"))
                    yield CrashPig.create(x, y, z, player.getEntityWorld().getRegistryKey());

                int pigAmount = extra.get("pigAmount").getAsInt();
                yield CrashPig.create(x, y, z, player.getEntityWorld().getRegistryKey(), pigAmount);
            }
            case Darkness.TYPE -> {
                JsonElement radius = extra.get("radius");
                JsonElement duration = extra.get("duration");
                if (radius == null && duration == null) yield Darkness.create();

                int intRadius = radius == null ? BetterOscConfig.darknessRadius.get() : radius.getAsInt();
                int intDuration = duration == null ? BetterOscConfig.darknessDuration.get() : duration.getAsInt();
                yield Darkness.create(intRadius, intDuration);
            }
            case Nuke.TYPE_FIXED -> {
                int ringAmount = extra.get("ringAmount").getAsInt();
                int x = player.getBlockX();
                int z = player.getBlockZ();

                yield Nuke.create(ringAmount, x, z, player.getEntityWorld().getRegistryKey());
            }
            case Nuke.TYPE_MOBILE -> Nuke.create();
            case BlueSkull.TYPE_FIXED -> {
                JsonElement skullAmountEle = extra.get("skullAmount");
                JsonElement maxSkullAngleEle = extra.get("skullAngle");
                JsonElement wavesEle = extra.get("waves");
                JsonElement waveDelayEle = extra.get("waveDelay");

                Integer skullAmount = skullAmountEle == null ? null : skullAmountEle.getAsInt();
                Double maxSkullAngle = maxSkullAngleEle == null ? null : maxSkullAngleEle.getAsDouble();
                Integer waves = wavesEle == null ? null : wavesEle.getAsInt();
                Double waveDelay = waveDelayEle == null ? null : waveDelayEle.getAsDouble();

                int x = player.getBlockX();
                int z = player.getBlockZ();
                yield BlueSkull.create(x, z, player.getEntityWorld().getRegistryKey(),
                        skullAmount, maxSkullAngle, waves, waveDelay);
            }
            case BlueSkull.TYPE_MOBILE -> {
                JsonElement skullAmountEle = extra.get("skullAmount");
                JsonElement maxSkullAngleEle = extra.get("skullAngle");
                JsonElement wavesEle = extra.get("waves");
                JsonElement waveDelayEle = extra.get("waveDelay");

                Integer skullAmount = skullAmountEle == null ? null : skullAmountEle.getAsInt();
                Double maxSkullAngle = maxSkullAngleEle == null ? null : maxSkullAngleEle.getAsDouble();
                Integer waves = wavesEle == null ? null : wavesEle.getAsInt();
                Double waveDelay = waveDelayEle == null ? null : waveDelayEle.getAsDouble();

                if (skullAmount == null && maxSkullAngle == null) yield BlueSkull.create();
                yield BlueSkull.create(null, null, null,
                        skullAmount, maxSkullAngle, waves, waveDelay);
            }
            case Railgun.TYPE_STRAIGHT -> {
                JsonElement radius = extra.get("radius");
                if (radius == null) yield Railgun.createStraight();

                double intRadius = radius.getAsDouble();
                yield Railgun.createStraight(intRadius);
            }
            case Stab.TYPE_FIXED -> {
                int x = player.getBlockX();
                int z = player.getBlockZ();
                yield Stab.create(x, z, player.getEntityWorld().getRegistryKey());
            }
            case Stab.TYPE_MOBILE -> Stab.create();
            case TotemStasis.TYPE_FIXED -> {
                int x = player.getBlockX();
                int y = player.getBlockY();
                int z = player.getBlockZ();
                yield TotemStasis.createFixed(player.getUuid(), x, y, z, player.getEntityWorld().getRegistryKey());
            }
            case TotemStasis.TYPE_MOBILE -> {
                int x = player.getBlockX();
                int y = player.getBlockY();
                int z = player.getBlockZ();
                yield TotemStasis.createMobile(x, y, z, player.getEntityWorld().getRegistryKey());
            }
            case TpStasis.TYPE_FIXED -> {
                int x = player.getBlockX();
                int y = player.getBlockY();
                int z = player.getBlockZ();
                yield TpStasis.createFixed(player.getUuid(), x, y, z, player.getEntityWorld().getRegistryKey());
            }
            case TpStasis.TYPE_MOBILE -> {
                int x = player.getBlockX();
                int y = player.getBlockY();
                int z = player.getBlockZ();
                yield TpStasis.createMobile(x, y, z, player.getEntityWorld().getRegistryKey());
            }
            case Wolves.TYPE_MOBILE -> {
                JsonElement wolvesAmount = extra.get("amount");
                if (wolvesAmount == null) yield Wolves.createMobile();
                yield Wolves.createMobile(wolvesAmount.getAsInt());
            }
            case Wolves.TYPE_FIXED ->  {
                JsonElement wolvesAmount = extra.get("amount");
                if (wolvesAmount == null) yield Wolves.createFixed(player.getUuid());
                yield Wolves.createFixed(player.getUuid(), wolvesAmount.getAsInt());
            }
            case InstantCart.TYPE -> InstantCart.create();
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
                    case BlueSkull.TYPE_FIXED, BlueSkull.TYPE_MOBILE -> BlueSkull.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Stab.TYPE_FIXED, Stab.TYPE_MOBILE -> Stab.handle(serverPlayer, uuid, nbt, hand, stack);
                    case TpStasis.TYPE_FIXED, TpStasis.TYPE_MOBILE ->
                            TpStasis.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Wolves.TYPE_MOBILE, Wolves.TYPE_FIXED -> Wolves.handle(serverPlayer, uuid, nbt, hand, stack);
                    case Darkness.TYPE -> Darkness.handle(serverPlayer, uuid, nbt, hand, stack);
                    case CrashPig.TYPE -> CrashPig.handle(serverPlayer, uuid, nbt, hand, stack);
                    case InstantCart.TYPE -> InstantCart.handle(serverPlayer, uuid, hand, stack);
                    default -> ActionResult.PASS;
                };

            return ActionResult.PASS;
        });
    }

}
