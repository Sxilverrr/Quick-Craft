package com.sxilverr.quickcraft.neoforge;

import com.sxilverr.quickcraft.neoforge.storage.HandlerItemSource;
import com.sxilverr.quickcraft.neoforge.storage.SophisticatedBackpackSource;
import com.sxilverr.quickcraft.platform.IPlatformHelper;
import com.sxilverr.quickcraft.storage.ItemSource;
import com.sxilverr.quickcraft.storage.LabeledSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

import java.nio.file.Path;
import java.util.List;

public class NeoForgePlatformHelper implements IPlatformHelper {

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public ItemStack getCraftingRemainder(ItemStack stack) {
        ItemStackTemplate remainder = stack.getCraftingRemainder();
        return remainder == null ? ItemStack.EMPTY : remainder.create();
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public ItemSource playerInventory(ServerPlayer player) {
        return new HandlerItemSource(RangedResourceHandler.of(PlayerInventoryWrapper.of(player), 0, Inventory.INVENTORY_SIZE), ItemStack.EMPTY);
    }

    @Override
    public ItemSource blockStorage(Level level, BlockPos pos, ItemStack icon) {
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, null);
        return handler == null ? null : new HandlerItemSource(handler, icon);
    }

    @Override
    public ItemSource containerStorage(Container container, ItemStack icon) {
        return new HandlerItemSource(VanillaContainerWrapper.of(container), icon);
    }

    @Override
    public ItemSource itemStorage(ServerPlayer player, int slot, ItemStack icon) {
        ResourceHandler<ItemResource> handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Item.ITEM);
        return handler == null ? null : new HandlerItemSource(handler, icon);
    }

    @Override
    public boolean addModBlockSource(BlockEntity be, BlockPos pos, List<LabeledSource> out) {
        if (!isModLoaded("sophisticatedbackpacks")) return false;
        Identifier id = BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock());
        if (!"sophisticatedbackpacks".equals(id.getNamespace()) || !id.getPath().endsWith("backpack")) return false;
        SophisticatedBackpackSource.addBlock(be, pos, out);
        return true;
    }

    @Override
    public void addModSources(ServerPlayer player, List<LabeledSource> out) {
        if (isModLoaded("sophisticatedbackpacks")) SophisticatedBackpackSource.addBackpacks(player, out);
    }
}
