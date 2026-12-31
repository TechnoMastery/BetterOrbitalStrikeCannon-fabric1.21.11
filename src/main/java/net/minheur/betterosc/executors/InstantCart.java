package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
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
        return ExecutorsHelpers.handle(player, itemUUID, null, hand, stack, new Handle() {
            @Override
            protected Optional<ActionResult> execute() {
                long delay = (long) (BetterOscConfig.rodCastDelay.get() * 1000.0f);
                World targetWorld = player.getEntityWorld();
                double x = player.getX(), y = player.getY() +1, z = player.getZ();

                server.execute(() -> new Timer().schedule(new TimerTask() {
                    @Override
                    public void run() {
                        server.execute(() -> spawn(targetWorld, x, y, z));
                    }
                }, delay /2));
                return Optional.empty();
            }
        });
    }

    public static void spawn(@NonNull World world, double x, double y, double z) {
        TntMinecartEntity cart = new TntMinecartEntity(EntityType.TNT_MINECART, world);
        cart.setPos(x, y, z);
        cart.setVelocity(0.0, -1.0, 0.0);
        cart.velocityDirty = true;
        world.spawnEntity(cart);
        Betterosc.LOGGER.info("Spawned a cart at {} {} {} in {}", x, y, z, world.getRegistryKey().getValue().toString());
    }
}
