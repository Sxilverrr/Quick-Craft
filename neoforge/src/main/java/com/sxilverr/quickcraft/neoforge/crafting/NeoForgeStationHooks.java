package com.sxilverr.quickcraft.neoforge.crafting;

import com.sxilverr.quickcraft.crafting.StationSink;
import com.sxilverr.quickcraft.crafting.TbBackpackStations;
import com.sxilverr.quickcraft.neoforge.integration.curios.CuriosSlots;
import com.sxilverr.quickcraft.platform.IStationHooks;
import com.tiviacz.travelersbackpack.blockentity.BackpackBlockEntity;
import com.tiviacz.travelersbackpack.capability.AttachmentUtils;
import com.tiviacz.travelersbackpack.items.TravelersBackpackItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;

import java.util.function.Predicate;

public class NeoForgeStationHooks implements IStationHooks {

    @Override
    public boolean hasEnergy(ItemStack stack) {
        EnergyHandler energy = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
        return energy == null || energy.getAmountAsLong() > 0;
    }

    @Override
    public ItemStack findCurio(Player player, Predicate<ItemStack> matcher) {
        if (!ModList.get().isLoaded("curios")) return ItemStack.EMPTY;
        return CuriosSlots.find(player, matcher);
    }

    @Override
    public void scan(Level level, Player player, StationSink sink) {
        if (ModList.get().isLoaded("sophisticatedstorage")) SsStorageStations.scan(player, sink);
        if (ModList.get().isLoaded("sophisticatedbackpacks")) SbBackpackStations.scan(player, sink);
        if (ModList.get().isLoaded("travelersbackpack")) TbBackpackStations.scan(player, sink, AttachmentUtils.getWearingBackpack(player),
                stack -> stack.getItem() instanceof TravelersBackpackItem, be -> be instanceof BackpackBlockEntity backpack ? backpack.getWrapper() : null);
    }
}
