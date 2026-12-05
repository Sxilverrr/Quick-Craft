package com.sxilverr.quickcraft.neoforge;

import com.sxilverr.quickcraft.network.AvailabilityRequestPacket;
import com.sxilverr.quickcraft.network.AvailabilityResponsePacket;
import com.sxilverr.quickcraft.network.CraftRequestPacket;
import com.sxilverr.quickcraft.network.DepositTargetsRequestPacket;
import com.sxilverr.quickcraft.network.DepositTargetsResponsePacket;
import com.sxilverr.quickcraft.network.HarvestSourcesPacket;
import com.sxilverr.quickcraft.network.QuickCraftNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

final class NeoForgeNetwork {
    private NeoForgeNetwork() {
    }

    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(QuickCraftNetwork.PROTOCOL);
        registrar.playToServer(CraftRequestPacket.TYPE, CraftRequestPacket.STREAM_CODEC,
                (msg, ctx) -> CraftRequestPacket.handle(msg, (ServerPlayer) ctx.player()));
        registrar.playToServer(AvailabilityRequestPacket.TYPE, AvailabilityRequestPacket.STREAM_CODEC,
                (msg, ctx) -> AvailabilityRequestPacket.handle(msg, (ServerPlayer) ctx.player()));
        registrar.playToServer(DepositTargetsRequestPacket.TYPE, DepositTargetsRequestPacket.STREAM_CODEC,
                (msg, ctx) -> DepositTargetsRequestPacket.handle(msg, (ServerPlayer) ctx.player()));
        registrar.playToClient(AvailabilityResponsePacket.TYPE, AvailabilityResponsePacket.STREAM_CODEC,
                (msg, ctx) -> AvailabilityResponsePacket.handle(msg));
        registrar.playToClient(DepositTargetsResponsePacket.TYPE, DepositTargetsResponsePacket.STREAM_CODEC,
                (msg, ctx) -> DepositTargetsResponsePacket.handle(msg));
        registrar.playToClient(HarvestSourcesPacket.TYPE, HarvestSourcesPacket.STREAM_CODEC,
                (msg, ctx) -> HarvestSourcesPacket.handle(msg));
    }
}
