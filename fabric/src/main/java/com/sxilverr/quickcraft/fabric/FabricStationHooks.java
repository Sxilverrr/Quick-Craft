package com.sxilverr.quickcraft.fabric;

import com.sxilverr.quickcraft.crafting.StationSink;
import com.sxilverr.quickcraft.crafting.TbBackpackStations;
import com.sxilverr.quickcraft.platform.IStationHooks;
import com.tiviacz.travelersbackpack.attachment.AttachmentUtils;
import com.tiviacz.travelersbackpack.blockentity.BackpackBlockEntity;
import com.tiviacz.travelersbackpack.item.TravelersBackpackItem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

public class FabricStationHooks implements IStationHooks {

    @Override
    public boolean hasEnergy(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack findCurio(Player player, Predicate<ItemStack> matcher) {
        return ItemStack.EMPTY;
    }

    @Override
    public void scan(Level level, Player player, StationSink sink) {
        if (!FabricLoader.getInstance().isModLoaded("travelersbackpack")) return;
        TbBackpackStations.scan(player, sink, AttachmentUtils.getWearingBackpack(player),
                stack -> stack.getItem() instanceof TravelersBackpackItem, be -> be instanceof BackpackBlockEntity backpack ? backpack.getWrapper() : null);
    }
}
