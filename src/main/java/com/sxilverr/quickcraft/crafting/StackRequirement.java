package com.sxilverr.quickcraft.crafting;

import com.sxilverr.quickcraft.platform.Services;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@FunctionalInterface
public interface StackRequirement {
    StackRequirement NONE = stack -> true;
    StackRequirement ENERGY = stack -> Services.STATIONS.hasEnergy(stack);

    boolean test(ItemStack stack);

    static StackRequirement flag(String nbtKey, String componentId) {
        return stack -> {
            Identifier id = Identifier.tryParse(componentId);
            if (id == null) return false;
            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(id);
            return type != null && stack.has(type);
        };
    }
}
