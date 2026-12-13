package org.spongepowered.asm.mixin.transformer;

import org.spongepowered.asm.mixin.extensibility.IMixinConfig;

import java.util.HashMap;
import java.util.Map;

public class Config {
    private static final Map<String, Config> allConfigs = new HashMap<>();

    public IMixinConfig getConfig() {
        return null;
    }
}
