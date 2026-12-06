package com.sxilverr.quickcraft.fabric.client;

import com.sxilverr.quickcraft.client.ClientRecipeCache;
import com.sxilverr.quickcraft.client.IconPip;
import com.sxilverr.quickcraft.client.QuickCraftClient;
import com.sxilverr.quickcraft.client.QuickCraftClientEvents;
import com.sxilverr.quickcraft.network.AvailabilityResponsePacket;
import com.sxilverr.quickcraft.network.DepositTargetsResponsePacket;
import com.sxilverr.quickcraft.network.HarvestSourcesPacket;
import com.sxilverr.quickcraft.network.QuickCraftNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;

public final class QuickCraftFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        KeyMapping.Category.register(QuickCraftClient.CATEGORY.id());
        QuickCraftClient.KEYS.forEach(KeyMappingHelper::registerKeyMapping);

        ClientPlayNetworking.registerGlobalReceiver(AvailabilityResponsePacket.TYPE, (msg, ctx) -> AvailabilityResponsePacket.handle(msg));
        ClientPlayNetworking.registerGlobalReceiver(DepositTargetsResponsePacket.TYPE, (msg, ctx) -> DepositTargetsResponsePacket.handle(msg));
        ClientPlayNetworking.registerGlobalReceiver(HarvestSourcesPacket.TYPE, (msg, ctx) -> HarvestSourcesPacket.handle(msg));
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> ClientRecipeCache.setSynced(recipes.recipes()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> QuickCraftClientEvents.onClientTick());
        HudElementRegistry.addLast(QuickCraftNetwork.id("pinned_list"), (graphics, delta) -> QuickCraftClientEvents.onRenderGui(graphics));
        //? if <26.2 {
        PictureInPictureRendererRegistry.register(context -> new IconPip(context.bufferSource()));
        //?} else
        /*PictureInPictureRendererRegistry.register(context -> new IconPip());*/
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !QuickCraftClientEvents.onScreenKeyPressed(s, event));
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !QuickCraftClientEvents.onScreenMousePressed(s, event));
        });
    }
}
