package com.sxilverr.quickcraft.platform;

import com.sxilverr.quickcraft.storage.ItemSource;
import com.sxilverr.quickcraft.storage.LabeledSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.nio.file.Path;
import java.util.List;

public interface IPlatformHelper {

    boolean isModLoaded(String modId);

    Path getConfigDir();

    ItemStack getCraftingRemainder(ItemStack stack);

    void sendToServer(CustomPacketPayload payload);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    ItemSource playerInventory(ServerPlayer player);

    ItemSource blockStorage(Level level, BlockPos pos, ItemStack icon);

    ItemSource containerStorage(Container container, ItemStack icon);

    ItemSource itemStorage(ServerPlayer player, int slot, ItemStack icon);

    default boolean addModBlockSource(BlockEntity be, BlockPos pos, List<LabeledSource> out) {
        return false;
    }

    default void addModSources(ServerPlayer player, List<LabeledSource> out) {
    }
}
