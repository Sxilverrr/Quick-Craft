package com.sxilverr.quickcraft.crafting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.stream.Stream;

public record Input(ItemStack[] items) {

    public static Input of(Stream<ItemStack> stacks) {
        return new Input(stacks.filter(stack -> !stack.isEmpty()).toArray(ItemStack[]::new));
    }

    public static Input of(Ingredient ingredient) {
        return of(ingredient.items().map(ItemStack::new));
    }

    public ItemStack[] getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.length == 0;
    }
}
