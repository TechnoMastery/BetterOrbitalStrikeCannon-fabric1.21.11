package net.minheur.betterosc.executors;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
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

        nbt.putInt("radius", radius == null ? BetterOscConfig.darknessRadius.get() : radius);
        nbt.putInt("duration", timeSeconds == null ? BetterOscConfig.darknessDuration.get() : timeSeconds);

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }
    public static @NonNull ItemStack create() {
        return create(null, null);
    }

    public static ActionResult handle(@NonNull ServerPlayerEntity player, UUID itemUUID, NbtCompound nbt, Hand hand, ItemStack stack) {
        return ExecutorsHelpers.handle(player, itemUUID, nbt, hand, stack, new ExecutorsHelpers.Handle() {
            @Override
            protected Optional<ActionResult> execute() {
                Integer radius = nbt.getInt("radius").orElse(null);
                Integer duration = nbt.getInt("duration").orElse(null);

                if (radius == null || duration == null) return Optional.of(ActionResult.PASS);

                long delay = (long) (BetterOscConfig.rodCastDelay.get() * 1000.0f);
                server.execute(() -> new Timer().schedule(new TimerTask() {
                    @Override
                    public void run() {
                        server.execute(() -> applyDarkness(player, radius, duration));
                    }
                }, delay));
                return Optional.empty();
            }
        });
    }

    public static void applyDarkness(@NonNull ServerPlayerEntity user, int radius, int duration) {
        int targeted = 0;
        for (ServerPlayerEntity player : user.getEntityWorld().getPlayers()) {
            if (player == user) continue;
            targeted++;

            if (player.squaredDistanceTo(user) <= radius * radius)
                player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.DARKNESS,
                        duration * 20,
                        0
                ));
        }
        Betterosc.LOGGER.info("Applied darkness at {} to {} players for {} seconds", user.getName().toString(),
                targeted, duration);
    }

}
