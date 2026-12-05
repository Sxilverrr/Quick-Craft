package com.sxilverr.quickcraft.fabric.client;

import com.sxilverr.quickcraft.QuickCraftCommon;
import com.sxilverr.quickcraft.fabric.FabricConfigBuilder;
import com.sxilverr.quickcraft.fabric.QuickCraftFabric;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ClothConfigScreen {
    private static final String KEY = QuickCraftCommon.MODID + ".configuration.";

    private ClothConfigScreen() {
    }

    public static Screen create(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("Quick Craft"))
                .setSavingRunnable(() -> {
                    QuickCraftFabric.COMMON_CONFIG.save();
                    QuickCraftFabric.CLIENT_CONFIG.save();
                });
        ConfigEntryBuilder eb = builder.entryBuilder();
        addCategory(builder, eb, "Common", QuickCraftFabric.COMMON_CONFIG);
        addCategory(builder, eb, "Client", QuickCraftFabric.CLIENT_CONFIG);
        return builder.build();
    }

    private static void addCategory(ConfigBuilder builder, ConfigEntryBuilder eb, String title, FabricConfigBuilder config) {
        ConfigCategory category = builder.getOrCreateCategory(Component.literal(title));
        Map<String, SubCategoryBuilder> sections = new LinkedHashMap<>();
        for (FabricConfigBuilder.Entry<?> entry : config.entries()) {
            AbstractConfigListEntry<?> field = field(eb, entry);
            if (entry.section.isEmpty()) category.addEntry(field);
            else sections.computeIfAbsent(entry.section, s -> eb.startSubCategory(Component.translatable(KEY + s))).add(field);
        }
        sections.values().forEach(section -> category.addEntry(section.build()));
    }

    @SuppressWarnings("unchecked")
    private static AbstractConfigListEntry<?> field(ConfigEntryBuilder eb, FabricConfigBuilder.Entry<?> entry) {
        Component name = Component.translatable(KEY + entry.name);
        String tooltipKey = KEY + entry.name + ".tooltip";
        Component[] tooltip = I18n.exists(tooltipKey) ? new Component[]{Component.translatable(tooltipKey)} : new Component[0];
        Optional<Component> invalid = Optional.of(Component.translatable(KEY + "invalid"));
        if (entry.def instanceof Boolean def) {
            FabricConfigBuilder.Entry<Boolean> e = (FabricConfigBuilder.Entry<Boolean>) entry;
            return eb.startBooleanToggle(name, e.get()).setDefaultValue(def).setTooltip(tooltip).setSaveConsumer(e::set).build();
        }
        if (entry.def instanceof Integer def) {
            FabricConfigBuilder.Entry<Integer> e = (FabricConfigBuilder.Entry<Integer>) entry;
            return eb.startIntField(name, e.get()).setMin((int) e.min).setMax((int) e.max).setDefaultValue(def)
                    .setTooltip(tooltip).setSaveConsumer(e::set).build();
        }
        if (entry.def instanceof Double def) {
            FabricConfigBuilder.Entry<Double> e = (FabricConfigBuilder.Entry<Double>) entry;
            return eb.startDoubleField(name, e.get()).setMin(e.min).setMax(e.max).setDefaultValue(def)
                    .setTooltip(tooltip).setSaveConsumer(e::set).build();
        }
        if (entry.def instanceof String def) {
            FabricConfigBuilder.Entry<String> e = (FabricConfigBuilder.Entry<String>) entry;
            return eb.startStrField(name, e.get()).setDefaultValue(def).setTooltip(tooltip)
                    .setErrorSupplier(value -> e.accepts(value) ? Optional.empty() : invalid).setSaveConsumer(e::set).build();
        }
        FabricConfigBuilder.Entry<List<? extends String>> e = (FabricConfigBuilder.Entry<List<? extends String>>) entry;
        return eb.startStrList(name, new ArrayList<>(e.get())).setDefaultValue(new ArrayList<>(e.def)).setTooltip(tooltip)
                .setCellErrorSupplier(value -> e.accepts(value) ? Optional.empty() : invalid)
                .setSaveConsumer(value -> e.set(List.copyOf(value))).build();
    }
}
