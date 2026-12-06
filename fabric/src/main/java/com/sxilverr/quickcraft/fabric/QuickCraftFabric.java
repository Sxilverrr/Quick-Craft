package com.sxilverr.quickcraft.fabric;

import com.sxilverr.quickcraft.QuickCraftCommon;
import com.sxilverr.quickcraft.config.QuickCraftClientConfig;
import com.sxilverr.quickcraft.config.QuickCraftConfig;
import com.sxilverr.quickcraft.crafting.HarvestSources;
import com.sxilverr.quickcraft.crafting.ServerRecipeCache;
import com.sxilverr.quickcraft.network.AvailabilityRequestPacket;
import com.sxilverr.quickcraft.network.AvailabilityResponsePacket;
import com.sxilverr.quickcraft.network.CraftRequestPacket;
import com.sxilverr.quickcraft.network.DepositTargetsRequestPacket;
import com.sxilverr.quickcraft.network.DepositTargetsResponsePacket;
import com.sxilverr.quickcraft.network.HarvestSourcesPacket;
import com.sxilverr.quickcraft.network.QuickCraftNetwork;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.List;

public final class QuickCraftFabric implements ModInitializer {
    public static final FabricConfigBuilder COMMON_CONFIG = new FabricConfigBuilder(QuickCraftCommon.MODID + "-common.json");
    public static final FabricConfigBuilder CLIENT_CONFIG = new FabricConfigBuilder(QuickCraftCommon.MODID + "-client.json");

    @Override
    public void onInitialize() {
        QuickCraftConfig.define(COMMON_CONFIG);
        COMMON_CONFIG.load();
        QuickCraftClientConfig.define(CLIENT_CONFIG);
        CLIENT_CONFIG.load();

        PayloadTypeRegistry.serverboundPlay().register(CraftRequestPacket.TYPE, CraftRequestPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AvailabilityRequestPacket.TYPE, AvailabilityRequestPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DepositTargetsRequestPacket.TYPE, DepositTargetsRequestPacket.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AvailabilityResponsePacket.TYPE, AvailabilityResponsePacket.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DepositTargetsResponsePacket.TYPE, DepositTargetsResponsePacket.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HarvestSourcesPacket.TYPE, HarvestSourcesPacket.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CraftRequestPacket.TYPE, (msg, ctx) -> CraftRequestPacket.handle(msg, ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(AvailabilityRequestPacket.TYPE, (msg, ctx) -> AvailabilityRequestPacket.handle(msg, ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(DepositTargetsRequestPacket.TYPE, (msg, ctx) -> DepositTargetsRequestPacket.handle(msg, ctx.player()));

        for (RecipeSerializer<?> serializer : BuiltInRegistries.RECIPE_SERIALIZER) {
            Identifier id = BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer);
            if (id != null && id.getNamespace().equals("minecraft")) RecipeSynchronization.synchronizeRecipeSerializer(serializer);
        }

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerRecipeCache.clear());
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (joined) sendHarvestSources(List.of(player));
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) sendHarvestSources(server.getPlayerList().getPlayers());
        });
    }

    private static void sendHarvestSources(List<ServerPlayer> players) {
        if (players.isEmpty()) return;
        ServerPlayer first = players.get(0);
        var sources = HarvestSources.scan(first.level(), first.blockPosition());
        for (ServerPlayer player : players) QuickCraftNetwork.sendHarvestSources(player, sources);
    }
}
