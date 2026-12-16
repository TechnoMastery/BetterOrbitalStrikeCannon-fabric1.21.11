package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.UsedItemsState;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jspecify.annotations.NonNull;

import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

import static net.minheur.betterosc.executors.ExecutorsHelpers.*;

public final class InstantCart {

    public static final String TYPE = "insta_cart";

    public static @NonNull ItemStack create() {
        // check null states
        ItemStack stack = mkDefaultRod();
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Cart"));

        NbtCompound nbt = ExecutorsHelpers.nullableXZNbt(null, null, null, TYPE, null);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }

    public static ActionResult handle(@NonNull ServerPlayerEntity player, UUID itemUUID, Hand hand, ItemStack stack) {
        ServerWorld world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        if (server == null) return ActionResult.PASS;
        UsedItemsState usedItemsState = UsedItemsState.get(server);

        if (!usedItemsState.isCasted(itemUUID)) {
            usedItemsState.markCasted(itemUUID);

            if (usedItemsState.isUsed(itemUUID)) return ActionResult.PASS;
            usedItemsState.markUsed(itemUUID);

            long delay = (long) (BetterOscConfig.rodCastDelay.get() * 1000.0f);
            World targetWorld = player.getEntityWorld();
            double x = player.getX(), y = player.getY() +1, z = player.getZ();

            world.getServer().execute(() -> new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    assert world.getServer() != null;
                    world.getServer().execute(() -> spawn(targetWorld, x, y, z));
                }
            }, delay /2));

            return ActionResult.PASS;

        } else {
            usedItemsState.unmarkCasted(itemUUID);
            Betterosc.breakOrbitalCallItem(player, hand, stack);
            return ActionResult.SUCCESS;
        }
    }

    public static void spawn(@NonNull World world, double x, double y, double z) {
        TntMinecartEntity cart = new TntMinecartEntity(EntityType.TNT_MINECART, world);
        cart.setPos(x, y, z);
        cart.setVelocity(0.0, -1.0, 0.0);
        cart.velocityDirty = true;
        world.spawnEntity(cart);
    }
}
