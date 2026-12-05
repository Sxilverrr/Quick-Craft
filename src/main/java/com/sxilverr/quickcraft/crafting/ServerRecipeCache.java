package com.sxilverr.quickcraft.crafting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeManager;

public final class ServerRecipeCache {
    private static RecipeResolver resolver;
    private static RecipeManager boundManager;

    private ServerRecipeCache() {
    }

    public static RecipeResolver get(ServerLevel level) {
        RecipeManager manager = level.recipeAccess();
        if (resolver == null || boundManager != manager) {
            resolver = new RecipeResolver(manager.getRecipes(), level);
            boundManager = manager;
        }
        return resolver;
    }

    public static void clear() {
        resolver = null;
        boundManager = null;
    }
}
