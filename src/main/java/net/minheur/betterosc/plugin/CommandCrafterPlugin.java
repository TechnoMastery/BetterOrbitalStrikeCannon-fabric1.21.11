package net.minheur.betterosc.plugin;

import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.ExecutorHandler;
import net.minheur.betterosc.executors.*;
import net.minheur.commandcrafter.misc.Registry;
import net.minheur.commandcrafter.recipes.Recipe;
import org.jetbrains.annotations.Contract;

public class CommandCrafterPlugin {

    public CommandCrafterPlugin() { // instantiate to call plugin-only code - if dep not present + instantiate = crash
        Registry.registerExecutor(Betterosc.MODID, this::mkFromResultContainer); // register pi creator
    }

    @Contract("null, _ -> fail; _, null -> fail")
    public ItemStack mkFromResultContainer(Recipe.ResultContainer result, ServerPlayerEntity crafter) {
        // handle null and default stack
        if (result == null) throw new IllegalArgumentException("Can't create result for null result container!");
        if (result.getIsByStack()) return result.getAsStack();

        if (crafter == null) throw new IllegalArgumentException("Can't have a null crafter player!");

        return ExecutorHandler.make(crafter, result.getId(), result.getExtra());
    }

}
