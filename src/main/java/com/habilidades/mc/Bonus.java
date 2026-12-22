package com.habilidades.mc;

import com.habilidades.core.PlayerProgress;
import com.habilidades.core.ProgressionConfig;
import com.habilidades.core.Skill;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.function.BiFunction;

/** Fracción 0..1 de bonificación de una habilidad, válida en servidor y cliente. */
public final class Bonus {
    /** La registra el cliente con los datos sincronizados. */
    public static BiFunction<PlayerEntity, Skill, Float> clientProvider = (p, s) -> 0f;

    public static float of(PlayerEntity player, Skill skill) {
        if (player.world.isClient) return clientProvider.apply(player, skill);
        if (!(player instanceof ServerPlayerEntity)) return 0f;
        PlayerProgress p = ProgressState.get(player.world.getServer()).player(player.getUuid());
        return fraction(p, skill, RpgMod.config);
    }

    public static float fraction(PlayerProgress p, Skill s, ProgressionConfig c) {
        return c.enabled(s) ? p.effectiveLevel(s, c) / 100f : 0f;
    }
}
