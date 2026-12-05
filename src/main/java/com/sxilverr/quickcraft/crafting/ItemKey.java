package com.sxilverr.quickcraft.crafting;

import com.mojang.serialization.Dynamic;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

public final class ItemKey {
    private final Item item;
    private final Object data;

    private ItemKey(Item item, Object data) {
        this.item = item;
        this.data = data;
    }

    public static ItemKey of(ItemStack stack) {
        DataComponentPatch patch = withoutDamage(stack, stack.getComponentsPatch());
        return new ItemKey(stack.getItem(), patch.isEmpty() ? null : patch);
    }

    private static DataComponentPatch withoutDamage(ItemStack stack, DataComponentPatch patch) {
        if (patch.isEmpty() || !stack.isDamageableItem()) return patch;
        return patch.forget(type -> type == DataComponents.DAMAGE);
    }

    public String toKey() {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        String base = id == null ? "minecraft:air" : id.toString();
        return data == null ? base : base + encode();
    }

    private String encode() {
        return DataComponentPatch.CODEC.encodeStart(NbtOps.INSTANCE, (DataComponentPatch) data)
                .result().map(Tag::toString).orElse("");
    }

    public static ItemKey parse(String key) {
        if (key == null || key.isEmpty()) return null;
        int brace = key.indexOf('{');
        String id = brace < 0 ? key : key.substring(0, brace);
        Item item = StationRules.item(id);
        if (item == null) return null;
        Object data = null;
        if (brace >= 0) {
            try {
                data = decode(key.substring(brace));
            } catch (Exception e) {
                return null;
            }
        }
        if (data == null) return new ItemKey(item, null);
        return of(new ItemKey(item, data).toStack(1));
    }

    private static Object decode(String text) throws Exception {
        CompoundTag tag = TagParser.parseCompoundFully(text);
        DataComponentPatch patch = DataComponentPatch.CODEC
                .parse(new Dynamic<>(NbtOps.INSTANCE, tag)).result().orElse(null);
        return patch == null || patch.isEmpty() ? null : patch;
    }

    public Item item() {
        return item;
    }

    public boolean isLoose() {
        return data == null;
    }

    public ItemKey loose() {
        return data == null ? this : new ItemKey(item, null);
    }

    public boolean sameItem(ItemKey other) {
        return other != null && item == other.item;
    }

    public ItemStack toStack(int count) {
        ItemStack stack = new ItemStack(item, count);
        if (data == null) return stack;
        stack.applyComponents((DataComponentPatch) data);
        return stack;
    }

    public boolean matches(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == item && equals(of(stack));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemKey k)) return false;
        return item == k.item && Objects.equals(data, k.data);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, data);
    }
}
