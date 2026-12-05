package com.sxilverr.quickcraft.crafting;

import com.sxilverr.quickcraft.QuickCraftCommon;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RecipeResolver {
    private final RegistryAccess registryAccess;
    private final Map<Item, List<RecipeOption>> byResult = new HashMap<>();
    private final Map<Item, List<Input>> cookedFrom = new HashMap<>();

    public RecipeResolver(Collection<RecipeHolder<?>> recipes, Level level) {
        this.registryAccess = level.registryAccess();
        ContextMap context = SlotDisplayContext.fromLevel(level);
        Map<String, StationRules.RecipeRule> moddedTypes = StationRules.recipeTypes();
        List<RecipeOption> crafting = new ArrayList<>();
        List<RecipeOption> smithing = new ArrayList<>();
        List<RecipeOption> stonecutting = new ArrayList<>();
        List<RecipeOption> modded = new ArrayList<>();
        for (RecipeHolder<?> holder : recipes) {
            Recipe<?> recipe = holder.value();
            ItemStack result = result(recipe, context);
            if (result.isEmpty()) continue;
            Identifier id = holder.id().identifier();
            List<Input> inputs = inputs(recipe);
            if (inputs.isEmpty()) continue;
            if (recipe instanceof CraftingRecipe craftingRecipe) {
                crafting.add(new CraftingRecipeOption(id, craftingRecipe, result, inputs));
            } else if (recipe instanceof SmithingTransformRecipe) {
                smithing.add(new StationRecipeOption(id, result, inputs, Station.SMITHING));
            } else if (recipe instanceof StonecutterRecipe) {
                stonecutting.add(new StationRecipeOption(id, result, inputs, Station.STONECUTTER));
            } else if (recipe instanceof AbstractCookingRecipe) {
                cookedFrom.computeIfAbsent(result.getItem(), k -> new ArrayList<>()).addAll(inputs);
            } else {
                Identifier typeId = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
                StationRules.RecipeRule rule = typeId == null ? null : moddedTypes.get(typeId.toString());
                if (rule != null) modded.add(new StationRecipeOption(id, result, inputs, StationRules.stationFor(recipe, rule)));
            }
        }
        for (List<RecipeOption> kind : List.of(crafting, smithing, stonecutting, modded)) {
            for (RecipeOption option : kind) byResult.computeIfAbsent(option.result().getItem(), k -> new ArrayList<>()).add(option);
        }
        if (!modded.isEmpty()) {
            QuickCraftCommon.LOGGER.info("Quick Craft indexed {} modded station recipe(s)", modded.size());
        }
    }

    static ItemStack result(Recipe<?> recipe, ContextMap context) {
        try {
            for (RecipeDisplay display : recipe.display()) {
                ItemStack result = display.result().resolveForFirstStack(context);
                if (!result.isEmpty()) return result;
            }
        } catch (Throwable ignored) {
        }
        return ItemStack.EMPTY;
    }

    static List<Input> inputs(Recipe<?> recipe) {
        try {
            return recipe.placementInfo().ingredients().stream().map(Input::of).filter(input -> !input.isEmpty()).toList();
        } catch (Throwable t) {
            return List.of();
        }
    }

    public List<Input> cookingInputs(ItemStack output) {
        return cookedFrom.getOrDefault(output.getItem(), List.of());
    }

    public RegistryAccess registryAccess() {
        return registryAccess;
    }

    public boolean canCraft(ItemStack output) {
        return !recipesFor(output).isEmpty();
    }

    public List<RecipeOption> recipesFor(ItemStack output) {
        return byResult.getOrDefault(output.getItem(), List.of());
    }
}
