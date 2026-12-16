package net.minheur.betterosc.config;

import com.daqem.yamlconfig.api.config.ConfigExtension;
import com.daqem.yamlconfig.api.config.ConfigType;
import com.daqem.yamlconfig.api.config.IConfig;
import com.daqem.yamlconfig.api.config.entry.IConfigEntry;
import com.daqem.yamlconfig.api.config.entry.IEnumConfigEntry;
import com.daqem.yamlconfig.impl.config.ConfigBuilder;
import net.minheur.betterosc.Betterosc;

public final class DeathBanConfig {

    public static IConfig config;

    // actual entries
    public static IConfigEntry<Boolean> enable;

    public static IEnumConfigEntry<DeathBanType> opBanType;
    public static IConfigEntry<Integer> opBanDuration;

    public static IEnumConfigEntry<DeathBanType> taggedBanType;
    public static IConfigEntry<Integer> taggedBanDuration;

    public static IEnumConfigEntry<DeathBanType> basicBanType;
    public static IConfigEntry<Integer> basicBanDuration;

    public static void init() {
        ConfigBuilder builder = new ConfigBuilder(Betterosc.MODID, "death-ban", ConfigExtension.YAML, ConfigType.COMMON);

        config = builder.build();
    }

}
