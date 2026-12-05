package com.sxilverr.quickcraft.crafting;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record StationRecipeOption(Identifier id, ItemStack result, List<Input> inputs, Station station)
        implements RecipeOption {

    @Override
    public int resultCount() {
        return Math.max(1, result.getCount());
    }

    @Override
    public boolean fits(Stations stations) {
        return stations.has(station);
    }
}
