package com.habilidades.mc;

import com.habilidades.core.PlayerProgress;
import com.habilidades.core.Skill;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Datos de todos los jugadores, en world/data/habilidadesrpg.dat (sobreviven a la muerte). */
public final class ProgressState extends PersistentState {
    private final Map<UUID, PlayerProgress> players = new HashMap<>();

    /** Jugadores pendientes de sincronizar. */
    final Set<UUID> changed = new HashSet<>();
    private final Set<String> placed = new HashSet<>();
    private final Map<UUID, Set<String>> discovered = new HashMap<>();

    public void place(ServerWorld world, BlockPos pos) {
        if (placed.add(key(world, pos))) markDirty();
    }

    boolean unplace(ServerWorld world, BlockPos pos) {
        boolean was = placed.remove(key(world, pos));
        if (was) markDirty();
        return was;
    }

    private static String key(ServerWorld world, BlockPos pos) {
        return world.getRegistryKey().getValue() + "/" + pos.asLong();
    }

    boolean discover(UUID id, String region) {
        boolean added = discovered.computeIfAbsent(id, k -> new HashSet<>()).add(region);
        if (added) markDirty();
        return added;
    }

    int regions(UUID id) {
        return discovered.containsKey(id) ? discovered.get(id).size() : 0;
    }

    private ProgressState() { super(RpgMod.ID); }

    public static ProgressState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(ProgressState::new, RpgMod.ID);
    }

    PlayerProgress player(UUID id) {
        return players.computeIfAbsent(id, k -> new PlayerProgress());
    }

    @Override
    public void fromTag(NbtCompound tag) {
        players.clear();
        placed.clear();
        discovered.clear();
        placed.addAll(tag.getCompound("placed").getKeys());
        NbtCompound places = tag.getCompound("discovered");
        for (String key : places.getKeys()) {
            try { discovered.put(UUID.fromString(key), new HashSet<>(places.getCompound(key).getKeys())); }
            catch (IllegalArgumentException ignored) { }
        }
        NbtCompound all = tag.getCompound("players");
        for (String key : all.getKeys()) {
            UUID id;
            try { id = UUID.fromString(key); } catch (IllegalArgumentException e) { continue; }
            NbtCompound t = all.getCompound(key);
            PlayerProgress p = player(id);
            p.restoreGeneral(t.getInt("level"), t.getLong("xp"), t.getInt("points"));
            NbtCompound skills = t.getCompound("skills");
            for (Skill s : Skill.values()) {
                NbtCompound d = skills.getCompound(s.id());
                p.restoreSkill(s, d.getInt("level"), d.getLong("xp"), d.getInt("points"), RpgMod.config);
            }
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound tag) {
        NbtCompound all = new NbtCompound();
        players.forEach((id, p) -> {
            NbtCompound t = new NbtCompound();
            t.putInt("level", p.generalLevel());
            t.putLong("xp", p.generalXp());
            t.putInt("points", p.freePoints());
            NbtCompound skills = new NbtCompound();
            for (Skill s : Skill.values()) {
                NbtCompound d = new NbtCompound();
                d.putInt("level", p.skill(s).level());
                d.putLong("xp", p.skill(s).xp());
                d.putInt("points", p.skill(s).points());
                skills.put(s.id(), d);
            }
            t.put("skills", skills);
            all.put(id.toString(), t);
        });
        NbtCompound blocks = new NbtCompound();
        for (String key : placed) blocks.putBoolean(key, true);
        tag.put("placed", blocks);
        NbtCompound places = new NbtCompound();
        discovered.forEach((id, set) -> {
            NbtCompound c = new NbtCompound();
            for (String key : set) c.putBoolean(key, true);
            places.put(id.toString(), c);
        });
        tag.put("discovered", places);
        tag.putInt("dataVersion", 2);
        tag.put("players", all);
        return tag;
    }
}
