import com.habilidades.core.*;
import java.nio.file.*;

public class CoreTest {
    static int n;
    static void ok(boolean b, String what) { n++; if (!b) throw new AssertionError(what); }

    public static void main(String[] args) throws Exception {
        ok(Skill.values().length == 20 && Category.values().length == 6, "20 habilidades, 6 categorías");
        ProgressionConfig c = new ProgressionConfig();
        PlayerProgress p = new PlayerProgress();
        ok(!p.allocate(Skill.PESCA, 1, c), "sin puntos no se asigna");
        ok(p.addXp(Skill.PESCA, 50, c) && p.skill(Skill.PESCA).level() == 1, "sube a 1");
        ok(!p.addXp(Skill.PESCA, -5, c), "XP negativa");
        p.addXp(Skill.MINERIA, 1000, c);
        int free = p.freePoints();
        ok(free > 0, "gana puntos");
        ok(p.allocate(Skill.TALA, 1, c) && p.effectiveLevel(Skill.TALA, c) == 1, "asigna");
        ok(p.skill(Skill.TALA).level() == 0 && p.skill(Skill.TALA).xp() == 0, "puntos no dan XP real");
        ok(!p.refund(Skill.PESCA, 1), "no resta niveles de XP");
        ok(p.refund(Skill.TALA, 1) && p.freePoints() == free, "recupera");

        p.restoreGeneral(0, 0, 200);
        ok(!p.allocate(Skill.HACHAS, 101, c) && p.allocate(Skill.HACHAS, 100, c), "tope 100");
        ok(!p.allocate(Skill.HACHAS, 1, c), "no pasa de 100");
        for (int i = 0; i < 40; i++) p.addXp(Skill.HACHAS, 1_000_000, c);
        ok(p.skill(Skill.HACHAS).level() == 100 && p.skill(Skill.HACHAS).points() == 0, "devuelve sobrantes");
        ok(p.effectiveLevel(Skill.HACHAS, c) == 100, "efectivo 100");
        long g = p.generalXp(); int gl = p.generalLevel();
        ok(!p.addXp(Skill.HACHAS, 100, c) && g == p.generalXp() && gl == p.generalLevel(), "dominada no farmea");

        c.setEnabled(Skill.AGILIDAD, false);
        ok(!p.addXp(Skill.AGILIDAD, 100, c) && !p.allocate(Skill.AGILIDAD, 1, c), "desactivada");

        PlayerProgress q = new PlayerProgress();
        q.restoreGeneral(5, 0, 0);
        c.maxLevel = 50;
        q.restoreSkill(Skill.ESPADAS, 45, 0, 20, c);
        ok(q.skill(Skill.ESPADAS).points() == 5 && q.freePoints() == 15, "bajar max_level devuelve puntos");

        Path f = Files.createTempDirectory("cfg").resolve("x.properties");
        ProgressionConfig.load(f);
        Files.write(f, "max_level=999\nskill_curve_base=abc\npesca.enabled=false\n".getBytes());
        ProgressionConfig l = ProgressionConfig.load(f);
        ok(l.maxLevel == 100 && l.skillBase == 50 && !l.enabled(Skill.PESCA), "config saneada");

        long total = 0;
        for (int i = 0; i < 100; i++) total += new ProgressionConfig().skillXpToNext(i);
        System.out.println("OK: " + n + " comprobaciones. XP total a nivel 100: " + total);
    }
}
