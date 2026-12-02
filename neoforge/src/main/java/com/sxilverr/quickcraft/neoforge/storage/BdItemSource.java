package com.sxilverr.quickcraft.neoforge.storage;

import com.sxilverr.quickcraft.storage.ItemSource;
import com.sxilverr.quickcraft.storage.LabeledSource;
import com.wintercogs.beyonddimensions.api.dimensionnet.DimensionsNet;
import com.wintercogs.beyonddimensions.api.dimensionnet.UnifiedStorage;
import com.wintercogs.beyonddimensions.api.storage.key.KeyAmount;
import com.wintercogs.beyonddimensions.api.storage.key.impl.ItemStackKey;
import com.wintercogs.beyonddimensions.common.block.entity.NetPathwayBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class BdItemSource implements ItemSource {
    private static final int MAX_REPORT = 1_000_000;

    private final UnifiedStorage storage;
    private final ItemStack icon;

    private BdItemSource(UnifiedStorage storage, ItemStack icon) {
        this.storage = storage;
        this.icon = icon;
    }

    public static LabeledSource ofPlayer(ServerPlayer player, Set<Object> seenNetworks) {
        try {
            return create(DimensionsNet.getPrimaryNetFromPlayer(player), null, seenNetworks);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    public static boolean addPathway(BlockEntity be, Set<Object> seenNetworks, List<LabeledSource> out) {
        try {
            if (!(be instanceof NetPathwayBlockEntity pathway)) return false;
            LabeledSource source = create(pathway.getNet(), be.getBlockPos(), seenNetworks);
            if (source != null) out.add(source);
            return true;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static LabeledSource create(DimensionsNet net, BlockPos pos, Set<Object> seenNetworks) {
        if (net == null || !seenNetworks.add(net)) return null;
        ItemStack icon = icon();
        return new LabeledSource("bd:" + net.getId(), net.getNetworkName(), icon, pos,
                new BdItemSource(net.getUnifiedStorage(), icon), true);
    }

    private static ItemStack icon() {
        Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("beyonddimensions", "net_control")).orElse(null);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Override
    public ItemStack sourceIcon() {
        return icon;
    }

    @Override
    public List<ItemStack> snapshot() {
        List<ItemStack> out = new ArrayList<>();
        for (KeyAmount entry : storage.getStorage()) {
            if (entry.amount() <= 0 || !(entry.key() instanceof ItemStackKey key)) continue;
            out.add(key.copyStackWithCount(Math.min(entry.amount(), MAX_REPORT)));
        }
        return out;
    }

    @Override
    public int extract(ItemStack representative, int amount, boolean simulate) {
        if (representative.isEmpty() || amount <= 0) return 0;
        return (int) Math.min(storage.extract(new ItemStackKey(representative), amount, simulate, false).amount(), amount);
    }

    @Override
    public ItemStack insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        long rest = storage.insert(new ItemStackKey(stack), stack.getCount(), simulate).amount();
        return rest <= 0 ? ItemStack.EMPTY : stack.copyWithCount((int) Math.min(rest, stack.getCount()));
    }
}
