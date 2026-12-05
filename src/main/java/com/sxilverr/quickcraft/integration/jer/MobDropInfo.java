package com.sxilverr.quickcraft.integration.jer;

import net.minecraft.resources.Identifier;

import java.util.List;

public record MobDropInfo(Identifier entityId, String mobName, List<String> biomes,
                          String lightLevel, String exp, List<DropLine> drops) {
}
