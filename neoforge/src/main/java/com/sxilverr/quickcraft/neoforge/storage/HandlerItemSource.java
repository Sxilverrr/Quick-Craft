package com.sxilverr.quickcraft.neoforge.storage;

import com.sxilverr.quickcraft.storage.ItemSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

public class HandlerItemSource implements ItemSource {
    private static final int MAX_DRAIN_ROUNDS = 256;

    private final ResourceHandler<ItemResource> handler;
    private final ItemStack icon;

    public HandlerItemSource(ResourceHandler<ItemResource> handler, ItemStack icon) {
        this.handler = handler;
        this.icon = icon;
    }

    @Override
    public ItemStack sourceIcon() {
        return icon;
    }

    @Override
    public List<ItemStack> snapshot() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < handler.size(); i++) {
            ItemResource resource = handler.getResource(i);
            int amount = handler.getAmountAsInt(i);
            if (resource.isEmpty() || amount <= 0 || !extractable(i, resource)) continue;
            out.add(resource.toStack(amount));
        }
        return out;
    }

    private boolean extractable(int index, ItemResource resource) {
        try (Transaction tx = Transaction.openRoot()) {
            return handler.extract(index, resource, 1, tx) > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public int extract(ItemStack representative, int amount, boolean simulate) {
        if (representative.isEmpty() || amount <= 0) return 0;
        ItemResource resource = ItemResource.of(representative);
        try (Transaction tx = Transaction.openRoot()) {
            int taken = 0;
            for (int round = 0; round < MAX_DRAIN_ROUNDS && taken < amount; round++) {
                int got = handler.extract(resource, amount - taken, tx);
                if (got <= 0) break;
                taken += got;
            }
            if (!simulate) tx.commit();
            return taken;
        }
    }

    @Override
    public ItemStack insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = ResourceHandlerUtil.insertStacking(handler, ItemResource.of(stack), stack.getCount(), tx);
            if (!simulate) tx.commit();
            return stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    @Override
    public int totalSlots() {
        return handler.size();
    }

    @Override
    public int freeSlots() {
        int free = 0;
        for (int i = 0; i < handler.size(); i++) {
            if (handler.getResource(i).isEmpty() || handler.getAmountAsLong(i) <= 0) free++;
        }
        return free;
    }
}
