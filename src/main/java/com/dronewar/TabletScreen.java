package com.dronewar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;

public class TabletScreen extends Screen {
    private static final String[] WEAPONS = {"Бомбы", "Ракеты", "Пулемёт", "Таран"};
    private static final String[] WHO = {"Все", "Шахед", "Ударный", "Квадро"};
    private static final int SIZE = 180, RANGE = 256, N = 60;
    private static int weapon, who, tx, tz;
    private static boolean marked;
    private final int[] map = new int[N * N];
    private int left, top, px, pz;

    private TabletScreen() { super(Component.literal("Планшет")); }
    static void open() { Minecraft.getInstance().setScreen(new TabletScreen()); }

    @Override protected void init() {
        left = (width - SIZE) / 2;
        top = (height - SIZE) / 2 - 8;
        px = minecraft.player.getBlockX();
        pz = minecraft.player.getBlockZ();
        var level = minecraft.level;
        for (int i = 0; i < N; i++)
            for (int j = 0; j < N; j++) {
                int x = px + (i - N / 2) * RANGE / N, z = pz + (j - N / 2) * RANGE / N;
                BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                map[i + j * N] = 0xFF000000 | level.getBlockState(pos).getMapColor(level, pos).col;
            }
        addRenderableWidget(Button.builder(Component.literal("Оружие: " + WEAPONS[weapon]), b -> {
            weapon = (weapon + 1) % 4;
            b.setMessage(Component.literal("Оружие: " + WEAPONS[weapon]));
        }).bounds(left, top + SIZE + 4, 88, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Кому: " + WHO[who]), b -> {
            who = (who + 1) % 4;
            b.setMessage(Component.literal("Кому: " + WHO[who]));
        }).bounds(left + 92, top + SIZE + 4, 88, 20).build());
    }

    private void dot(GuiGraphics g, double x, double z, int r, int color) {
        int sx = left + SIZE / 2 + (int) ((x - px) * SIZE / RANGE), sy = top + SIZE / 2 + (int) ((z - pz) * SIZE / RANGE);
        if (sx >= left && sx < left + SIZE && sy >= top && sy < top + SIZE) g.fill(sx - r, sy - r, sx + r, sy + r, color);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(left - 8, top - 18, left + SIZE + 8, top + SIZE + 28, 0xFF15181D);
        for (int i = 0; i < N * N; i++) {
            int x = left + i % N * 3, y = top + i / N * 3;
            g.fill(x, y, x + 3, y + 3, map[i]);
        }
        for (int i = 0; i <= SIZE; i += 45) {
            g.fill(left + i, top, left + i + 1, top + SIZE, 0x5033FF66);
            g.fill(left, top + i, left + SIZE, top + i + 1, 0x5033FF66);
        }
        for (Entity e : minecraft.level.entitiesForRendering()) {
            if (e instanceof Drone) dot(g, e.getX(), e.getZ(), 3, 0xFFFF3B30);
            if (e instanceof AirDefense) dot(g, e.getX(), e.getZ(), 3, 0xFF3399FF);
        }
        dot(g, px, pz, 2, 0xFFFFFFFF);
        if (marked) dot(g, tx, tz, 4, 0xFFFFD60A);
        g.drawString(font, marked ? "Цель: " + tx + " / " + tz : "Нажми на карту, чтобы задать цель", left, top - 12, 0x39FF6A);
        super.render(g, mx, my, pt);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= left && mx < left + SIZE && my >= top && my < top + SIZE) {
            tx = px + (int) ((mx - left - SIZE / 2) * RANGE / SIZE);
            tz = pz + (int) ((my - top - SIZE / 2) * RANGE / SIZE);
            marked = true;
            Net.CH.sendToServer(new Net.Order(tx, tz, weapon, who));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
