package dev.sableguard;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * Removes Veil's Sodium fluid-renderer mixin (Veil is bundled inside Sable) when Sodium is installed. Before this fix
 * existed the entry was deleted by hand from {@code veil.neoforge.mixins.json} inside the Sable jar.
 *
 * <p>Runs from {@link SableVersionGate#onLoad}, i.e. before {@link dev.sableguard.fix.FixRegistry} is loaded, so the
 * on/off switch is read straight from {@code config/sableguard/fixes.json} (missing file or entry means enabled).
 */
public final class VeilSodiumFluidMixinCancel {
    public static final String ID = "veil-sodium-fluid-mixin-cancel";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CONFIG = "veil.neoforge.mixins.json";
    private static final String MIXIN = "compat.sodium.DefaultFluidRendererMixin";

    private static boolean done;

    private VeilSodiumFluidMixinCancel() {
    }

    /** Idempotent: the gate's {@code onLoad} runs once per SableGuard mixin config. */
    static synchronized void apply(final Set<String> loadedMods) {
        if (done) {
            return;
        }
        done = true;
        if (!loadedMods.contains("sodium")) {
            return;
        }
        if (!enabledInConfig()) {
            LOGGER.info("[SableGuard] Fix '{}' is disabled in config/sableguard/fixes.json; Veil's {} stays active.", ID, MIXIN);
            return;
        }
        MixinCanceller.cancel(CONFIG, MIXIN);
    }

    private static boolean enabledInConfig() {
        final Path file = FMLPaths.CONFIGDIR.get().resolve("sableguard").resolve("fixes.json");
        if (!Files.exists(file)) {
            return true;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            final JsonObject fixes = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("fixes");
            final JsonObject fix = fixes == null ? null : fixes.getAsJsonObject(ID);
            final JsonElement enabled = fix == null ? null : fix.get("enabled");
            return enabled == null || enabled.getAsBoolean();
        } catch (final IOException | RuntimeException e) {
            LOGGER.warn("[SableGuard] Could not read '{}' from config/sableguard/fixes.json; using the default (enabled)", ID, e);
            return true;
        }
    }
}
