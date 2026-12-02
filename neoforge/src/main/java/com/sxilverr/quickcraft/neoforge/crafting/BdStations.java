package com.sxilverr.quickcraft.neoforge.crafting;

import com.sxilverr.quickcraft.crafting.Station;
import com.sxilverr.quickcraft.crafting.StationRules;
import com.sxilverr.quickcraft.crafting.StationSink;
import com.wintercogs.beyonddimensions.api.dimensionnet.DimensionsNet;
import com.wintercogs.beyonddimensions.api.menu.workbench.StorageWorkbenchType;
import com.wintercogs.beyonddimensions.api.menu.workbench.StorageWorkbenchTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

final class BdStations {
    private BdStations() {
    }

    static void scan(Player player, StationSink sink) {
        try {
            if (!(player instanceof ServerPlayer serverPlayer) || DimensionsNet.getPrimaryNetFromPlayer(player) == null) return;
            Item source = StationRules.item("beyonddimensions:net_control");
            offer(serverPlayer, StorageWorkbenchTypes.CRAFTING, Station.CRAFTING, source, sink);
            offer(serverPlayer, StorageWorkbenchTypes.STONECUTTER, Station.STONECUTTER, source, sink);
            offer(serverPlayer, StorageWorkbenchTypes.SMITHING, Station.SMITHING, source, sink);
        } catch (RuntimeException | LinkageError e) {
            return;
        }
    }

    private static void offer(ServerPlayer player, ResourceLocation workbench, Station station, Item source, StationSink sink) {
        StorageWorkbenchType type = StorageWorkbenchTypes.get(workbench);
        if (type != null && type.isAvailable(player)) sink.offer(station, source, StationSink.CARRIED);
    }
}
