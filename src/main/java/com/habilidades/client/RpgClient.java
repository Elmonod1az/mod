package com.habilidades.client;

import com.habilidades.core.PlayerProgress;
import com.habilidades.core.ProgressionConfig;
import com.habilidades.core.Skill;
import com.habilidades.mc.Bonus;
import com.habilidades.mc.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

public final class RpgClient implements ClientModInitializer {
    static ProgressionConfig config = new ProgressionConfig();
    static PlayerProgress progress = new PlayerProgress();
    static final long[] stats = new long[Net.STAT_COUNT];
    static KeyBinding key;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.habilidadesrpg.open",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.habilidadesrpg"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (client.player != null && client.currentScreen == null) open(client);
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof InventoryScreen) {
                Screens.getButtons(screen).add(new ButtonWidget(width / 2 - 88, height / 2 - 105, 60, 20,
                        new LiteralText("RPG (K)"), b -> open(client)));
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.SYNC, (client, handler, buf, sender) -> {
            ProgressionConfig c = new ProgressionConfig();
            c.maxLevel = buf.readVarInt();
            c.skillBase = buf.readDouble();
            c.skillLinear = buf.readDouble();
            c.skillQuadratic = buf.readDouble();
            c.generalBase = buf.readDouble();
            c.generalLinear = buf.readDouble();
            PlayerProgress p = new PlayerProgress();
            p.restoreGeneral(buf.readVarInt(), buf.readVarLong(), buf.readVarInt());
            for (Skill s : Skill.values()) {
                c.setEnabled(s, buf.readBoolean());
                p.restoreSkill(s, buf.readVarInt(), buf.readVarLong(), buf.readVarInt(), c);
            }
            client.execute(() -> { config = c; progress = p; });
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.STATS, (client, handler, buf, sender) -> {
            long[] values = new long[Net.STAT_COUNT];
            for (int i = 0; i < values.length; i++) values[i] = buf.readVarLong();
            client.execute(() -> System.arraycopy(values, 0, stats, 0, values.length));
        });

        Bonus.clientProvider = (player, skill) -> Bonus.fraction(progress, skill, config);
    }

    private static void open(MinecraftClient client) {
        ClientPlayNetworking.send(Net.REQUEST, PacketByteBufs.create());
        client.openScreen(new RpgScreen());
    }
}
