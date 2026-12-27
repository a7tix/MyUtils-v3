package dev.myutils;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.BooleanSupplier;

public class MenuScreen extends Screen {
    private record Module(String category, String name, String description,
                          BooleanSupplier enabled, Runnable toggle) {}

    private static final String[] CATEGORIES = {"HUD", "Визуал", "Игрок"};
    private static final int W = 320, H = 190, SIDE = 80, ROW = 34;
    private static final int ACCENT = 0xFF8B5CF6;
    private static String selected = "HUD";

    private boolean settingsOpen;

    public MenuScreen() {
        super(Text.literal("MyUtils"));
    }

    private static List<Module> modules() {
        Config c = MyUtils.config;
        return List.of(
                new Module("HUD", "Info", "FPS, пинг, координаты", () -> c.info, () -> c.info = !c.info),
                new Module("HUD", "ArmorHUD", "Прочность брони", () -> c.armor, () -> c.armor = !c.armor),
                new Module("HUD", "ArmorWarning", "Мало прочности", () -> c.armorWarning, () -> c.armorWarning = !c.armorWarning),
                new Module("Визуал", "FullBright", "Ночное зрение", () -> c.fullBright, () -> c.fullBright = !c.fullBright),
                new Module("Визуал", "Zoom", "Приближение на C", () -> c.zoom, () -> c.zoom = !c.zoom),
                new Module("Игрок", "ElytraSwap", "Свап элитр на G", () -> c.elytraSwap, () -> c.elytraSwap = !c.elytraSwap),
                new Module("Игрок", "MiddleClick", "Перл на колёсико · ПКМ: настройки", () -> c.middleClick, () -> c.middleClick = !c.middleClick));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = (width - W) / 2, y = (height - H) / 2;
        panel(ctx, x, y, W, H, 0xF0101014);
        panel(ctx, x, y, SIDE, H, 0xFF17171D);
        ctx.drawTextWithShadow(textRenderer, "MyUtils", x + 12, y + 12, ACCENT);

        for (int i = 0; i < CATEGORIES.length; i++) {
            int cy = y + 34 + i * 22;
            boolean active = CATEGORIES[i].equals(selected);
            if (active) panel(ctx, x + 6, cy, SIDE - 12, 18, 0xFF2A2140);
            ctx.drawTextWithShadow(textRenderer, CATEGORIES[i], x + 14, cy + 5, active ? 0xFFFFFFFF : 0xFF8A8A96);
        }

        int my = y + 10;
        for (Module module : modules()) {
            if (!module.category().equals(selected)) continue;
            int mx = x + SIDE + 10, mw = W - SIDE - 20;
            boolean on = module.enabled().getAsBoolean();
            boolean hover = inside(mouseX, mouseY, mx, my, mw, ROW - 4);
            panel(ctx, mx, my, mw, ROW - 4, hover ? 0xFF24242D : 0xFF1B1B22);
            ctx.drawTextWithShadow(textRenderer, module.name(), mx + 8, my + 5, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, module.description(), mx + 8, my + 17, 0xFF8A8A96);
            panel(ctx, mx + mw - 30, my + 9, 22, 12, on ? ACCENT : 0xFF3A3A44);
            panel(ctx, mx + mw - (on ? 18 : 28), my + 11, 8, 8, 0xFFFFFFFF);
            my += ROW;
        }
        if (settingsOpen && selected.equals("Игрок")) {
            int sx = x + SIDE + 22, sw = W - SIDE - 32;
            boolean on = MyUtils.config.safeMode;
            panel(ctx, sx, my, sw, ROW - 4, 0xFF15151B);
            ctx.drawTextWithShadow(textRenderer, "Safe Mode", sx + 8, my + 5, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, "Не возвращать слот", sx + 8, my + 17, 0xFF8A8A96);
            panel(ctx, sx + sw - 30, my + 9, 22, 12, on ? ACCENT : 0xFF3A3A44);
            panel(ctx, sx + sw - (on ? 18 : 28), my + 11, 8, 8, 0xFFFFFFFF);
        }
    }

    // прямоугольник со срезанными уголками
    private static void panel(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0 && click.button() != 1) return super.mouseClicked(click, doubled);
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (inside(click.x(), click.y(), x + 6, y + 34 + i * 22, SIDE - 12, 18)) {
                selected = CATEGORIES[i];
                return true;
            }
        }
        int my = y + 10;
        for (Module module : modules()) {
            if (!module.category().equals(selected)) continue;
            if (inside(click.x(), click.y(), x + SIDE + 10, my, W - SIDE - 20, ROW - 4)) {
                if (click.button() == 0) {
                    module.toggle().run();
                    MyUtils.config.save();
                } else if (module.name().equals("MiddleClick")) {
                    settingsOpen = !settingsOpen;
                }
                return true;
            }
            my += ROW;
        }
        if (click.button() == 0 && settingsOpen && selected.equals("Игрок")
                && inside(click.x(), click.y(), x + SIDE + 22, my, W - SIDE - 32, ROW - 4)) {
            MyUtils.config.safeMode = !MyUtils.config.safeMode;
            MyUtils.config.save();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    // клавиша открытия меню (с учётом переназначения) также закрывает его
    @Override
    public boolean keyPressed(KeyInput input) {
        if (MyUtils.menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
