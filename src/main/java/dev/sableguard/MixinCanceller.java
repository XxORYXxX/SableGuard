package dev.sableguard;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.transformer.Config;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Removes a single mixin from another mod's mixin config before Mixin prepares it, so a broken third-party mixin can
 * be disabled without editing that mod's jar.
 *
 * <p>Must run from {@code IMixinConfigPlugin.onLoad}: Mixin selects every pending config (calling each plugin's
 * {@code onLoad}) before it prepares any of them, so the target config still holds its raw class-name lists. Mixin
 * has no public API for this, hence the reflection; every failure is logged and ignored so the game still starts.
 */
final class MixinCanceller {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] CLASS_LISTS = {"mixinClasses", "mixinClassesClient", "mixinClassesServer"};

    private MixinCanceller() {
    }

    /**
     * @param configName file name of the target config, e.g. {@code create_biotech.mixins.json}
     * @param mixinName  entry as written in that config, relative to its package, e.g. {@code client.FooMixin}
     * @return whether the entry was found and removed
     */
    static boolean cancel(final String configName, final String mixinName) {
        try {
            final IMixinConfig config = findConfig(configName);
            if (config == null) {
                LOGGER.warn("[SableGuard] Mixin config {} not found; {} was not cancelled", configName, mixinName);
                return false;
            }
            boolean removed = false;
            for (final String listName : CLASS_LISTS) {
                removed |= removeFrom(config, listName, mixinName);
            }
            if (removed) {
                LOGGER.info("[SableGuard] Cancelled mixin {} from {}", mixinName, configName);
            } else {
                LOGGER.warn("[SableGuard] Mixin {} not present in {}; nothing cancelled", mixinName, configName);
            }
            return removed;
        } catch (final ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[SableGuard] Could not cancel mixin {} from {}", mixinName, configName, e);
            return false;
        }
    }

    private static IMixinConfig findConfig(final String configName) throws ReflectiveOperationException {
        final Field allConfigs = Config.class.getDeclaredField("allConfigs");
        allConfigs.setAccessible(true);
        @SuppressWarnings("unchecked")
        final Map<String, Config> configs = (Map<String, Config>) allConfigs.get(null);
        final Config handle = configs.get(configName);
        return handle == null ? null : handle.getConfig();
    }

    private static boolean removeFrom(final IMixinConfig config, final String listName, final String mixinName)
            throws ReflectiveOperationException {
        final Field field = config.getClass().getDeclaredField(listName);
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        final List<String> classes = (List<String>) field.get(config);
        if (classes == null || !classes.contains(mixinName)) {
            return false;
        }
        final List<String> remaining = new ArrayList<>(classes);
        remaining.remove(mixinName);
        field.set(config, remaining);
        return true;
    }
}
