package com.habilidades.mc;

import com.habilidades.core.ProgressionConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;

public final class RpgMod implements ModInitializer {
    public static final String ID = "habilidadesrpg";
    static ProgressionConfig config = new ProgressionConfig();

    @Override
    public void onInitialize() {
        try {
            config = ProgressionConfig.load(FabricLoader.getInstance().getConfigDir().resolve(ID + ".properties"));
        } catch (IOException | IllegalArgumentException e) {
            LogManager.getLogger(ID).error("Config ilegible; se usan los valores por defecto", e);
        }
        Net.registerServer();
        Activities.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, dedicated) -> RpgCommands.register(dispatcher));
    }
}
