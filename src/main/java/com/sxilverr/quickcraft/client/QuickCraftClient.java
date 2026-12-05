package com.sxilverr.quickcraft.client;

import com.sxilverr.quickcraft.QuickCraftCommon;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class QuickCraftClient {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(QuickCraftCommon.MODID, "quickcraft"));

    public static final KeyMapping OPEN_KEY = new KeyMapping(
            "key.quickcraft.open", GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping SCROLL_UP_KEY = new KeyMapping(
            "key.quickcraft.scroll_up", GLFW.GLFW_KEY_UP, CATEGORY);
    public static final KeyMapping SCROLL_DOWN_KEY = new KeyMapping(
            "key.quickcraft.scroll_down", GLFW.GLFW_KEY_DOWN, CATEGORY);
    public static final KeyMapping SHOW_RECIPE_KEY = new KeyMapping(
            "key.quickcraft.show_recipe", GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping SHOW_USES_KEY = new KeyMapping(
            "key.quickcraft.show_uses", GLFW.GLFW_KEY_U, CATEGORY);

    public static final List<KeyMapping> KEYS = List.of(OPEN_KEY, SCROLL_UP_KEY, SCROLL_DOWN_KEY, SHOW_RECIPE_KEY, SHOW_USES_KEY);

    private QuickCraftClient() {
    }
}
