package com.habilidades.mc;

import com.habilidades.core.PlayerProgress;
import com.habilidades.core.Skill;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.StatHandler;
import net.minecraft.stat.Stats;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.block.Block;

public final class Net {
    public static final Identifier SYNC = new Identifier(RpgMod.ID, "sync");
    public static final Identifier STATS = new Identifier(RpgMod.ID, "stats");
    public static final Identifier POINTS = new Identifier(RpgMod.ID, "points");
    public static final Identifier REQUEST = new Identifier(RpgMod.ID, "request");
    public static final int STAT_COUNT = 10;

    static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(POINTS, (server, player, handler, buf, sender) -> {
            int index = buf.readVarInt();
            int delta = buf.readVarInt();
            server.execute(() -> {
                if (index < 0 || index >= Skill.values().length || delta == 0 || Math.abs(delta) > 100) return;
                ProgressState state = ProgressState.get(server);
                PlayerProgress p = state.player(player.getUuid());
                Skill s = Skill.values()[index];
                boolean changed = false;
                // con Mayús se piden 10: se aplica lo que se pueda, de uno en uno
                for (int i = 0; i < Math.abs(delta); i++) {
                    boolean ok = delta > 0 ? p.allocate(s, 1, RpgMod.config) : p.refund(s, 1);
                    if (!ok) break;
                    changed = true;
                }
                if (changed) state.markDirty();
                sync(player);
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(REQUEST, (server, player, handler, buf, sender) ->
                server.execute(() -> {
                    sync(player);
                    stats(player);
                }));
    }

    static void sync(ServerPlayerEntity player) {
        PlayerProgress p = ProgressState.get(player.world.getServer()).player(player.getUuid());
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(RpgMod.config.maxLevel);
        b.writeDouble(RpgMod.config.skillBase);
        b.writeDouble(RpgMod.config.skillLinear);
        b.writeDouble(RpgMod.config.skillQuadratic);
        b.writeDouble(RpgMod.config.generalBase);
        b.writeDouble(RpgMod.config.generalLinear);
        b.writeVarInt(p.generalLevel());
        b.writeVarLong(p.generalXp());
        b.writeVarInt(p.freePoints());
        for (Skill s : Skill.values()) {
            b.writeBoolean(RpgMod.config.enabled(s));
            b.writeVarInt(p.skill(s).level());
            b.writeVarLong(p.skill(s).xp());
            b.writeVarInt(p.skill(s).points());
        }
        ServerPlayNetworking.send(player, SYNC, b);
    }

    /** Estadísticas vanilla: incluyen lo jugado antes de instalar el mod. */
    private static void stats(ServerPlayerEntity player) {
        StatHandler h = player.getStatHandler();
        long mined = 0, crafted = 0;
        for (Block block : Registry.BLOCK) mined += h.getStat(Stats.MINED.getOrCreateStat(block));
        for (Item item : Registry.ITEM) crafted += h.getStat(Stats.CRAFTED.getOrCreateStat(item));
        long cm = (long) custom(h, Stats.WALK_ONE_CM) + custom(h, Stats.SPRINT_ONE_CM) + custom(h, Stats.SWIM_ONE_CM);
        long[] values = {
                mined, crafted, custom(h, Stats.MOB_KILLS), custom(h, Stats.FISH_CAUGHT),
                custom(h, Stats.ANIMALS_BRED), custom(h, Stats.ENCHANT_ITEM), cm / 100,
                custom(h, Stats.JUMP), custom(h, Stats.DEATHS),
                ProgressState.get(player.world.getServer()).regions(player.getUuid())
        };
        PacketByteBuf b = PacketByteBufs.create();
        for (long v : values) b.writeVarLong(v);
        ServerPlayNetworking.send(player, STATS, b);
    }

    static int custom(StatHandler h, Identifier stat) {
        return h.getStat(Stats.CUSTOM.getOrCreateStat(stat));
    }
}
