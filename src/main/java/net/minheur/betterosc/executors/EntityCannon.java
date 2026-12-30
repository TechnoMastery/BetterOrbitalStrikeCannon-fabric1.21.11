package net.minheur.betterosc.executors;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import static net.minheur.betterosc.executors.ExecutorsHelpers.*;

public final class EntityCannon {

    public static final String TYPE_FIXED = "entity_fixed";
    public static final String TYPE_MOBILE = "entity_mobile";

    public static @NonNull ItemStack create(@Nullable Integer x, @Nullable Integer z, @Nullable RegistryKey<World> world,
                                            int entityAmount, @NonNull EntityType<?> entityType, @Nullable String extraSnbt) {
        checkPositionedArgumentsNullStates(x, z, world);
        ItemStack stack = mkDefaultRod();
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Entity cannon of " + entityType.getName().getLiteralString()));

        NbtCompound nbt = nullableXZNbt(x, z, world, TYPE_MOBILE, TYPE_FIXED);
        nbt.putString("entity", Registries.ENTITY_TYPE.getId(entityType).toString());
        nbt.putInt("amount", entityAmount);
        if (extraSnbt != null) nbt.putString("snbt", extraSnbt);

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }

    public static void spawn(@NonNull ServerPlayerEntity player, int x, int y, int z,
                             int amount, EntityType<?> entityType, @Nullable String extraSnbt) {
        ServerWorld world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        y += 50; // up y | todo: find good value

        // spawn wolves
        for (int i = 0; i < amount; i++) {
            Entity entity = entityType.create(world, null);
            if (entity == null) continue; // assert no null entities
            entity.setPosition(x, y, z);

            if (world.spawnEntity(entity) && extraSnbt != null && server != null) try {
                server.getCommandManager().getDispatcher().execute(
                        "execute as " + entity.getUuidAsString()
                                + " run data merge entity @s " + extraSnbt,
                        server.getCommandSource()
                );
            } catch (CommandSyntaxException ignored) {}
        }
    }

}
