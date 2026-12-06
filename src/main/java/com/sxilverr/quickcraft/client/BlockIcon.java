package com.sxilverr.quickcraft.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockIcon {
    private BlockIcon() {
    }

    public static void render(GuiGraphicsExtractor graphics, int x, int y, int w, int h, BlockState state) {
        IconPip.submit(graphics, null, state, x + w / 2.0F, y + h / 2.0F, Math.min(w, h) * 0.62F, 0.9F, 30.0F, 225.0F);
    }
}
