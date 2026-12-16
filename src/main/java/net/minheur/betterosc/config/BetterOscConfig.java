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
    public static IConfigEntry<Boolean> debugValue;

    public static void init() {
        ConfigBuilder builder = new ConfigBuilder(Betterosc.MODID, "osc-config", ConfigExtension.YAML, ConfigType.COMMON);

        // def values
        debugValue = builder.defineBoolean("debug", false);

        // ---
        config = builder.build();
    }

}
