package net.minheur.betterosc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minheur.betterosc.mafia.MafiaCommands;
import net.minheur.betterosc.plugin.DefaultRecipesHandler;
import net.minheur.betterosc.plugin.CommandCrafterPlugin;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.atomic.AtomicBoolean;

public final class Betterosc implements ModInitializer {

    public static final String MODID = "betterosc";

    public static final AtomicBoolean isCommandCrafterModPresent = new AtomicBoolean(false);

    @Override
    public void onInitialize() {
        ConfigHandler.load();
        UsedItemsHandler.load();

        if (FabricLoader.getInstance().isModLoaded("craftbycommands")) isCommandCrafterModPresent.set(true);

        if (isCommandCrafterModPresent.get()) {
            DefaultRecipesHandler.checkAndCreate();
            new CommandCrafterPlugin();
        }

        ExecutorHandler.registerUsage();
        ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> {
            ConfigHandler.save();
            UsedItemsHandler.save();
        });

        CommandRegister.register();
        MafiaCommands.register();

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!server.getPlayerManager().isOperator(handler.player.getPlayerConfigEntry()) || !ConfigHandler.getConfig().displayWelcomeMessage)
                return; // no message
            // else send message depending on installed mods:
            ServerPlayerEntity player = handler.player;
            server.execute(() -> {
                player.sendMessage(Text.literal("Thank you for using BetterOSC !"));
                player.sendMessage(Text.literal("You can disable this message in the config."));
                if (!(FabricLoader.getInstance().isModLoaded("craftbycommands")
                        || FabricLoader.getInstance().isModLoaded("itemtanks"))) {
                    player.sendMessage(Text.literal("The BetterOSC team recommends installing these mods (integrated for a better gameplay):"));
                    if (!FabricLoader.getInstance().isModLoaded("craftbycommands"))
                        player.sendMessage(Text.literal("- CraftByCommands (or CommandCrafter) by minheur2000"));
                    if (!FabricLoader.getInstance().isModLoaded("itemtanks"))
                        player.sendMessage(Text.literal("- ItemTanks by minheur2000"));
                }
            });
        });
    }

    public static void breakOrbitalCallItem(@NonNull ServerPlayerEntity player, Hand hand, @NonNull ItemStack stack) {
        player.sendEquipmentBreakStatus(stack.getItem(), hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        if (hand == Hand.MAIN_HAND) {
            player.getInventory().setStack(player.getInventory().getSlotWithStack(stack), ItemStack.EMPTY);
        } else {
            player.getInventory().setStack(player.getInventory().size() - 1, ItemStack.EMPTY);
        }

    }
}
