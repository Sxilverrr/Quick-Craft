package com.sxilverr.quickcraft.crafting;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

public class CraftingRecipeOption implements RecipeOption {
    private final Identifier id;
    private final ItemStack result;
    private final List<Input> inputs;
    private final int gridSize;

    public CraftingRecipeOption(Identifier id, CraftingRecipe recipe, ItemStack result, List<Input> inputs) {
        this.id = id;
        this.result = result;
        this.inputs = inputs;
        this.gridSize = recipe instanceof ShapedRecipe shaped
                ? Math.max(shaped.getWidth(), shaped.getHeight())
                : (int) Math.ceil(Math.sqrt(inputs.size()));
    }

    @Override
    public Identifier id() {
        return id;
    }

    @Override
    public ItemStack result() {
        return result;
    }

    @Override
    public int resultCount() {
        return Math.max(1, result.getCount());
    }

    @Override
    public List<Input> inputs() {
        return inputs;
    }

    @Override
    public Station station() {
        return Station.CRAFTING;
    }

    @Override
    public boolean fits(Stations stations) {
        return gridSize <= stations.gridSize();
    }

    @Override
    public boolean fitsInventory() {
        return gridSize <= 2;
    }
}
