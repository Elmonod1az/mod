package com.habilidades.client;

import com.habilidades.core.Category;
import com.habilidades.core.PlayerProgress;
import com.habilidades.core.Skill;
import com.habilidades.mc.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** Panel de personaje a la izquierda, secciones y cuadrícula de habilidades a la derecha. */
final class RpgScreen extends Screen {
    private static final int LEFT = 96, RIGHT = 216, H = 190, PURPLE = 0xFF9B4DCA, DARK = 0xFF373737, WHITE = 0xFFFFFF;
    private static final String[] SECTIONS = {"personaje", "habilidades", "progresion", "informacion"};
    private static final Item[] CATEGORY_ICONS = {Items.IRON_SWORD, Items.IRON_PICKAXE, Items.WHEAT,
            Items.COOKED_BEEF, Items.BOOK, Items.COMPASS};
    // mismo orden que el enum Skill
    private static final Item[] ICONS = {Items.DIAMOND_SWORD, Items.IRON_AXE, Items.BOW, Items.SHIELD, Items.LEATHER,
            Items.IRON_PICKAXE, Items.IRON_SHOVEL, Items.OAK_LOG, Items.SUGAR_CANE,
            Items.WHEAT, Items.EGG, Items.FISHING_ROD, Items.POPPY,
            Items.BREAD, Items.GOLDEN_APPLE, Items.FEATHER,
            Items.CRAFTING_TABLE, Items.BREWING_STAND, Items.ENCHANTING_TABLE, Items.FILLED_MAP};
    private static int section = 1, category = 0;

