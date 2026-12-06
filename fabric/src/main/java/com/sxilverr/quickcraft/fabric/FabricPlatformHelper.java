package com.sxilverr.quickcraft.fabric;

import com.sxilverr.quickcraft.platform.IPlatformHelper;
import com.sxilverr.quickcraft.storage.ItemSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;

import java.nio.file.Path;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public ItemStack getCraftingRemainder(ItemStack stack) {
        ItemStackTemplate remainder = stack.getCraftingRemainder();
        return remainder == null ? ItemStack.EMPTY : remainder.create();
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public ItemSource playerInventory(ServerPlayer player) {
        return new StorageItemSource(new CombinedSlottedStorage<>(
                PlayerInventoryStorage.of(player).getSlots().subList(0, Inventory.INVENTORY_SIZE)), ItemStack.EMPTY);
    }

    @Override
    public ItemSource blockStorage(Level level, BlockPos pos, ItemStack icon) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, null);
        return storage == null ? null : new StorageItemSource(storage, icon);
    }

    @Override
    public ItemSource containerStorage(Container container, ItemStack icon) {
        return new StorageItemSource(ContainerStorage.of(container, null), icon);
    }

    @Override
    public ItemSource itemStorage(ServerPlayer player, int slot, ItemStack icon) {
        Storage<ItemVariant> storage = ContainerItemContext.ofPlayerSlot(player, PlayerInventoryStorage.of(player).getSlots().get(slot))
                .find(ItemStorage.ITEM);
        return storage == null ? null : new StorageItemSource(storage, icon);
    }
}
