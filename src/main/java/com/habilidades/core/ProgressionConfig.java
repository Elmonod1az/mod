package com.habilidades.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class ProgressionConfig {
    public int maxLevel = 100;
    public int pointsPerLevel = 1;
    /** XP para pasar de nivel L: base + lineal*L + cuadratico*L*L */
    public double skillBase = 50, skillLinear = 10, skillQuadratic = 0.5;
    public double generalBase = 100, generalLinear = 25;
    public double generalXpShare = 0.5;
    private final Map<Skill, Double> multiplier = new EnumMap<>(Skill.class);
    private final Set<Skill> disabled = EnumSet.noneOf(Skill.class);

    public double multiplier(Skill s) { return multiplier.getOrDefault(s, 1.0); }
    public boolean enabled(Skill s) { return !disabled.contains(s); }
    public void setEnabled(Skill s, boolean on) { if (on) disabled.remove(s); else disabled.add(s); }

    public long skillXpToNext(int level) {
        return Math.max(1, Math.round(skillBase + skillLinear * level + skillQuadratic * level * level));
    }

    public long generalXpToNext(int level) {
        return Math.max(1, Math.round(generalBase + generalLinear * level));
    }

    /** Lee el archivo (si existe), corrige valores fuera de rango y lo reescribe completo. */
    public static ProgressionConfig load(Path file) throws IOException {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { p.load(r); }
        }
        ProgressionConfig c = new ProgressionConfig();
        c.maxLevel = (int) num(p, "max_level", c.maxLevel, 1, 100);
        c.pointsPerLevel = (int) num(p, "points_per_general_level", c.pointsPerLevel, 0, 20);
        c.skillBase = num(p, "skill_curve_base", c.skillBase, 1, 1e6);
        c.skillLinear = num(p, "skill_curve_linear", c.skillLinear, 0, 1e5);
        c.skillQuadratic = num(p, "skill_curve_quadratic", c.skillQuadratic, 0, 1e4);
        c.generalBase = num(p, "general_curve_base", c.generalBase, 1, 1e6);
        c.generalLinear = num(p, "general_curve_linear", c.generalLinear, 0, 1e5);
        c.generalXpShare = num(p, "general_xp_share", c.generalXpShare, 0, 10);
        for (Skill s : Skill.values()) {
            c.multiplier.put(s, num(p, s.id() + ".xp_multiplier", 1, 0, 100));
            c.setEnabled(s, !"false".equalsIgnoreCase(p.getProperty(s.id() + ".enabled", "true").trim()));
        }

        Properties out = new Properties();
        out.setProperty("max_level", "" + c.maxLevel);
        out.setProperty("points_per_general_level", "" + c.pointsPerLevel);
        out.setProperty("skill_curve_base", "" + c.skillBase);
        out.setProperty("skill_curve_linear", "" + c.skillLinear);
        out.setProperty("skill_curve_quadratic", "" + c.skillQuadratic);
        out.setProperty("general_curve_base", "" + c.generalBase);
        out.setProperty("general_curve_linear", "" + c.generalLinear);
        out.setProperty("general_xp_share", "" + c.generalXpShare);
        for (Skill s : Skill.values()) {
            out.setProperty(s.id() + ".xp_multiplier", "" + c.multiplier(s));
            out.setProperty(s.id() + ".enabled", "" + c.enabled(s));
        }
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { out.store(w, "Habilidades RPG"); }
        return c;
    }

    private static double num(Properties p, String key, double def, double min, double max) {
        try {
            double v = Double.parseDouble(p.getProperty(key, "" + def).trim());
            return Double.isNaN(v) ? def : Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
