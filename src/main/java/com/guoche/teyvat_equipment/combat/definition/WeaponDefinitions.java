package com.guoche.teyvat_equipment.combat.definition;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class WeaponDefinitions {
    public static final ResourceLocation SKYWARD_BLADE = TeyvatEquipment.id("skyward_blade");
    public static final ResourceLocation JADE_SPEAR = TeyvatEquipment.id("primordial_jade_winged_spear");
    public static final ResourceLocation AMOS_BOW = TeyvatEquipment.id("amos_bow");
    public static final ResourceLocation TOME = TeyvatEquipment.id("tome_of_the_eternal_flow");
    public static final ResourceLocation MOONGLOW = TeyvatEquipment.id("everlasting_moonglow");
    public static final ResourceLocation RAIDEN = TeyvatEquipment.id("engulfing_lightning");
    public static final ResourceLocation PINES = TeyvatEquipment.id("song_of_broken_pines");
    public static final ResourceLocation MISTSPLITTER = TeyvatEquipment.id("mistsplitter_reforged");
    public static final ResourceLocation FREEDOM = TeyvatEquipment.id("freedom_sworn");
    public static final ResourceLocation TRANSCENDENCE = TeyvatEquipment.id("a_teaspoon_of_transcendence");
    public static final ResourceLocation DULL_BLADE = TeyvatEquipment.id("dull_blade");
    private static final String DIRECTORY = "/data/teyvat_equipment/weapon_definitions/";
    private static final String INDEX = DIRECTORY + "index.json";
    private static final Map<ResourceLocation, Entry> ENTRIES = loadIndex();

    private WeaponDefinitions() {
    }

    public static WeaponDefinition get(ResourceLocation id) {
        return ENTRIES.get(id).definition();
    }

    public static Collection<Entry> entries() {
        return ENTRIES.values();
    }

    private static Map<ResourceLocation, Entry> loadIndex() {
        var paths = decode(INDEX, read(INDEX), Codec.STRING.listOf(1, Integer.MAX_VALUE));
        var entries = new LinkedHashMap<ResourceLocation, Entry>();
        for (String path : paths) {
            if (!path.matches("[a-z0-9_]+") || path.equals("index")) {
                throw new IllegalStateException("Invalid weapon ID in " + INDEX + ": " + path);
            }
            var id = TeyvatEquipment.id(path);
            if (entries.containsKey(id)) {
                throw new IllegalStateException("Duplicate weapon ID in " + INDEX + ": " + id);
            }
            String file = DIRECTORY + path + ".json";
            var json = read(file);
            entries.put(id, new Entry(id, file, json, decode(file, json, WeaponDefinition.CODEC)));
        }
        return Collections.unmodifiableMap(entries);
    }

    private static JsonElement read(String path) {
        try (var stream = WeaponDefinitions.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing weapon definition " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException failure) {
            throw new IllegalStateException("Could not read weapon definition " + path, failure);
        }
    }

    private static <T> T decode(String path, JsonElement json, Codec<T> codec) {
        try {
            return codec.parse(JsonOps.INSTANCE, json).getOrThrow();
        } catch (RuntimeException failure) {
            throw new IllegalStateException("Invalid weapon definition " + path + ": " + failure.getMessage(), failure);
        }
    }

    public static final class Entry {
        private final ResourceLocation id;
        private final String path;
        private final JsonElement json;
        private final WeaponDefinition definition;

        private Entry(ResourceLocation id, String path, JsonElement json, WeaponDefinition definition) {
            this.id = id;
            this.path = path;
            this.json = json;
            this.definition = definition;
        }

        public ResourceLocation id() {
            return id;
        }

        public WeaponDefinition definition() {
            return definition;
        }

        public <T> T decode(Codec<T> codec) {
            return WeaponDefinitions.decode(path, json, codec);
        }
    }
}
