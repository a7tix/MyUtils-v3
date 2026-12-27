package dev.myutils;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

final class Hud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int INFO_W = 150, INFO_H = 38, ARMOR_W = 96, ARMOR_H = 30;
    private static final int ACCENT = 0xFF8B5CF6;

    private static int dragging; // 0 — ничего, 1 — инфо, 2 — броня
    private static double grabX, grabY;

    // перетаскивание работает, пока открыт чат
    static void registerDragging() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (click.button() != 0) return true;
                Config c = MyUtils.config;
                if (c.info && inside(click.x(), click.y(), c.infoX, c.infoY, INFO_W, INFO_H)) {
                    dragging = 1;
                    grabX = click.x() - c.infoX;
                    grabY = click.y() - c.infoY;
                } else if (c.armor && inside(click.x(), click.y(), c.armorX, c.armorY, ARMOR_W, ARMOR_H)) {
                    dragging = 2;
                    grabX = click.x() - c.armorX;
                    grabY = click.y() - c.armorY;
                }
                return dragging == 0;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
                stopDragging();
                return true;
            });
            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> {
                Config c = MyUtils.config;
                if (dragging == 1) {
                    c.infoX = clamp(mouseX - grabX, width - INFO_W);
                    c.infoY = clamp(mouseY - grabY, height - INFO_H);
                } else if (dragging == 2) {
                    c.armorX = clamp(mouseX - grabX, width - ARMOR_W);
                    c.armorY = clamp(mouseY - grabY, height - ARMOR_H);
                }
            });
            ScreenEvents.remove(screen).register(s -> stopDragging());
        });
    }

    private static void stopDragging() {
        if (dragging != 0) MyUtils.config.save();
        dragging = 0;
    }

    private static int clamp(double value, int max) {
        return (int) Math.max(0, Math.min(value, max));
    }

    private static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        Config c = MyUtils.config;
        boolean editing = mc.currentScreen instanceof ChatScreen;

        if (c.info) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            int x = c.infoX, y = c.infoY;
            panel(ctx, x, y, INFO_W, INFO_H);
            text(ctx, mc, "MyUtils", x + 6, y + 4, ACCENT);
            text(ctx, mc, mc.getCurrentFps() + " fps  " + (entry == null ? 0 : entry.getLatency()) + " ms",
                    x + 56, y + 4, 0xFFFFFFFF);
            text(ctx, mc, String.format("XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(),
                    mc.player.getZ()), x + 6, y + 16, 0xFFFFFFFF);
            text(ctx, mc, mc.player.getHorizontalFacing().asString(), x + 6, y + 27, 0xFF8A8A96);
        }

        boolean low = false, any = false;
        for (EquipmentSlot slot : ARMOR) any |= !mc.player.getEquippedStack(slot).isEmpty();
        if (c.armor && (any || editing)) panel(ctx, c.armorX, c.armorY, ARMOR_W, ARMOR_H);
        if (c.armor && editing && !any) text(ctx, mc, "ArmorHUD", c.armorX + 22, c.armorY + 11, 0xFF8A8A96);

        int x = c.armorX + 6;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            int left = stack.getMaxDamage() - stack.getDamage();
            boolean bad = stack.isDamageable() && left * 10 <= stack.getMaxDamage();
            low |= bad;
            if (c.armor && !stack.isEmpty()) {
                ctx.drawItem(stack, x, c.armorY + 4);
                if (stack.isDamageable()) {
                    int percent = left * 100 / stack.getMaxDamage();
                    ctx.fill(x, c.armorY + 23, x + 16, c.armorY + 25, 0xFF3A3A44);
                    ctx.fill(x, c.armorY + 23, x + 16 * percent / 100, c.armorY + 25, bad ? 0xFFFF5555 : ACCENT);
                }
            }
            x += 22;
        }
        if (low && c.armorWarning) {
            ctx.drawCenteredTextWithShadow(mc.textRenderer, "Броня почти сломана!",
                    ctx.getScaledWindowWidth() / 2, ctx.getScaledWindowHeight() / 2 - 30, 0xFFFF5555);
        }
    }

    private static void panel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x + 2, y, x + w - 2, y + h, 0xC0101014);
        ctx.fill(x, y + 2, x + 2, y + h - 2, ACCENT);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, 0xC0101014);
    }

    private static void text(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(mc.textRenderer, s, x, y, color);
    }
}
