package net.minheur.betterosc.config;

import com.daqem.yamlconfig.api.config.ConfigExtension;
import com.daqem.yamlconfig.api.config.ConfigType;
import com.daqem.yamlconfig.api.config.IConfig;
import com.daqem.yamlconfig.api.config.entry.IConfigEntry;
import com.daqem.yamlconfig.impl.config.ConfigBuilder;
import net.minheur.betterosc.Betterosc;

public final class BetterOscConfig {
    public static IConfig config;

    // actual entries
    public static IConfigEntry<Boolean> displayWelcomeMessage;
    // === OSC ===
    public static IConfigEntry<Double> rodCastDelay;

    public static IConfigEntry<Double> railgunDelay;
    public static IConfigEntry<Double> railgunArrowVelocity;
    public static IConfigEntry<Double> railgunSpreadRadius;
    public static IConfigEntry<Integer> railgunStraightAmount;
    public static IConfigEntry<Integer> railgun360Amount;

    public static IConfigEntry<Integer> wolfAmount;

    public static IConfigEntry<Integer> darknessRadius;
    public static IConfigEntry<Integer> darknessDuration;

    public static IConfigEntry<Integer> nukeRingAmount;

    public static IConfigEntry<Integer> pigAmount;
    public static IConfigEntry<Boolean> allowPig;

    public static IConfigEntry<Integer> concentratedTntAmount;

    public static IConfigEntry<Integer> witherSkullAmount;
    public static IConfigEntry<Double> witherMaximumAngle;
    public static IConfigEntry<Float> witherSkullRandomOffset;
    public static IConfigEntry<Double> witherWaveDelay;
    public static IConfigEntry<Integer> witherWavesAmount;

    // === MAFIA ===
    public static IConfigEntry<Boolean> mafiaLeadersTagLeaders;
    public static IConfigEntry<Boolean> immuneMafiaLeaders;

    public static void init() {
        ConfigBuilder builder = new ConfigBuilder(Betterosc.MODID, "osc-config", ConfigExtension.YAML, ConfigType.COMMON);

        // def values
        displayWelcomeMessage = builder.defineBoolean("welcome-message", true)
                .withComments("Weather to display the welcome message to op");
        rodCastDelay = builder.defineDouble("rod-cast-delay", 0.75f)
                .withComments(true, "The time, in seconds, for the rods to activate");

        railgunDelay = builder.defineDouble("railgun-delay", 4f)
                .withComments(true, "The time, in seconds, for the railgun to activate");
        railgunArrowVelocity =  builder.defineDouble("railgun-arrow-velocity", 1500f)
                .withComments(true, "The velocity applied to the railgun's arrows");
        railgunSpreadRadius = builder.defineDouble("railgun-spread-radius", 1.0f)
                .withComments(true, "Default spread multiplier applied to the arrows");
        railgunStraightAmount = builder.defineInteger("railgun-straight-amount", 45)
                .withComments(true, "Amount of arrows in the straight railgun");
        railgun360Amount = builder.defineInteger("railgun-360-amount", 360)
                .withComments(true, "Amount of arrows in the 360 railgun");

        wolfAmount = builder.defineInteger("wolf-amount", 150)
                .withComments(true, "The amount of wolves in a wolf orbital by default");

        darknessRadius = builder.defineInteger("darkness-radius", 25)
                .withComments(true, "The radius, in blocks, the darkness is effective");
        darknessDuration = builder.defineInteger("darkness-duration", 5)
                .withComments(true, "The duration, in seconds, the darkness is effective");

        nukeRingAmount = builder.defineInteger("nuke-ring-amount", 10)
                .withComments(true, "Default amount of rings in a nuke");

        pigAmount = builder.defineInteger("pig-amount", 5000)
                .withComments(true, "The amount of pigs sent in the crash pig");
        allowPig = builder.defineBoolean("allow-pig", true)
                .withComments(true, "If false, the crash pig rods will do nothing.");

        concentratedTntAmount = builder.defineInteger("concentrated-tnts", 50)
                .withComments(true, "The default amount of TNTs in the concentrated shot");

        witherSkullAmount = builder.defineInteger("wither-skull-amount", 1000)
                .withComments(true, "The amount of skulls in the wither skull orbital");
        witherMaximumAngle = builder.defineDouble("wither-maximum-angle", 20.0, 0, 90)
                .withComments(true, true, "The angle defines where will look the highest skulls.",
                        "0 = horizontal, higher values mean lower (more concentrated)");
        witherSkullRandomOffset = builder.defineFloat("wither-skull-random-offset", 2.0f)
                .withComments(true, "Higher value mean more random noise in the skull directions.",
                        "0 turns it off.");
        witherWaveDelay = builder.defineDouble("wither-wave-delay", 5)
                .withComments(true, "The time, in seconds, between two wither waves");
        witherWavesAmount = builder.defineInteger("wither-waves-amount", 1)
                .withComments(true, "The default amount of waves in a payload.");

        mafiaLeadersTagLeaders = builder.defineBoolean("mafia-leaders-to-leaders", false)
                .withComments(true, "Set to true if you wand to allow mafia leaders to tag other players as leaders.");
        immuneMafiaLeaders = builder.defineBoolean("immune-mafia-leaders", true)
                .withComments(true, "Weather the mafia leaders are immune to the invis death");

        // ---
        config = builder.build();
    }

}
