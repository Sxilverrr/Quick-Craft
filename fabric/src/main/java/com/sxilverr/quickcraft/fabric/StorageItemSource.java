package com.sxilverr.quickcraft.fabric;

import com.sxilverr.quickcraft.storage.ItemSource;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class StorageItemSource implements ItemSource {
    private static final int MAX_DRAIN_ROUNDS = 256;

    private final Storage<ItemVariant> storage;
    private final ItemStack icon;

    public StorageItemSource(Storage<ItemVariant> storage, ItemStack icon) {
        this.storage = storage;
        this.icon = icon;
    }

    @Override
    public ItemStack sourceIcon() {
        return icon;
    }

    private List<StorageView<ItemVariant>> views() {
        List<StorageView<ItemVariant>> out = new ArrayList<>();
        for (StorageView<ItemVariant> view : storage) out.add(view);
        return out;
    }

    @Override
    public List<ItemStack> snapshot() {
        List<ItemStack> out = new ArrayList<>();
        for (StorageView<ItemVariant> view : views()) {
            if (view.isResourceBlank() || view.getAmount() <= 0 || !extractable(view)) continue;
            out.add(view.getResource().toStack((int) Math.min(view.getAmount(), Integer.MAX_VALUE)));
        }
        return out;
    }

    private static boolean extractable(StorageView<ItemVariant> view) {
        try (Transaction tx = Transaction.openOuter()) {
            return view.extract(view.getResource(), 1, tx) > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public int extract(ItemStack representative, int amount, boolean simulate) {
        if (representative.isEmpty() || amount <= 0) return 0;
        ItemVariant variant = ItemVariant.of(representative);
        try (Transaction tx = Transaction.openOuter()) {
            int taken = 0;
            for (int round = 0; round < MAX_DRAIN_ROUNDS && taken < amount; round++) {
                long got = storage.extract(variant, amount - taken, tx);
                if (got <= 0) break;
                taken += (int) got;
            }
            if (!simulate) tx.commit();
            return taken;
        }
    }

    @Override
    public ItemStack insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemVariant variant = ItemVariant.of(stack);
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage instanceof SlottedStorage<ItemVariant> slotted
                    ? StorageUtil.insertStacking(slotted.getSlots(), variant, stack.getCount(), tx)
                    : storage.insert(variant, stack.getCount(), tx);
            if (!simulate) tx.commit();
            return stack.copyWithCount(stack.getCount() - (int) inserted);
        }
    }

    @Override
    public int totalSlots() {
        return views().size();
    }

    @Override
    public int freeSlots() {
        int free = 0;
        for (StorageView<ItemVariant> view : views()) {
            if (view.isResourceBlank()) free++;
        }
        return free;
    }
}
