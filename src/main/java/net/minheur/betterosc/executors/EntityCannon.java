package net.minheur.betterosc.executors;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class EntityCannon {

    public static final String TYPE_FIXED = "entity_fixed";
    public static final String TYPE_MOBILE = "entity_mobile";

    public static void spawn(@NonNull ServerPlayerEntity player, int amount, EntityType<?> entityType, @Nullable String extraSnbt) {
        ServerWorld world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        // todo: handle coords upping
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        // spawn wolves
        for (int i = 0; i < amount; i++) {
            Entity entity = entityType.create(world, null);
            if (entity == null) continue; // assert no null entities
            entity.setPosition(x, y, z);

            if (world.spawnEntity(entity) && extraSnbt != null && server != null) try {
                server.getCommandManager().getDispatcher().execute(
                        "execute as " + entity.getUuidAsString()
                                + " run data merge entity @s {Silent:1b,Glowing:1b}",
                        server.getCommandSource()
                );
            } catch (CommandSyntaxException ignored) {}
        }
    }

}
