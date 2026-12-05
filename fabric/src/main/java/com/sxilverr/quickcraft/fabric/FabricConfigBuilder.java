package com.sxilverr.quickcraft.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sxilverr.quickcraft.config.ConfigBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class FabricConfigBuilder implements ConfigBuilder {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Entry<T> implements Supplier<T> {
        public final String section;
        public final String name;
        public final T def;
        public final double min;
        public final double max;
        private final Predicate<Object> validator;
        private T value;

        private Entry(String section, String name, T def, double min, double max, Predicate<Object> validator) {
            this.section = section;
            this.name = name;
            this.def = def;
            this.min = min;
            this.max = max;
            this.validator = validator;
            this.value = def;
        }

        @Override
        public T get() {
            return value;
        }

        public void set(T value) {
            this.value = value;
        }

        public boolean accepts(Object value) {
            if (def instanceof Number && value instanceof Number number) return number.doubleValue() >= min && number.doubleValue() <= max;
            return validator == null || validator.test(value);
        }

        @SuppressWarnings("unchecked")
        private void read(JsonElement element) {
            value = def;
            if (element == null) return;
            try {
                Object parsed;
                if (def instanceof Boolean) parsed = element.getAsJsonPrimitive().isBoolean() ? element.getAsBoolean() : null;
                else if (def instanceof Integer) parsed = element.getAsInt();
                else if (def instanceof Double) parsed = element.getAsDouble();
                else if (def instanceof String) parsed = element.getAsJsonPrimitive().isString() ? element.getAsString() : null;
                else {
                    List<String> list = new ArrayList<>();
                    for (JsonElement item : element.getAsJsonArray()) {
                        String text = item.getAsString();
                        if (validator == null || validator.test(text)) list.add(text);
                    }
                    parsed = list;
                }
                if (parsed != null && (parsed instanceof List || accepts(parsed))) value = (T) parsed;
            } catch (RuntimeException ignored) {
            }
        }
    }

    private final String fileName;
    private final List<Entry<?>> entries = new ArrayList<>();
    private String section = "";

    public FabricConfigBuilder(String fileName) {
        this.fileName = fileName;
    }

    public List<Entry<?>> entries() {
        return entries;
    }

    public FabricConfigBuilder load() {
        Path path = path();
        JsonObject root = new JsonObject();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed.isJsonObject()) root = parsed.getAsJsonObject();
            } catch (IOException | JsonParseException | IllegalStateException ignored) {
            }
        }
        for (Entry<?> entry : entries) {
            JsonObject holder = entry.section.isEmpty() ? root
                    : root.get(entry.section) instanceof JsonObject nested ? nested : null;
            entry.read(holder == null ? null : holder.get(entry.name));
        }
        save();
        return this;
    }

    public void save() {
        JsonObject root = new JsonObject();
        for (Entry<?> entry : entries) {
            JsonObject holder = root;
            if (!entry.section.isEmpty()) {
                if (!root.has(entry.section)) root.add(entry.section, new JsonObject());
                holder = root.getAsJsonObject(entry.section);
            }
            holder.add(entry.name, GSON.toJsonTree(entry.get()));
        }
        try (Writer writer = Files.newBufferedWriter(path())) {
            GSON.toJson(root, writer);
        } catch (IOException ignored) {
        }
    }

    private Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(fileName);
    }

    private <T> Entry<T> add(String name, T def, double min, double max, Predicate<Object> validator) {
        Entry<T> entry = new Entry<>(section, name, def, min, max, validator);
        entries.add(entry);
        return entry;
    }

    @Override
    public ConfigBuilder comment(String... lines) {
        return this;
    }

    @Override
    public ConfigBuilder push(String name) {
        section = name;
        return this;
    }

    @Override
    public ConfigBuilder pop() {
        section = "";
        return this;
    }

    @Override
    public Supplier<Boolean> define(String name, boolean def) {
        return add(name, def, 0, 0, null);
    }

    @Override
    public Supplier<String> define(String name, String def) {
        return add(name, def, 0, 0, null);
    }

    @Override
    public Supplier<String> define(String name, String def, Predicate<Object> validator) {
        return add(name, def, 0, 0, validator);
    }

    @Override
    public Supplier<Integer> defineInRange(String name, int def, int min, int max) {
        return add(name, def, min, max, null);
    }

    @Override
    public Supplier<Double> defineInRange(String name, double def, double min, double max) {
        return add(name, def, min, max, null);
    }

    @Override
    public Supplier<List<? extends String>> defineList(String name, List<String> def, String newElement, Predicate<Object> validator) {
        return add(name, (List<? extends String>) List.copyOf(def), 0, 0, validator);
    }
}
