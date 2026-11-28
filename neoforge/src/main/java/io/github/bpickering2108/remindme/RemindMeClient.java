package io.github.bpickering2108.remindme;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import io.github.bpickering2108.remindme.client.ClientSetup;
import io.github.bpickering2108.remindme.core.RemindMeCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Client entry point. The {@code dist = Dist.CLIENT} restriction means this
 * class is never loaded on a dedicated server, so the mod does nothing there.
 */
@Mod(value = RemindMeCore.MOD_ID, dist = Dist.CLIENT)
public final class RemindMeClient {

    public static final Logger LOGGER = LogUtils.getLogger();

    public RemindMeClient(ModContainer container) {
        try {
            String version = container.getModInfo().getVersion().toString();
            LOGGER.info(RemindMeCore.startupMessage(version));
            ClientSetup.start(container.getEventBus());
        } catch (RuntimeException | LinkageError e) {
            // Failure policy: never crash the game. Log once and carry on.
            LOGGER.error("{} failed during start-up and will stay inactive", RemindMeCore.MOD_NAME, e);
        }
    }
}
