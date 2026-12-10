package com.req32.itemcleaner.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.req32.itemcleaner.Config;
import com.req32.itemcleaner.ItemCleanupTracker;
import com.req32.itemcleaner.ItemCleanerMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class ItemCleanerClient {

    /** 客户端镜像用的追踪器：只用来算“还剩几秒”，不负责删除。 */
    public static final ItemCleanupTracker TRACKER = new ItemCleanupTracker();

    public static final KeyMapping OPEN_CONFIG = new KeyMapping(
            "key.itemcleaner.open_config",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "key.categories.itemcleaner");

    private ItemCleanerClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(ItemCleanerClient::onRegisterKeyMappings);
        modBus.addListener(ItemCleanerClient::onRegisterGuiLayers);
        NeoForge.EVENT_BUS.addListener(ItemCleanerClient::onClientTick);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CONFIG);
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(ItemCleanerMod.MODID, "countdown"),
                ItemCleanerClient::renderCountdown);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();

        while (OPEN_CONFIG.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                mc.setScreen(new CleanerConfigScreen(null));
            }
        }

        if (mc.level == null || mc.player == null) {
            TRACKER.reset();
            return;
        }
        TRACKER.tick(mc.level, List.of(mc.player), false);
    }

    private static void renderCountdown(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Config cfg = Config.get();
        if (!cfg.enabled || mc.player == null || !TRACKER.isActive()) {
            return;
        }

        int secs = TRACKER.secondsLeft();
        Component text = Component.translatable("itemcleaner.hud.countdown", secs, TRACKER.trackedCount());
        int width = mc.font.width(text);
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - 62;

        boolean flash = secs <= 3 && (System.currentTimeMillis() / 250L) % 2L == 0L;
        int color = flash ? 0xFFFF3030 : (secs <= 3 ? 0xFFFF7070 : 0xFFFFD24A);

        graphics.fill(x - 5, y - 4, x + width + 5, y + 10, 0x66000000);
        graphics.drawString(mc.font, text, x, y, color, true);
    }
}