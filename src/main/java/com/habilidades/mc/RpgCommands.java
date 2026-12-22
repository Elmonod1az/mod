package com.habilidades.mc;

import com.habilidades.core.PlayerProgress;
import com.habilidades.core.Skill;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** Comandos auxiliares; la interfaz principal se abre con la tecla K. */
final class RpgCommands {
    static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> add = literal("sumar");
        LiteralArgumentBuilder<ServerCommandSource> sub = literal("restar");
        LiteralArgumentBuilder<ServerCommandSource> xp = literal("xp");
        xp.requires(src -> src.hasPermissionLevel(2));

        for (Skill s : Skill.values()) {
            add.then(literal(s.id()).then(argument("n", IntegerArgumentType.integer(1))
                    .executes(c -> points(c.getSource(), s, IntegerArgumentType.getInteger(c, "n"), true))));
            sub.then(literal(s.id()).then(argument("n", IntegerArgumentType.integer(1))
                    .executes(c -> points(c.getSource(), s, IntegerArgumentType.getInteger(c, "n"), false))));
            xp.then(literal(s.id()).then(argument("n", IntegerArgumentType.integer(1, 1_000_000))
                    .executes(c -> grant(c.getSource(), s, IntegerArgumentType.getInteger(c, "n")))));
        }

        dispatcher.register(literal("rpg")
                .executes(c -> show(c.getSource()))
                .then(add)
                .then(sub)
                .then(literal("reiniciar").executes(c -> {
                    ProgressState state = ProgressState.get(c.getSource().getMinecraftServer());
                    state.player(c.getSource().getPlayer().getUuid()).refundAll();
                    state.markDirty();
                    state.changed.add(c.getSource().getPlayer().getUuid());
                    return show(c.getSource());
                }))
                .then(xp));
    }

    private static int show(ServerCommandSource src) throws CommandSyntaxException {
        PlayerProgress p = ProgressState.get(src.getMinecraftServer()).player(src.getPlayer().getUuid());
        say(src, new TranslatableText("habilidadesrpg.general", p.generalLevel(), p.generalXp(),
                RpgMod.config.generalXpToNext(p.generalLevel()), p.freePoints()));
        for (Skill s : Skill.values()) {
            if (!RpgMod.config.enabled(s)) continue;
            PlayerProgress.SkillData d = p.skill(s);
            say(src, new TranslatableText("habilidadesrpg.line", new TranslatableText("habilidadesrpg.skill." + s.id()),
                    p.effectiveLevel(s, RpgMod.config), d.level(), d.points(), d.xp(),
                    RpgMod.config.skillXpToNext(d.level())));
        }
        return 1;
    }

    private static int points(ServerCommandSource src, Skill s, int n, boolean adding) throws CommandSyntaxException {
        ProgressState state = ProgressState.get(src.getMinecraftServer());
        PlayerProgress p = state.player(src.getPlayer().getUuid());
        boolean ok = adding ? p.allocate(s, n, RpgMod.config) : p.refund(s, n);
        if (ok) {
            state.markDirty();
            state.changed.add(src.getPlayer().getUuid());
        }
        say(src, new TranslatableText(ok ? "habilidadesrpg.ok" : "habilidadesrpg.fail", p.freePoints()));
        return ok ? 1 : 0;
    }

    private static int grant(ServerCommandSource src, Skill s, int n) throws CommandSyntaxException {
        ProgressState state = ProgressState.get(src.getMinecraftServer());
        PlayerProgress p = state.player(src.getPlayer().getUuid());
        boolean ok = p.addXp(s, n, RpgMod.config);
        if (ok) {
            state.markDirty();
            state.changed.add(src.getPlayer().getUuid());
        }
        say(src, new TranslatableText(ok ? "habilidadesrpg.ok" : "habilidadesrpg.fail", p.freePoints()));
        return ok ? 1 : 0;
    }

    private static void say(ServerCommandSource src, Text text) {
        src.sendFeedback(text, false);
    }
}
