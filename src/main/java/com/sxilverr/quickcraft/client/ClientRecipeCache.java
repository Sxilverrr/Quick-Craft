package com.sxilverr.quickcraft.client;

import com.sxilverr.quickcraft.crafting.ItemOrigins;
import com.sxilverr.quickcraft.crafting.RecipeResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.Collection;
import java.util.List;

public final class ClientRecipeCache {
    private static Collection<RecipeHolder<?>> synced = List.of();
    private static RecipeResolver resolver;
    private static Collection<RecipeHolder<?>> bound;

    private ClientRecipeCache() {
    }

    public static void setSynced(Collection<RecipeHolder<?>> recipes) {
        synced = List.copyOf(recipes);
    }

    public static Collection<RecipeHolder<?>> recipes() {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        return server != null ? server.getRecipeManager().getRecipes() : synced;
    }

    public static RecipeResolver get(ClientLevel level) {
        Collection<RecipeHolder<?>> recipes = recipes();
        if (resolver == null || bound != recipes) {
            resolver = new RecipeResolver(recipes, level);
            bound = recipes;
        }
        return resolver;
    }

    public static boolean hasRecipe(ClientLevel level, ItemStack target) {
        return get(level).canCraft(target)
                || !ItemOrigins.recipes(recipes(), level, target).isEmpty()
                || !ClientHarvestSources.of(target.getItem()).isEmpty();
    }
}
