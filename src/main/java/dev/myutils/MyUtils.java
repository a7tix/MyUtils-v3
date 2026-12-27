package dev.myutils;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class MyUtils implements ClientModInitializer {
    public static Config config;
    static KeyBinding menuKey;
    private static KeyBinding zoomKey, swapKey;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("myutils", "main"));
        menuKey = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        zoomKey = key("zoom", GLFW.GLFW_KEY_C, category);
        swapKey = key("swap", GLFW.GLFW_KEY_G, category);
        ClientTickEvents.END_CLIENT_TICK.register(MyUtils::tick);
        Hud.registerDragging();
        HudElementRegistry.addLast(Identifier.of("myutils", "hud"), (ctx, counter) -> Hud.render(ctx));
    }

    private static KeyBinding key(String name, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.myutils." + name, InputUtil.Type.KEYSYM, code, category));
    }

    public static boolean isZooming() {
        return config.zoom && zoomKey.isPressed();
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null) return;
        while (menuKey.wasPressed()) client.setScreen(new MenuScreen());
        while (swapKey.wasPressed()) if (config.elytraSwap) swapElytra(client);

        StatusEffectInstance vision = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (config.fullBright && vision == null) {
            client.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
        } else if (!config.fullBright && vision != null && vision.isInfinite() && !vision.shouldShowIcon()) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    // берёт перл из хотбара, кидает и возвращает прежний слот
    public static void throwPearl(MinecraftClient client) {
        var inventory = client.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!inventory.getStack(i).isOf(Items.ENDER_PEARL)) continue;
            int previous = inventory.getSelectedSlot();
            inventory.setSelectedSlot(i);
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
            if (!config.safeMode) inventory.setSelectedSlot(previous);
            return;
        }
        client.player.sendMessage(Text.literal("§cЭндер-перла нет в хотбаре"), true);
    }

    // одно нажатие = один свап нагрудного слота с предметом из хотбара
    private static void swapElytra(MinecraftClient client) {
        boolean wearingElytra = client.player.getEquippedStack(EquipmentSlot.CHEST)
                .contains(DataComponentTypes.GLIDER);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            boolean elytra = stack.contains(DataComponentTypes.GLIDER);
            EquippableComponent eq = stack.get(DataComponentTypes.EQUIPPABLE);
            boolean chestplate = !elytra && eq != null && eq.slot() == EquipmentSlot.CHEST;
            if (wearingElytra ? chestplate : elytra) {
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                        6, i, SlotActionType.SWAP, client.player);
                return;
            }
        }
        client.player.sendMessage(Text.literal("Нечего надеть: положи предмет в хотбар"), true);
    }
}
