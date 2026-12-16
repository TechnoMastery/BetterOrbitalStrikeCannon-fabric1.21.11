package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.TntEntity;
import net.minecraft.item.ItemStack;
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
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.UsedItemsState;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

import static net.minheur.betterosc.executors.ExecutorsHelpers.*;

public final class Stab {
    public static final String TYPE_FIXED = "stab_fixed";
    public static final String TYPE_MOBILE = "stab_mobile";

    @Contract("null, !null, _ -> fail; !null, null, _ -> fail; null, null, !null -> fail; !null, !null, null -> fail")
    public static @NonNull ItemStack create(@Nullable Integer x, @Nullable Integer z, @Nullable RegistryKey<World> world) {
        // check null states
        checkPositionedArgumentsNullStates(x, z, world);
        ItemStack stack = mkDefaultRod();
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Stab Shot"));

        NbtCompound nbt = ExecutorsHelpers.nullableXZNbt(x, z, world, TYPE_MOBILE, TYPE_FIXED);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }
    public static @NonNull ItemStack create() {
        return create(null, null, null);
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

            int x, z;
            ServerWorld targetWorld;

            if (nbt.getInt("x").isPresent()) {
                x = nbt.getInt("x").orElseThrow();
                z = nbt.getInt("z").orElseThrow();

                String targetWorldKeyString = nbt.getString("dim", null);
                RegistryKey<World> key = RegistryKey.of(
                        RegistryKeys.WORLD,
                        Identifier.of(targetWorldKeyString)
                );
                targetWorld = server.getWorld(key);
            } else {
                HitResult hitResult = player.raycast(500.0f, 0.0f, false);
                if (hitResult.getType() != HitResult.Type.BLOCK) return ActionResult.PASS;
                BlockPos hitBlock = ((BlockHitResult) hitResult).getBlockPos();

                x = hitBlock.getX();
                z = hitBlock.getZ();
                targetWorld = world;
            }
            final ServerWorld finalWorld = targetWorld == null ? world : targetWorld;

            long delay = (long) (BetterOscConfig.rodCastDelay.get() * 1000.0f);

            server.execute(() -> new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    server.execute(() -> spawn(finalWorld, x, z));
                }
            }, delay));

            return ActionResult.PASS;

        } else {
            usedItemsState.unmarkCasted(itemUUID);
            Betterosc.breakOrbitalCallItem(player, hand, stack);
            return ActionResult.SUCCESS;
        }
    }

    public static void spawn(@NonNull World world, int centerX, int centerZ) {
        int minY = getHighestNonExplosive(world, centerX, centerZ);
        int maxY = world.getHeight() -1;

        // SPAWN
        for (int y = maxY; y >= minY; y -=2) {
            BlockPos pos = new BlockPos(centerX, y, centerZ);
            int amount = world.getBlockState(pos).isAir() ? 1 : 2;
            for(int i = 0; i < amount; ++i) {
                TntEntity tnt = new TntEntity(world, centerX, y, centerZ, null);
                tnt.setFuse(0);
                world.spawnEntity(tnt);
            }
        }
    }
}
