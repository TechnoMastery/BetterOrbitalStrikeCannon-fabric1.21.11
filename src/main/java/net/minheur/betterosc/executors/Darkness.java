package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.ConfigHandler;
import net.minheur.betterosc.UsedItemsState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

public final class Darkness {
    public static final String TYPE = "darkness";

    public static @NonNull ItemStack create(@Nullable Integer radius, @Nullable Integer timeSeconds) {
        ItemStack stack = new ItemStack(Items.FISHING_ROD);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Darkness rod"));
        stack.set(DataComponentTypes.DAMAGE, stack.getMaxDamage() -1);

        NbtCompound nbt = new NbtCompound();
        nbt.putString("uuid", UUID.randomUUID().toString());
        nbt.putString("oc_type", TYPE);

        nbt.putInt("radius", radius == null ? ConfigHandler.getConfig().darknessRadius : radius);
        nbt.putInt("duration", timeSeconds == null ? ConfigHandler.getConfig().darknessDuration : timeSeconds);

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }
    public static @NonNull ItemStack create() {
        return create(null, null);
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

            Integer radius = nbt.getInt("radius").orElse(null);
            Integer duration = nbt.getInt("duration").orElse(null);

            if (radius == null || duration == null) return ActionResult.PASS;

            long delay = (long) (ConfigHandler.getConfig().rodCastDelay * 1000.0f);
            server.execute(() -> new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    server.execute(() -> apply(player, radius, duration));
                }
            }, delay));

            return ActionResult.PASS;
        } else {
            usedItemsState.unmarkCasted(itemUUID);
            Betterosc.breakOrbitalCallItem(player, hand, stack);
            return ActionResult.SUCCESS;
        }
    }

    public static void apply(ServerPlayerEntity user, int radius, int duration) {
        for (ServerPlayerEntity player : user.getEntityWorld().getPlayers()) {
            if (player == user) continue;

            if (player.squaredDistanceTo(user) <= radius * radius)
                player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.DARKNESS,
                        duration * 20,
                        0
                ));
        }
    }

}