    RpgScreen() { super(new TranslatableText("habilidadesrpg.title")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private int x0() { return (width - LEFT - 4 - RIGHT) / 2; }
    private int y0() { return (height - H) / 2; }
    private int rx() { return x0() + LEFT + 4; }

    private static TranslatableText t(String key, Object... args) { return new TranslatableText("habilidadesrpg." + key, args); }

    private void text(MatrixStack m, Text text, int x, int y, int color) {
        textRenderer.draw(m, text, x, y, color);
    }

    private void panel(MatrixStack m, int x, int y, int w, int h) {
        fill(m, x, y, x + w, y + h, 0xFF000000);
        fill(m, x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        fill(m, x + 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        fill(m, x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    private void bar(MatrixStack m, int x, int y, int w, long value, long max) {
        fill(m, x, y, x + w, y + 4, 0xFF1A1A1A);
        int filled = max <= 0 ? 0 : (int) Math.min(w, w * value / max);
        fill(m, x, y, x + filled, y + 4, PURPLE);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(MatrixStack m, int mouseX, int mouseY, float delta) {
        renderBackground(m);
        PlayerProgress p = RpgClient.progress;
        List<Text> tip = new ArrayList<>();
        int x = x0(), y = y0(), rx = rx();

        panel(m, x, y, LEFT, H);
        fill(m, x + 8, y + 8, x + LEFT - 8, y + 118, 0xFF000000);
        InventoryScreen.drawEntity(x + LEFT / 2, y + 110, 45, x + LEFT / 2 - mouseX, y + 40 - mouseY, client.player);
        fill(m, x + 8, y + 124, x + LEFT - 8, y + 152, DARK);
        text(m, t("level", p.generalLevel()), x + 12, y + 128, WHITE);
        text(m, t("points", p.freePoints()), x + 12, y + 140, 0xD9A0FF);
        bar(m, x + 8, y + 158, LEFT - 16, p.generalXp(), RpgClient.config.generalXpToNext(p.generalLevel()));
        text(m, new LiteralText(p.generalXp() + "/" + RpgClient.config.generalXpToNext(p.generalLevel()) + " XP"), x + 10, y + 168, DARK);

        panel(m, rx, y, RIGHT, H);
        for (int i = 0; i < 4; i++) {
            int tx = rx + 6 + i * 51;
            fill(m, tx, y + 6, tx + 50, y + 20, i == section ? PURPLE : DARK);
            Text name = t("tab." + SECTIONS[i]);
            int w = textRenderer.getWidth(name);
            float scale = Math.min(1f, 46f / w);
            m.push();
            m.translate(tx + 25 - w * scale / 2, y + 13 - 4 * scale, 0);
            m.scale(scale, scale, 1);
            textRenderer.draw(m, name, 0, 0, WHITE);
            m.pop();
        }

        if (section == 1) skills(m, p, mouseX, mouseY, tip);
        else if (section == 0) character(m, p, rx + 10, y + 28);
        else if (section == 2) progression(m, p, rx + 10, y + 28);
        else {
            for (int i = 0; i < Net.STAT_COUNT; i++) {
                text(m, t("stat." + i, RpgClient.stats[i]), rx + 10, y + 28 + i * 15, DARK);
            }
        }

        super.render(m, mouseX, mouseY, delta);
        if (!tip.isEmpty()) renderTooltip(m, tip, mouseX, mouseY);
    }

    private void skills(MatrixStack m, PlayerProgress p, int mouseX, int mouseY, List<Text> tip) {
        int rx = rx(), y = y0();
        for (Category c : Category.values()) {
            int tx = rx + 8 + c.ordinal() * 22;
            fill(m, tx, y + 26, tx + 20, y + 46, c.ordinal() == category ? PURPLE : 0xFF8B8B8B);
            itemRenderer.renderInGuiWithOverrides(new ItemStack(CATEGORY_ICONS[c.ordinal()]), tx + 2, y + 28);
            if (in(mouseX, mouseY, tx, y + 26, 20, 20)) tip.add(t("category." + c.id()));
        }
        Text title = t("category." + Category.values()[category].id());
        text(m, title, rx + 8, y + 52, DARK);

        int i = 0;
        for (Skill s : Skill.values()) {
            if (s.category.ordinal() != category) continue;
            int cx = rx + 7 + (i % 3) * 68, cy = y + 64 + (i / 3) * 52;
            i++;
            PlayerProgress.SkillData d = p.skill(s);
            boolean on = RpgClient.config.enabled(s);
            fill(m, cx, cy, cx + 66, cy + 50, 0xFF000000);
            fill(m, cx + 1, cy + 1, cx + 65, cy + 49, in(mouseX, mouseY, cx, cy, 66, 50) ? 0xFF6A5A78 : 0xFF8B8B8B);
            fill(m, cx + 3, cy + 3, cx + 23, cy + 23, DARK);
            itemRenderer.renderInGuiWithOverrides(new ItemStack(ICONS[s.ordinal()]), cx + 5, cy + 5);
            fill(m, cx + 25, cy + 3, cx + 63, cy + 23, DARK);
            text(m, t("lv"), cx + 27, cy + 5, 0xBBBBBB);
            text(m, new LiteralText(on ? p.effectiveLevel(s, RpgClient.config) + "/" + RpgClient.config.maxLevel : "---"),
                    cx + 27, cy + 14, d.points() > 0 ? 0xD9A0FF : WHITE);
            button(m, cx + 4, cy + 27, "-", on && d.points() > 0);
            button(m, cx + 19, cy + 27, "+", on && p.freePoints() > 0 && d.level() + d.points() < RpgClient.config.maxLevel);
            textRenderer.drawWithShadow(m, "★", cx + 50, cy + 30, milestone(d.level()) > 0 ? 0xFFD700 : 0x555555);
            bar(m, cx + 3, cy + 43, 60, d.xp(), RpgClient.config.skillXpToNext(d.level()));
            if (in(mouseX, mouseY, cx, cy, 66, 50)) describe(s, p, tip);
        }
    }

    private void button(MatrixStack m, int x, int y, String label, boolean active) {
        fill(m, x, y, x + 13, y + 13, 0xFF000000);
        fill(m, x + 1, y + 1, x + 12, y + 12, active ? PURPLE : 0xFF555555);
        textRenderer.drawWithShadow(m, label, x + 4, y + 3, active ? WHITE : 0x999999);
    }

    private static int milestone(int level) {
        int[] marks = {100, 75, 50, 25, 10, 1};
        for (int mark : marks) if (level >= mark) return mark;
        return 0;
    }

    private void describe(Skill s, PlayerProgress p, List<Text> tip) {
        PlayerProgress.SkillData d = p.skill(s);
        tip.add(t("skill." + s.id()).formatted(Formatting.LIGHT_PURPLE));
        tip.add(t("desc." + s.id()).formatted(Formatting.GRAY));
        tip.add(t("from", d.level(), d.points()));
        tip.add(new LiteralText("XP: " + d.xp() + "/" + RpgClient.config.skillXpToNext(d.level())));
        tip.add(t("bonus." + s.id(), String.format("%.1f", maxBonus(s) * p.effectiveLevel(s, RpgClient.config) / 100f))
                .formatted(Formatting.GREEN));
        int current = milestone(d.level());
        if (current > 0) tip.add(t("milestone." + current).formatted(Formatting.GOLD));
        int[] marks = {1, 10, 25, 50, 75, 100};
        for (int mark : marks) {
            if (mark > d.level()) {
                tip.add(t("next", mark, t("milestone." + mark)).formatted(Formatting.DARK_GRAY));
                break;
            }
        }
    }

    private static float maxBonus(Skill s) {
        switch (s) {
            case MINERIA: case EXCAVACION: case TALA: case RESISTENCIA: return 10;
            case VITALIDAD: return 2;
            default: return 5;
        }
    }

    private void character(MatrixStack m, PlayerProgress p, int x, int y) {
        int total = 0, categories = 0;
        for (Category c : Category.values()) {
            int sum = 0;
            for (Skill s : Skill.values()) if (s.category == c) sum += p.effectiveLevel(s, RpgClient.config);
            total += sum;
            if (sum > 0) categories++;
        }
        text(m, t("level", p.generalLevel()), x, y, DARK);
        text(m, t("points", p.freePoints()), x, y + 14, DARK);
        text(m, t("total", total), x, y + 28, DARK);
        text(m, t("categories", categories), x, y + 42, DARK);
        int line = 0;
        for (Skill s : Skill.values()) {
            float value = maxBonus(s) * p.effectiveLevel(s, RpgClient.config) / 100f;
            if (value <= 0 || line >= 6) continue;
            text(m, t("bonus." + s.id(), String.format("%.1f", value)), x, y + 62 + line++ * 13, 0xFF5B2A86);
        }
    }

    private void progression(MatrixStack m, PlayerProgress p, int x, int y) {
        text(m, t("level", p.generalLevel()), x, y, DARK);
        long need = RpgClient.config.generalXpToNext(p.generalLevel());
        bar(m, x, y + 12, 190, p.generalXp(), need);
        text(m, new LiteralText(p.generalXp() + "/" + need + " XP"), x, y + 20, DARK);
        for (Category c : Category.values()) {
            int sum = 0, count = 0;
            for (Skill s : Skill.values()) {
                if (s.category != c) continue;
                sum += p.effectiveLevel(s, RpgClient.config);
                count++;
            }
            int cy = y + 36 + c.ordinal() * 20;
            text(m, t("category." + c.id()), x, cy, DARK);
            bar(m, x, cy + 10, 190, sum, (long) count * RpgClient.config.maxLevel);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int rx = rx(), y = y0();
        for (int i = 0; i < 4; i++) {
            if (in(mx, my, rx + 6 + i * 51, y + 6, 50, 14)) { section = i; return true; }
        }
        if (section != 1) return super.mouseClicked(mx, my, button);
        for (int i = 0; i < Category.values().length; i++) {
            if (in(mx, my, rx + 8 + i * 22, y + 26, 20, 20)) { category = i; return true; }
        }
        int i = 0;
        for (Skill s : Skill.values()) {
            if (s.category.ordinal() != category) continue;
            int cx = rx + 7 + (i % 3) * 68, cy = y + 64 + (i / 3) * 52;
            i++;
            int delta = in(mx, my, cx + 4, cy + 27, 13, 13) ? -1 : in(mx, my, cx + 19, cy + 27, 13, 13) ? 1 : 0;
            if (delta != 0) {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeVarInt(s.ordinal());
                buf.writeVarInt(hasShiftDown() ? delta * 10 : delta);
                ClientPlayNetworking.send(Net.POINTS, buf);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (RpgClient.key.matchesKey(keyCode, scanCode)) { onClose(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
