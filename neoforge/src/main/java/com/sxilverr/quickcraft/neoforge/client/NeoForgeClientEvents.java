package com.sxilverr.quickcraft.neoforge.client;

import com.sxilverr.quickcraft.client.ClientRecipeCache;
import com.sxilverr.quickcraft.client.IconPip;
import com.sxilverr.quickcraft.client.QuickCraftClient;
import com.sxilverr.quickcraft.client.QuickCraftClientEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

public final class NeoForgeClientEvents {

    private NeoForgeClientEvents() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(NeoForgeClientEvents::onRegisterKeyMappings);
        modBus.addListener(NeoForgeClientEvents::onRegisterPip);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientEvents::onRecipesReceived);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientEvents::onClientTick);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientEvents::onRenderGui);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientEvents::onScreenKeyPressed);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientEvents::onScreenMousePressed);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(QuickCraftClient.CATEGORY);
        QuickCraftClient.KEYS.forEach(event::register);
    }

    private static void onRegisterPip(RegisterPictureInPictureRenderersEvent event) {
        event.register(IconPip.State.class, IconPip::new);
    }

    private static void onRecipesReceived(RecipesReceivedEvent event) {
        ClientRecipeCache.setSynced(event.getRecipeMap().values());
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        QuickCraftClientEvents.onClientTick();
    }

    private static void onRenderGui(RenderGuiEvent.Post event) {
        QuickCraftClientEvents.onRenderGui(event.getGuiGraphics());
    }

    private static void onScreenKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (QuickCraftClientEvents.onScreenKeyPressed(event.getScreen(), event.getKeyEvent())) event.setCanceled(true);
    }

    private static void onScreenMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (QuickCraftClientEvents.onScreenMousePressed(event.getScreen(), event.getMouseButtonEvent())) event.setCanceled(true);
    }
}
