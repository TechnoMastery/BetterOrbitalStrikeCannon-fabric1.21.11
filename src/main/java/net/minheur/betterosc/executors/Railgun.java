package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.UsedItemsState;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.*;

import static net.minheur.betterosc.executors.ExecutorsHelpers.regType;

public final class Railgun {
    public static final String TYPE_STRAIGHT = "railgun_straight";
    public static final String TYPE_360 = "railgun_360";

    private static final Random random = new Random();

    public static @NonNull ItemStack create(@Nullable Double radius, String type) {
        if (!List.of(TYPE_STRAIGHT, TYPE_360).contains(type))
            throw new IllegalArgumentException("Type should be one of railgun_straight, railgun_360");

        ItemStack stack = new ItemStack(Items.CROSSBOW);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Railgun"));
        stack.setDamage(stack.getMaxDamage() -1);

        ItemStack arrow = new ItemStack(Items.ARROW);
        stack.set(DataComponentTypes.CHARGED_PROJECTILES, ChargedProjectilesComponent.of(arrow));

        NbtCompound nbt = new NbtCompound();
        nbt.putString("uuid", UUID.randomUUID().toString());
        nbt.putString("oc_type", type);
        if (radius != null) nbt.putDouble("radius", radius);

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }

    public static @NonNull ItemStack createStraight(@Nullable Double radius) {
        return create(radius, TYPE_STRAIGHT);
    }
    public static @NonNull ItemStack createStraight() {
        return createStraight(null);
    }

    public static @NonNull ItemStack create360(@Nullable Double radius) {
        return create(radius, TYPE_360);
    }
    public static @NonNull ItemStack create360() {
        return create360(null);
    }

    public static ActionResult handle(@NonNull ServerPlayerEntity player, UUID uuid, NbtCompound nbt, @NonNull ItemStack stack, Hand hand) {
        ServerWorld world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        if (server == null) return ActionResult.PASS;
        UsedItemsState usedItemsState = UsedItemsState.get(server);

        usedItemsState.markUsed(uuid);

        ChargedProjectilesComponent charged = stack.get(DataComponentTypes.CHARGED_PROJECTILES);
        if (charged == null || charged.isEmpty()) return ActionResult.PASS;

        final String type = nbt.getString("oc_type").orElse(null);
        if (type == null) return ActionResult.PASS;

        double radius = nbt.getDouble("railgun_radius").orElse(BetterOscConfig.railgunSpreadRadius.get());
        if (radius <= 0.0F)
            radius = 1.0F;
        final double finalRadius = radius;

        final int arrowAmount = nbt.getInt("arrow_amount").orElse(
                type.equals(TYPE_STRAIGHT) ? BetterOscConfig.railgunStraightAmount.get() :
                        BetterOscConfig.railgun360Amount.get()
        );

        HitResult result = player.raycast(10000.0F, 0.0F, false);
        if (result.getType() != HitResult.Type.BLOCK) return ActionResult.PASS;

        Vec3d eyeCopy = player.getEyePos();
        Vec3d directionCopy = player.getRotationVec(1.0f);

        long delay = (long) (BetterOscConfig.railgunDelay.get() * 1000.0f);
        if (type.equals(TYPE_STRAIGHT))
            server.execute(() -> new Timer().schedule(new TimerTask() {
                public void run() {
                    server.execute(() -> fireStraight(player, eyeCopy, directionCopy, finalRadius, arrowAmount));
                }
            }, delay));
        else
            server.execute(() -> new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    server.execute(() -> fire360(player, eyeCopy, finalRadius, arrowAmount));
                }
            }, delay));

        stack.set(DataComponentTypes.CHARGED_PROJECTILES, ChargedProjectilesComponent.DEFAULT);
        Betterosc.breakOrbitalCallItem(player, hand, stack);

        return ActionResult.CONSUME;
    }

    public static void fireStraight(@NonNull ServerPlayerEntity player, Vec3d playerEye, Vec3d direction, double spreadRadius, int amount) {
        ServerWorld world = player.getEntityWorld();
        double velocity = BetterOscConfig.railgunArrowVelocity.get();

        for (int i = 0; i < amount; i++) {
            double offsetX = (random.nextDouble() - 0.5f) * spreadRadius * 2.0f;
            double offsetY = (random.nextDouble() - 0.5f) * spreadRadius * 2.0f;
            double offsetZ = (random.nextDouble() - 0.5f) * spreadRadius * 2.0f;
            Vec3d spawnPos = playerEye.add(direction.multiply(3.0f));
            spawnPos = spawnPos.add(offsetX, offsetY, offsetZ);
            ArrowEntity arrow = new ArrowEntity(world, spawnPos.x, spawnPos.y, spawnPos.z, new ItemStack(Items.ARROW), null);
            arrow.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
            arrow.setVelocity(direction.multiply(velocity));
            arrow.setOwner(player);
            arrow.setCritical(true);
            arrow.setDamage(1500.0f);
            arrow.setOnFireFor(Integer.MAX_VALUE);
            world.spawnEntity(arrow);
        }
        Betterosc.LOGGER.info("Fired straight railgun at {}", player.getName().toString());
    }
    public static void fire360(@NonNull ServerPlayerEntity player, Vec3d playerEye, double spreadRadius, int amount) {
        ServerWorld world = player.getEntityWorld();
        double velocity = BetterOscConfig.railgunArrowVelocity.get() /2;

        for (int i = 0; i < amount; i++) {
            // calc pos
            double randomOffset = (random.nextDouble() - 0.5f) * spreadRadius * 2.0f;
            double angleDeg = (double) (360 * i) / amount;
            double angleRad = Math.toRadians(angleDeg) + randomOffset;
            Vec3d direction = new Vec3d(
                    Math.sin(angleRad), 0.0, -Math.cos(angleRad)
            );
            Vec3d spawnPos = playerEye.add(direction.multiply(1.0f));
            // make
            ArrowEntity arrow = new ArrowEntity(world, spawnPos.x, spawnPos.y, spawnPos.z, new ItemStack(Items.ARROW), null);
            arrow.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
            arrow.setVelocity(direction.multiply(velocity));
            arrow.setOwner(player);
            arrow.setCritical(true);
            arrow.setDamage(1500.0f);
            arrow.setOnFireFor(Integer.MAX_VALUE);
            // spawn
            world.spawnEntity(arrow);
        }
        Betterosc.LOGGER.info("Fired 360 railgun at {}", player.getName().toString());
    }
}
