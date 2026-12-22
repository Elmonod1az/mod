package com.habilidades.mc;

import com.habilidades.core.PlayerProgress;
import com.habilidades.core.Skill;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.*;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.StatHandler;
import net.minecraft.stat.Stats;
import net.minecraft.state.property.Properties;
import net.minecraft.tag.BlockTags;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;

import java.util.*;

/** Cómo se gana experiencia y cómo se aplican los bonos pasivos. */
public final class Activities {
    private static final Map<UUID, long[]> baseline = new HashMap<>();
    private static List<Item> gear;
    private static int ticks;

    static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            baseline.remove(handler.player.getUuid());
            Net.sync(handler.player);
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerWorld && player instanceof ServerPlayerEntity) {
                broke((ServerWorld) world, (ServerPlayerEntity) player, pos, state);
            }
        });
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, attacker, killed) -> {
            if (!(attacker instanceof ServerPlayerEntity) || !(killed instanceof Monster)) return;
            ServerPlayerEntity player = (ServerPlayerEntity) attacker;
            long xp = Math.max(2, Math.min(50, (long) (killed.getMaxHealth() / 2)));
            Item hand = player.getMainHandStack().getItem();
            net.minecraft.entity.damage.DamageSource source = killed.getRecentDamageSource();
            Skill skill = null;
            if (source != null && source.isProjectile()) {
                if (source.getSource() instanceof PersistentProjectileEntity && !(source.getSource() instanceof TridentEntity)) {
                    skill = Skill.ARQUERIA;
                }
            } else if (hand instanceof SwordItem) skill = Skill.ESPADAS;
            else if (hand instanceof AxeItem) skill = Skill.HACHAS;
            else if (player.getMainHandStack().isEmpty()) skill = Skill.CUERPO_A_CUERPO;
            if (skill != null) give(player, skill, xp);
            give(player, Skill.DEFENSA, xp / 4);
        });
        ServerTickEvents.END_SERVER_TICK.register(Activities::tick);
    }

    private static void broke(ServerWorld world, ServerPlayerEntity player, BlockPos pos, BlockState state) {
        boolean placed = ProgressState.get(world.getServer()).unplace(world, pos);
        if (player.isCreative()) return;
        Block block = state.getBlock();
        if (block instanceof CropBlock) {
            if (((CropBlock) block).isMature(state)) harvest(world, player, pos, state, Skill.AGRICULTURA_CULTIVOS, 5);
            return;
        }
        if (block == Blocks.NETHER_WART) {
            if (state.get(Properties.AGE_3) == 3) harvest(world, player, pos, state, Skill.AGRICULTURA_CULTIVOS, 5);
            return;
        }
        if (placed) return;
        Item tool = player.getMainHandStack().getItem();
        if (state.isIn(BlockTags.LOGS)) give(player, Skill.TALA, 5);
        else if (state.isIn(BlockTags.FLOWERS) || block == Blocks.BROWN_MUSHROOM || block == Blocks.RED_MUSHROOM) {
            harvest(world, player, pos, state, Skill.HERBORISTERIA, 3);
        } else if (block == Blocks.SUGAR_CANE || block == Blocks.PUMPKIN || block == Blocks.MELON || block == Blocks.CACTUS) {
            harvest(world, player, pos, state, Skill.RECOLECCION_NATURAL, 4);
        } else if (tool instanceof PickaxeItem) {
            int xp = block == Blocks.DIAMOND_ORE || block == Blocks.EMERALD_ORE || block == Blocks.ANCIENT_DEBRIS ? 30
                    : block == Blocks.GOLD_ORE || block == Blocks.LAPIS_ORE || block == Blocks.REDSTONE_ORE ? 15
                    : block == Blocks.IRON_ORE || block == Blocks.NETHER_QUARTZ_ORE || block == Blocks.NETHER_GOLD_ORE ? 10
                    : block == Blocks.COAL_ORE ? 6
                    : block == Blocks.STONE ? 1 : 0;
            give(player, Skill.MINERIA, xp);
        } else if (tool instanceof ShovelItem && (block == Blocks.DIRT || block == Blocks.GRASS_BLOCK
                || block == Blocks.SAND || block == Blocks.GRAVEL || block == Blocks.CLAY || block == Blocks.SOUL_SAND)) {
            give(player, Skill.EXCAVACION, 2);
        }
    }

    /** XP más una probabilidad de hasta el 5 % de botín extra. */
    private static void harvest(ServerWorld world, ServerPlayerEntity player, BlockPos pos, BlockState state, Skill s, int xp) {
        give(player, s, xp);
        if (world.random.nextFloat() < 0.05f * Bonus.of(player, s)) {
            Block.dropStacks(state, world, pos, null, player, player.getMainHandStack());
        }
    }

    static void give(ServerPlayerEntity player, Skill skill, long amount) {
        ProgressState state = ProgressState.get(player.world.getServer());
        PlayerProgress p = state.player(player.getUuid());
        int skillBefore = p.skill(skill).level();
        int generalBefore = p.generalLevel();
        if (!p.addXp(skill, amount, RpgMod.config)) return;
        state.markDirty();
        state.changed.add(player.getUuid());
        int now = p.skill(skill).level();
        if (p.generalLevel() > generalBefore) {
            player.sendMessage(new TranslatableText("habilidadesrpg.up.general", p.generalLevel(), p.freePoints()), true);
            player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.5f, 1f);
        } else if (now > skillBefore) {
            player.sendMessage(new TranslatableText("habilidadesrpg.up.skill",
                    new TranslatableText("habilidadesrpg.skill." + skill.id()), now), true);
        }
    }

    private static void tick(MinecraftServer server) {
        if (++ticks % 20 != 0) return;
        ProgressState state = ProgressState.get(server);
        if (gear == null) {
            gear = new ArrayList<>();
            for (Item item : Registry.ITEM) if (item.isDamageable()) gear.add(item);
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            fromStats(player);
            if (!player.isCreative() && !player.isSpectator()) {
                long region = (long) (player.getBlockPos().getX() >> 7) << 32 ^ ((player.getBlockPos().getZ() >> 7) & 0xffffffffL);
                String key = player.world.getRegistryKey().getValue() + "/" + region;
                if (state.discover(player.getUuid(), key)) give(player, Skill.EXPLORAR, 20);
            }
            PlayerProgress p = state.player(player.getUuid());
            modifier(player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH),
                    UUID.fromString("7a1c3f0e-1b52-4a8e-9a55-2f6f0b6c1a01"),
                    4.0 * Bonus.fraction(p, Skill.VITALIDAD, RpgMod.config), EntityAttributeModifier.Operation.ADDITION);
            modifier(player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED),
                    UUID.fromString("7a1c3f0e-1b52-4a8e-9a55-2f6f0b6c1a02"),
                    0.05 * Bonus.fraction(p, Skill.AGILIDAD, RpgMod.config), EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
            if (state.changed.remove(player.getUuid())) Net.sync(player);
        }
    }

    private static void modifier(EntityAttributeInstance attr, UUID id, double value, EntityAttributeModifier.Operation op) {
        if (attr == null) return;
        EntityAttributeModifier old = attr.getModifier(id);
        if (old != null && old.getValue() == value) return;
        if (old != null) attr.removeModifier(id);
        if (value > 0) attr.addPersistentModifier(new EntityAttributeModifier(id, RpgMod.ID, value, op));
    }

    /** Solo cuenta lo nuevo desde que entró: nada retroactivo. */
    private static void fromStats(ServerPlayerEntity player) {
        StatHandler h = player.getStatHandler();
        long crafted = 0;
        for (Item item : gear) crafted += h.getStat(Stats.CRAFTED.getOrCreateStat(item));
        long[] now = {
                Net.custom(h, Stats.DAMAGE_BLOCKED_BY_SHIELD), Net.custom(h, Stats.FISH_CAUGHT),
                Net.custom(h, Stats.ANIMALS_BRED), Net.custom(h, Stats.ENCHANT_ITEM), crafted,
                (long) Net.custom(h, Stats.SPRINT_ONE_CM) + Net.custom(h, Stats.SWIM_ONE_CM),
                Net.custom(h, Stats.WALK_ONE_CM), Net.custom(h, Stats.JUMP)
        };
        long[] base = baseline.get(player.getUuid());
        if (base == null) { baseline.put(player.getUuid(), now); return; }
        give(player, Skill.DEFENSA, units(now, base, 0, 10));
        give(player, Skill.PESCA, 10 * units(now, base, 1, 1));
        give(player, Skill.GANADERIA, 10 * units(now, base, 2, 1));
        give(player, Skill.ENCANTAMIENTO, 25 * units(now, base, 3, 1));
        give(player, Skill.FABRICACION, 4 * units(now, base, 4, 1));
        long run = units(now, base, 5, 2000);
        long walk = units(now, base, 6, 5000);
        give(player, Skill.AGILIDAD, run + walk + units(now, base, 7, 50));
        give(player, Skill.RESISTENCIA, run + walk);
        give(player, Skill.VITALIDAD, (run + walk) / 2);
    }

    /** Unidades completas avanzadas; el resto queda acumulado. */
    private static long units(long[] now, long[] base, int i, long size) {
        long n = Math.max(0, (now[i] - base[i]) / size);
        base[i] += n * size;
        return n;
    }
}
