package com.sxilverr.quickcraft.network;

import com.sxilverr.quickcraft.QuickCraftCommon;
import com.sxilverr.quickcraft.client.ClientDepositTargets;
import com.sxilverr.quickcraft.crafting.ItemKey;
import com.sxilverr.quickcraft.crafting.MachineRecipeOption;
import com.sxilverr.quickcraft.crafting.Stations;
import com.sxilverr.quickcraft.platform.Services;
import com.sxilverr.quickcraft.storage.LabeledSource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class QuickCraftNetwork {
    public static final String PROTOCOL = "5";

    private QuickCraftNetwork() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(QuickCraftCommon.MODID, path);
    }

    public static void sendCraftRequest(ItemStack target, int quantity, Map<ItemKey, Identifier> overrides,
                                        Map<String, Item> ingredientChoices, String destinationId,
                                        List<MachineRecipeOption> machines) {
        Services.PLATFORM.sendToServer(new CraftRequestPacket(target, quantity, overrides, ingredientChoices, destinationId, machines));
    }

    public static void sendHarvestSources(ServerPlayer player, Map<Item, List<Block>> sources) {
        Services.PLATFORM.sendToPlayer(player, new HarvestSourcesPacket(sources));
    }

    public static void requestDepositTargets() {
        Services.PLATFORM.sendToServer(DepositTargetsRequestPacket.INSTANCE);
    }

    public static void sendDepositTargets(ServerPlayer player, List<LabeledSource> targets) {
        List<ClientDepositTargets.Target> entries = new ArrayList<>(targets.size());
        for (LabeledSource target : targets) {
            entries.add(new ClientDepositTargets.Target(target.id(), target.pickerLabel(), target.icon(),
                    target.source().freeSlots(), target.source().totalSlots()));
        }
        Services.PLATFORM.sendToPlayer(player, new DepositTargetsResponsePacket(entries));
    }

    public static void requestAvailability(Collection<ItemKey> keys) {
        if (keys.isEmpty()) return;
        List<ItemStack> stacks = new ArrayList<>(keys.size());
        for (ItemKey key : keys) stacks.add(key.toStack(1));
        Services.PLATFORM.sendToServer(new AvailabilityRequestPacket(stacks));
    }

    public static void sendAvailability(ServerPlayer player, Map<ItemKey, Integer> counts,
                                        Map<ItemKey, ItemStack> sources, Map<ItemKey, ItemStack> samples, Stations stations) {
        Services.PLATFORM.sendToPlayer(player, new AvailabilityResponsePacket(counts, sources, samples, stations));
    }
}
