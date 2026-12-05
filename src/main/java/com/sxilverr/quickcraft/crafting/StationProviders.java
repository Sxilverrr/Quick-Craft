package com.sxilverr.quickcraft.crafting;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class StationProviders {
    private static final Map<Station, List<String>> IDS = new EnumMap<>(Station.class);

    private StationProviders() {
    }

    public static List<ItemStack> icons(Station station) {
        List<ItemStack> out = new ArrayList<>();
        for (String id : IDS.computeIfAbsent(station, StationRules::providerIds)) {
            ItemStack stack = iconFor(id);
            if (!stack.isEmpty()) out.add(stack);
        }
        return out;
    }

    public static ItemStack iconFor(String id) {
        Item item = StationRules.item(id);
        if (item == null) return ItemStack.EMPTY;
        return new ItemStack(item);
    }
}
