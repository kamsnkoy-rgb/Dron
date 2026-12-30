package com.dronewar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class ClientEvents {
    @Mod.EventBusSubscriber(modid = DroneWar.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(DroneWar.DRONE.get(), BoxRenderer::new);
            e.registerEntityRenderer(DroneWar.PVO.get(), BoxRenderer::new);
            e.registerEntityRenderer(DroneWar.SHELL.get(), BoxRenderer::new);
        }
        @SubscribeEvent public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("sight", (gui, g, pt, w, h) -> sight(g, w, h));
        }
    }

    @Mod.EventBusSubscriber(modid = DroneWar.ID, value = Dist.CLIENT)
    public static class Game {
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase != TickEvent.Phase.END || mc.player == null || !(mc.player.getVehicle() instanceof AirDefense)) return;
            boolean free = mc.screen == null;
            Net.CH.sendToServer(new Net.Drive(free ? mc.player.input.forwardImpulse : 0,
                    free ? mc.player.input.leftImpulse : 0, free && mc.options.keyAttack.isDown()));
        }
        @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered e) {
            var p = Minecraft.getInstance().player;
            if (e.isAttack() && p != null && p.getVehicle() instanceof AirDefense) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        }
    }

    static void sight(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !(mc.player.getVehicle() instanceof AirDefense)) return;
        int x = w / 2, y = h / 2, c = 0xFF39FF6A;
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        String info = "Поиск цели...";
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Drone) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                if (to.normalize().dot(look) > 0.996) { c = 0xFFFF4040; info = "ЦЕЛЬ: " + (int) to.length() + " м"; }
            }
        for (int a = 0; a < 360; a += 5) {
            int dx = (int) Math.round(Math.cos(Math.toRadians(a)) * 28), dy = (int) Math.round(Math.sin(Math.toRadians(a)) * 28);
            g.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, c);
        }
        g.fill(x - 40, y, x - 8, y + 1, c);
        g.fill(x + 9, y, x + 41, y + 1, c);
        g.fill(x, y - 40, x + 1, y - 8, c);
        g.fill(x, y + 9, x + 1, y + 41, c);
        g.drawCenteredString(mc.font, info, x, y + 48, c);
        g.drawCenteredString(mc.font, "ЛКМ огонь, WASD езда, Shift выйти", x, h - 60, 0xFFFFFF);
    }
}
