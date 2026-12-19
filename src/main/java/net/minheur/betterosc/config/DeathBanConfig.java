package net.minheur.betterosc.config;

import com.daqem.yamlconfig.api.config.ConfigExtension;
import com.daqem.yamlconfig.api.config.ConfigType;
import com.daqem.yamlconfig.api.config.IConfig;
import com.daqem.yamlconfig.api.config.entry.IConfigEntry;
import com.daqem.yamlconfig.api.config.entry.IEnumConfigEntry;
import com.daqem.yamlconfig.impl.config.ConfigBuilder;
import net.minheur.betterosc.Betterosc;
import net.minheur.betterosc.deathban.DeathBanType;

public final class DeathBanConfig {

    public static IConfig config;

    // actual entries
    public static IConfigEntry<Boolean> enable;
    public static IConfigEntry<Boolean> playDeathSound;

    public static IEnumConfigEntry<DeathBanType> opBanType;
    public static IConfigEntry<Long> opBanDuration;

    public static IEnumConfigEntry<DeathBanType> taggedBanType;
    public static IConfigEntry<Long> taggedBanDuration;

    public static IEnumConfigEntry<DeathBanType> basicBanType;
    public static IConfigEntry<Long> basicBanDuration;

    public static void init() {
        ConfigBuilder builder = new ConfigBuilder(Betterosc.MODID, "death-ban", ConfigExtension.YAML, ConfigType.COMMON);

        enable = builder.defineBoolean("enable", false)
                .withComments(true, "Weather the deathban is enabled");
        playDeathSound = builder.defineBoolean("play-death-sound", true)
                .withComments(true, "Weather to play the Wither spawn sound on someone's death",
                        "Only relevant if enable is true");

        opBanType = (IEnumConfigEntry<DeathBanType>) builder.defineEnum("op-ban-type", DeathBanType.SPECTATOR, DeathBanType.class)
                .withComments(true, true, "What should happen when an opped player dies.");
        opBanDuration = builder.defineLong("op-ban-duration", 3600, 1, Integer.MAX_VALUE)
                .withComments(true, true, "The time opped players are banned for, in seconds",
                        "Only relevant if op-ban-type is set to DURATION");

        taggedBanType = (IEnumConfigEntry<DeathBanType>) builder.defineEnum("tagged-ban-type", DeathBanType.SPECTATOR, DeathBanType.class)
                .withComments(true, true, "What should happen when a tagged player dies.");
        taggedBanDuration = builder.defineLong("tagged-ban-duration", 3600, 1, Integer.MAX_VALUE)
                .withComments(true, true, "The time tagged players are banned for, in seconds",
                        "Only relevant if tagged-ban-type is set to DURATION");

        basicBanType = (IEnumConfigEntry<DeathBanType>) builder.defineEnum("basic-ban-type", DeathBanType.BAN, DeathBanType.class)
                .withComments(true, true, "What should happen when a normal player dies.");
        basicBanDuration = builder.defineLong("basic-ban-duration", 3600, 1, Integer.MAX_VALUE)
                .withComments(true, true, "The time normal players are banned for, in seconds",
                        "Only relevant if basic-ban-type is set to DURATION");

        config = builder.build();
    }

}
