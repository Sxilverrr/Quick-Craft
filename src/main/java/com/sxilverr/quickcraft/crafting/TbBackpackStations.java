package com.sxilverr.quickcraft.crafting;

import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import com.tiviacz.travelersbackpack.inventory.UpgradeManager;
import com.tiviacz.travelersbackpack.inventory.upgrades.crafting.CraftingUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.function.Function;
import java.util.function.Predicate;

public final class TbBackpackStations {
    private TbBackpackStations() {
    }

    public static void scan(Player player, StationSink sink, ItemStack wearing, Predicate<ItemStack> isBackpack,
                            Function<BlockEntity, BackpackWrapper> blockWrapper) {
        if (!hasCraftingUpgrade(player, wearing, isBackpack, blockWrapper)) return;
        sink.offer(Station.CRAFTING, StationRules.item("travelersbackpack:crafting_upgrade"), StationSink.UPGRADE);
    }

    private static boolean hasCraftingUpgrade(Player player, ItemStack wearing, Predicate<ItemStack> isBackpack,
                                              Function<BlockEntity, BackpackWrapper> blockWrapper) {
        try {
            if (hasCrafting(wearing, isBackpack)) return true;
            Inventory inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (hasCrafting(inv.getItem(i), isBackpack)) return true;
            }
            return nearbyBlockHasCrafting(player, blockWrapper);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static boolean hasCrafting(ItemStack stack, Predicate<ItemStack> isBackpack) {
        if (stack.isEmpty() || !isBackpack.test(stack)) return false;
        return hasCrafting(BackpackWrapper.fromStack(stack));
    }

    private static boolean hasCrafting(BackpackWrapper wrapper) {
        if (wrapper == null) return false;
        UpgradeManager upgrades = wrapper.getUpgradeManager();
        return upgrades != null && upgrades.getUpgrade(CraftingUpgrade.class).isPresent();
    }

    private static boolean nearbyBlockHasCrafting(Player player, Function<BlockEntity, BackpackWrapper> blockWrapper) {
        Level level = player.level();
        BlockPos center = player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -Stations.RANGE; x <= Stations.RANGE; x++) {
            for (int y = -Stations.RANGE; y <= Stations.RANGE; y++) {
                for (int z = -Stations.RANGE; z <= Stations.RANGE; z++) {
                    pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be != null && hasCrafting(blockWrapper.apply(be))) return true;
                }
            }
        }
        return false;
    }
}
