package net.minheur.betterosc.mafia;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;

public final class MafiaInvisHandler {

    @Contract(value = " -> new", pure = true)
    public static @NonNull StatusEffectInstance getStartupInvisEffect() {
        return new StatusEffectInstance(StatusEffects.INVISIBILITY, 18000); // 15 min of free invis
    }

}
