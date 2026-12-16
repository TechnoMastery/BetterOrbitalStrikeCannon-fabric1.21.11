package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.UsedItemsState;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

public final class CrashPig {
    public static final String TYPE = "crash_pig";

    @Contract("_, _, _, null, _ -> fail")
    public static @NonNull ItemStack create(int x, int y, int z, RegistryKey<World> targetWorld, @Nullable Integer amount) {
        ItemStack stack = new ItemStack(Items.FISHING_ROD);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Orbital CrashPig Cannon"));
        stack.set(DataComponentTypes.DAMAGE, stack.getMaxDamage() -1);
        NbtCompound nbt = new NbtCompound();
        nbt.putString("uuid", UUID.randomUUID().toString());
        if (amount != null) nbt.putInt("pig_amount", amount);
        nbt.putInt("x", x);
        nbt.putInt("y", y);
        nbt.putInt("z", z);
        nbt.putString("dim", targetWorld.getValue().toString());
        nbt.putString("oc_type", TYPE);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }
    @Contract("_,_,_, null -> fail")
    public static @NonNull ItemStack create(int x, int y, int z, RegistryKey<World> targetWorld) {
        return create(x, y, z, targetWorld, null);
    }

    public static ActionResult handle(@NonNull ServerPlayerEntity player, UUID itemUUID, NbtCompound nbt, Hand hand, ItemStack stack) {
        ServerWorld world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        if (server == null) return ActionResult.PASS;
        UsedItemsState usedItemsState = UsedItemsState.get(server);

        if (!usedItemsState.isCasted(itemUUID)) {
            usedItemsState.markCasted(itemUUID);

            if (usedItemsState.isUsed(itemUUID)) return ActionResult.PASS;
            usedItemsState.markUsed(itemUUID);
            if (!BetterOscConfig.allowPig.get()) return ActionResult.PASS;

            int amount = nbt.getInt("pig_amount").orElse(BetterOscConfig.pigAmount.get());
            if (amount <= 0) amount = BetterOscConfig.pigAmount.get();
            final int finalAmount = amount;

            int x = nbt.getInt("x").orElse(player.getBlockX());
            int y = nbt.getInt("y").orElse(player.getBlockY());
            int z = nbt.getInt("z").orElse(player.getBlockZ());

            long delay = (long) (BetterOscConfig.rodCastDelay.get() * 1000.0f);

            // getting target world
            ServerWorld targetWorld = null;
            String targetWorldKeyString = nbt.getString("dim", null);
            if (targetWorldKeyString != null) {
                RegistryKey<World> key = RegistryKey.of(
                        RegistryKeys.WORLD,
                        Identifier.of(targetWorldKeyString)
                );
                targetWorld = server.getWorld(key);
            }
            final ServerWorld finalWorld = targetWorld == null ? world : targetWorld;

            server.execute(() -> (new Timer()).schedule(new TimerTask() {
                @Override
                public void run() {
                    server.execute(() -> spawn(finalWorld, x, y, z, finalAmount));
                }
            }, delay));
            return ActionResult.PASS;
        } else {
            usedItemsState.unmarkCasted(itemUUID);
            Betterosc.breakOrbitalCallItem(player, hand, stack);
            return ActionResult.SUCCESS;
        }
    }

    public static void spawn(@NonNull ServerWorld world, int x, int y, int z, int amount) {

        for (int i = 0; i < amount; i++) {
            PigEntity pig = new PigEntity(EntityType.PIG, world);
            pig.setPosition(x, y, z);
            double angle = Math.random() * (double)2.0F * Math.PI;
            double pitch = (Math.random() - (double)0.5F) * Math.PI * (double)0.5F;
            double horizontalSpeed = 0.8;
            double vx = Math.cos(angle) * Math.cos(pitch) * horizontalSpeed;
            double vy = Math.sin(pitch) * 0.6 + 0.3;
            double vz = Math.sin(angle) * Math.cos(pitch) * horizontalSpeed;
            pig.setVelocity(vx, vy, vz);
            world.spawnEntity(pig);
        }
    }

}
