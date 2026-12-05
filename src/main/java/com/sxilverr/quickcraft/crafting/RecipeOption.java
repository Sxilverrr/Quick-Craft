package com.sxilverr.quickcraft.crafting;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public interface RecipeOption {
    Identifier id();

    ItemStack result();

    int resultCount();

    List<Input> inputs();

    Station station();

    boolean fits(Stations stations);

    default boolean fitsInventory() {
        return false;
    }
}
