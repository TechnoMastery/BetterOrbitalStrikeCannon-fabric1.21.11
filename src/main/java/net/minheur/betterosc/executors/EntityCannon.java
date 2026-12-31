package net.minheur.betterosc.executors;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageSources;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.config.BetterOscConfig;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

import static net.minheur.betterosc.executors.ExecutorsHelpers.*;

public final class EntityCannon {

    public static final String TYPE_FIXED = "entity_fixed";
    public static final String TYPE_MOBILE = "entity_mobile";

    public static @NonNull ItemStack create(@Nullable Integer x, @Nullable Integer z, @Nullable RegistryKey<World> world,
                                            int entityAmount, @NonNull EntityType<?> entityType, @Nullable String extraSnbt) {
        checkPositionedArgumentsNullStates(x, z, world);
        ItemStack stack = mkDefaultRod();
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Entity cannon of " +
                Text.translatable(entityType.getTranslationKey()).getString()));

        NbtCompound nbt = nullableXZNbt(x, z, world, TYPE_MOBILE, TYPE_FIXED);
        nbt.putString("entity", Registries.ENTITY_TYPE.getId(entityType).toString());
        nbt.putInt("amount", entityAmount);
        if (extraSnbt != null) nbt.putString("snbt", extraSnbt);

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }

    public static ActionResult handle(@NonNull ServerPlayerEntity player, UUID itemUUID, NbtCompound nbt, Hand hand, ItemStack stack) {
        return ExecutorsHelpers.handle(player, itemUUID, nbt, hand, stack, new Handle() {
            @Override
            protected Optional<ActionResult> execute() {
                ResultXZDim resultXZDim = getXZDim(nbt, world, player);
                if (resultXZDim.returnsPass()) return Optional.of(ActionResult.PASS);
                int x = resultXZDim.x(), z = resultXZDim.z();
                ServerWorld targetWorld = resultXZDim.targetWorld();

                int amount = nbt.getInt("amount").orElseThrow();
                String snbt = nbt.getString("snbt").orElse(null);
                String entityTypeStr = nbt.getString("entity").orElseThrow();
                Identifier entityTypeId = Identifier.tryParse(entityTypeStr);
                if (entityTypeId == null) return Optional.of(ActionResult.PASS);
                EntityType<?> entityType = Registries.ENTITY_TYPE.get(entityTypeId);

                long delay = (long) (BetterOscConfig.rodCastDelay.get() * 1000.0f);

                server.execute(() -> new Timer().schedule(new TimerTask() {
                    @Override
                    public void run() {
                        server.execute(() -> spawn(targetWorld, x, z, amount, entityType, snbt));
                    }
                }, delay));
                return Optional.empty();
            }
        });
    }

    public static void spawn(@NonNull ServerWorld world, int x, int z,
                             int amount, EntityType<?> entityType, @Nullable String extraSnbt) {
        MinecraftServer server = world.getServer();
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z)+ 20; // up y

        // spawn entities
        int success = 0, failed = 0;
        for (int i = 0; i < amount; i++) {
            Entity entity = entityType.spawn(world, BlockPos.ofFloored(x, y, z), SpawnReason.COMMAND);
            if (entity == null) continue; // assert no null entities
            entity.setPosition(x, y, z);

            // small random velocity
            double angle = world.getRandom().nextDouble() * Math.PI * 2;
            double speed = 0.05 + world.getRandom().nextDouble() * 0.05;

            entity.setVelocity(
                    Math.cos(angle) * speed,
                    0.0,
                    Math.sin(angle) * speed
            );

            // if (!world.spawnEntity(entity)) { continue; }
            entity.damage(world, world.getDamageSources().cramming(), 0.01f);

            if (extraSnbt != null && server != null) try {
                server.getCommandManager().getDispatcher().execute(
                        "execute as " + entity.getUuidAsString()
                                + " run data merge entity @s " + extraSnbt,
                        server.getCommandSource()
                );
            } catch (CommandSyntaxException ignored) {}
            Betterosc.LOGGER.info("Spawned {} {} at {} {} in {}", amount, Registries.ENTITY_TYPE.getId(entityType),
                    x, z, world.getRegistryKey().getValue().toString());
        }
    }

}
