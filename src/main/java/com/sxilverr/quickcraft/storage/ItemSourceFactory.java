package com.sxilverr.quickcraft.storage;

import com.sxilverr.quickcraft.DepositBlacklist;
import com.sxilverr.quickcraft.config.QuickCraftConfig;
import com.sxilverr.quickcraft.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public final class ItemSourceFactory {
    private ItemSourceFactory() {
    }

    public static List<LabeledSource> scan(ServerPlayer player, int scanRange) {
        List<LabeledSource> out = new ArrayList<>();
        out.add(new LabeledSource(LabeledSource.SELF_ID, Component.translatable("quickcraft.source.my_inventory"), new ItemStack(Items.PLAYER_HEAD),
                null, Services.PLATFORM.playerInventory(player), true));

        Set<Identifier> extraSources = QuickCraftConfig.extraSources();
        DepositBlacklist blacklist = QuickCraftConfig.depositBlacklist();

        if (scanRange > 0) addNearbyContainers(player, scanRange, out, blacklist, extraSources);
        Services.PLATFORM.addModSources(player, out);
        addExtraItemSources(player, extraSources, blacklist, out);

        return out;
    }

    public static String posKey(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static void addNearbyContainers(ServerPlayer player, int range, List<LabeledSource> out,
                                            DepositBlacklist blacklist, Set<Identifier> extraSources) {
        Level level = player.level();
        BlockPos center = player.blockPosition();
        Set<Long> mergedChests = new HashSet<>();
        boolean storageDrawers = Services.PLATFORM.isModLoaded("storagedrawers");
        List<BlockEntity> drawers = storageDrawers ? new ArrayList<>() : null;
        Set<Object> seenNetworks = storageDrawers ? Collections.newSetFromMap(new IdentityHashMap<>()) : null;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    BlockEntity be = level.getBlockEntity(cursor);
                    if (be != null && storageDrawers) be = StorageDrawersNetworks.resolve(be, seenNetworks, drawers);
                    if (be == null) continue;
                    BlockPos pos = be.getBlockPos();
                    BlockState state = level.getBlockState(pos);
                    Block block = state.getBlock();

                    if (Services.PLATFORM.addModBlockSource(be, pos, out)) continue;

                    if (be instanceof ChestBlockEntity && block instanceof ChestBlock
                            && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                        if (!mergedChests.add(pos.asLong())) continue;
                        addDoubleChest(level, be, pos, state, block, blacklist, mergedChests, out);
                        continue;
                    }

                    addBlockSource(level, be, blacklist, extraSources, out);
                }
            }
        }
        if (storageDrawers) {
            for (BlockEntity drawer : StorageDrawersNetworks.unlinked(drawers, seenNetworks)) {
                addBlockSource(level, drawer, blacklist, extraSources, out);
            }
        }
    }

    private static void addBlockSource(Level level, BlockEntity be, DepositBlacklist blacklist,
                                       Set<Identifier> extraSources, List<LabeledSource> out) {
        BlockPos pos = be.getBlockPos();
        Block block = be.getBlockState().getBlock();
        ItemStack blockItem = new ItemStack(block);
        ItemStack icon = blockItem.isEmpty() ? new ItemStack(Items.CHEST) : blockItem;
        ItemSource source = Services.PLATFORM.blockStorage(level, pos, icon);
        if (source == null) return;
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
        boolean canDeposit = depositable(be, block, blacklist)
                || (extraSources.contains(blockId) && !blacklist.matches(block));
        out.add(new LabeledSource("block:" + posKey(pos), icon.getHoverName(),
                icon, pos, source, canDeposit));
    }

    private static void addExtraItemSources(ServerPlayer player, Set<Identifier> extraSources,
                                            DepositBlacklist blacklist, List<LabeledSource> out) {
        if (extraSources.isEmpty()) return;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id == null || !extraSources.contains(id)) continue;
            ItemStack icon = stack.copy();
            ItemSource source = Services.PLATFORM.itemStorage(player, i, icon);
            if (source == null) continue;
            out.add(new LabeledSource("extra:" + i, stack.getHoverName(), icon, null,
                    source, !blacklist.matches(stack.getItem())));
        }
    }

    private static void addDoubleChest(Level level, BlockEntity be, BlockPos pos, BlockState state, Block block,
                                       DepositBlacklist blacklist, Set<Long> mergedChests, List<LabeledSource> out) {
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
        mergedChests.add(other.asLong());
        if (!(be instanceof Container thisHalf)) return;
        BlockEntity otherBe = level.getBlockEntity(other);
        Container container = otherBe instanceof Container otherHalf
                ? new CompoundContainer(thisHalf, otherHalf) : thisHalf;
        BlockPos primary = pos.asLong() <= other.asLong() ? pos : other;
        ItemStack blockItem = new ItemStack(block);
        ItemStack icon = blockItem.isEmpty() ? new ItemStack(Items.CHEST) : blockItem;
        out.add(new LabeledSource("block:" + posKey(primary), Component.translatable("quickcraft.source.double_chest"), icon, primary,
                Services.PLATFORM.containerStorage(container, icon), depositable(be, block, blacklist)));
    }

    private static boolean depositable(BlockEntity be, Block block, DepositBlacklist blacklist) {
        return !isMachine(be) && !blacklist.matches(block);
    }

    private static boolean isMachine(BlockEntity be) {
        return be instanceof AbstractFurnaceBlockEntity
                || be instanceof HopperBlockEntity
                || be instanceof DispenserBlockEntity
                || be instanceof BrewingStandBlockEntity;
    }
}
