package com.sxilverr.quickcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sxilverr.quickcraft.QuickCraftCommon;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

import org.jspecify.annotations.Nullable;

import java.util.List;

public final class QuickCraftClient {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(QuickCraftCommon.MODID, "quickcraft"));

    public static final KeyMapping OPEN_KEY = new KeyMapping(
            "key.quickcraft.open", InputConstants.KEY_G, CATEGORY);
    public static final KeyMapping SCROLL_UP_KEY = new KeyMapping(
            "key.quickcraft.scroll_up", InputConstants.KEY_UP, CATEGORY);
    public static final KeyMapping SCROLL_DOWN_KEY = new KeyMapping(
            "key.quickcraft.scroll_down", InputConstants.KEY_DOWN, CATEGORY);
    public static final KeyMapping SHOW_RECIPE_KEY = new KeyMapping(
            "key.quickcraft.show_recipe", InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping SHOW_USES_KEY = new KeyMapping(
            "key.quickcraft.show_uses", InputConstants.KEY_U, CATEGORY);

    public static final List<KeyMapping> KEYS = List.of(OPEN_KEY, SCROLL_UP_KEY, SCROLL_DOWN_KEY, SHOW_RECIPE_KEY, SHOW_USES_KEY);

    private QuickCraftClient() {
    }

    public static @Nullable Screen screen() {
        //? if <26.2 {
        return Minecraft.getInstance().screen;
        //?} else
        /*return Minecraft.getInstance().gui.screen();*/
    }

    public static void setScreen(@Nullable Screen screen) {
        //? if <26.2 {
        Minecraft.getInstance().setScreen(screen);
        //?} else
        /*Minecraft.getInstance().gui.setScreen(screen);*/
    }
}
