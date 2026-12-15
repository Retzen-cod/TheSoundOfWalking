package io.github.amiralimollaei.mods.thesoundofwalking.sound.pack;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import io.github.amiralimollaei.mods.thesoundofwalking.TheSoundOfWalking;
import io.github.amiralimollaei.mods.thesoundofwalking.sound.acoustics.AcousticsFile;
import io.github.amiralimollaei.mods.thesoundofwalking.util.ResourceUtils.Layer;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundEventRegistration;
import net.minecraft.client.resources.sounds.SoundEventRegistrationSerializer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
//? if >=26.4
//import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** adapts Presence Footsteps packs to the current pack format in memory. */
public final class LegacySoundPack implements SoundPack, SoundPack.SoundEvents {
    private static final String STEREO = "presencefootsteps";
    private static final String MONO = STEREO+"mono";
    private static final String UPSTREAM_EVENT_PREFIX = "pf_presence.";
    private static final String UPSTREAM_SUBTITLE_PREFIX = "subtitles.pf.";
    private static final String NATIVE_EVENT_PREFIX = "walking.";
    private static final String NATIVE_SUBTITLE_PREFIX = "subtitles." + TheSoundOfWalking.MOD_ID;
    private static final Identifier LIBRARY_V2 = Identifier.fromNamespaceAndPath(STEREO, "config/acoustics.json");
    private static final Gson SOUNDS_JSON = new GsonBuilder()
            .registerTypeAdapter(SoundEventRegistration.class, new SoundEventRegistrationSerializer()).create();
    private static final TypeToken<Map<String, SoundEventRegistration>> REGISTRATIONS = new TypeToken<>() {};

    private final MinecraftSoundPack current;
    private final SoundManager sounds;
    private final boolean hasLegacyResources;
    private final Map<String, Integer> packPriorities;
    private final Map<Identifier, Integer> eventPriorities;

    public static SoundPack adapt(ResourceManager resources, SoundManager sounds) {
        return new LegacySoundPack(new MinecraftSoundPack(resources), sounds);
    }

    public static boolean isLegacyNamespace(String namespace) {
        return namespace.equals(STEREO) || namespace.equals(MONO);
    }

    @Nullable
    //? if >=26.4 {
    /*public static WeighedSoundEvents withSubtitleFallback(Identifier event, @Nullable Component subtitle) {
        if (subtitle == null || !(subtitle.getContents() instanceof TranslatableContents original)) {
            return null;
        }
        String key = original.getKey();
    *///?} else {
    public static WeighedSoundEvents withSubtitleFallback(Identifier event, @Nullable String key) {
    //?}
        if (key == null || !key.startsWith(UPSTREAM_SUBTITLE_PREFIX) || !isLegacyNamespace(event.getNamespace())) {
            return null;
        }

        String fallbackKey = NATIVE_SUBTITLE_PREFIX + "." + key.substring(UPSTREAM_SUBTITLE_PREFIX.length());
        Component fallback = Component.translatable(fallbackKey);
        //? if >=26.4 {
        /*return new WeighedSoundEvents(subtitle) {
        *///?} else {
        return new WeighedSoundEvents(event, key) {
        //?}
            @Override
            public Component getSubtitle() {
                Language language = Language.getInstance();
                return !language.has(key) && language.has(fallbackKey) ? fallback : super.getSubtitle();
            }
        };
    }

    private LegacySoundPack(MinecraftSoundPack current, SoundManager sounds) {
        this.current = current;
        this.sounds = sounds;
        hasLegacyResources = hasLegacyResources(current.resources());
        if (!hasLegacyResources) {
            packPriorities = Map.of();
            eventPriorities = Map.of();
            return;
        }
        packPriorities = packPriorities(current.resources());
        eventPriorities = new HashMap<>();
        indexSoundEvents();
    }

    private static boolean hasLegacyResources(ResourceManager resources) {
        var namespaces = resources.getNamespaces();
        return namespaces.contains(STEREO) || namespaces.contains(MONO);
    }

    private static Map<String, Integer> packPriorities(ResourceManager resources) {
        var priorities = new HashMap<String, Integer>();
        var packs = resources.listPacks().iterator();
        for (int priority = 0; packs.hasNext(); priority++) {
            priorities.put(packs.next().packId(), priority);
        }
        return priorities;
    }

    @Override
    public Stream<Layer> config(Identifier id) {
        if (!hasLegacyResources) {
            return current.config(id);
        }
        var legacy = Identifier.fromNamespaceAndPath(STEREO, id.getPath());
        return merge(current.config(legacy), current.config(id), packPriorities);
    }

    @Override
    public <T> Stream<T> configObjects(Identifier id, Function<JsonObject, T> decoder) {
        if (!hasLegacyResources || !id.getPath().equals("config/blockmap.json")) {
            return SoundPack.super.configObjects(id, decoder);
        }
        boolean renameChain = shouldRenameBlock("chain", "iron_chain");
        boolean renameGrass = shouldRenameBlock("grass", "short_grass");
        if (!renameChain && !renameGrass) {
            return SoundPack.super.configObjects(id, decoder);
        }
        Function<JsonObject, T> legacyDecoder = decoder.compose(map -> upgradeBlockKeys(map, renameChain, renameGrass));
        return config(id).map(layer -> layer.object(isLegacyConfig(layer) ? legacyDecoder : decoder))
                .filter(Objects::nonNull);
    }

    private static boolean shouldRenameBlock(String oldPath, String newPath) {
        return !BuiltInRegistries.BLOCK.containsKey(Identifier.withDefaultNamespace(oldPath))
                && BuiltInRegistries.BLOCK.containsKey(Identifier.withDefaultNamespace(newPath));
    }

    private static JsonObject upgradeBlockKeys(JsonObject map, boolean renameChain, boolean renameGrass) {
        var upgraded = new JsonObject();
        map.entrySet().forEach(entry -> {
            String key = entry.getKey();
            String replacement = key;
            if (renameChain && isBlockKey(key, "minecraft:chain")) {
                replacement = "minecraft:iron_chain" + key.substring("minecraft:chain".length());
            } else if (renameGrass && isBlockKey(key, "minecraft:grass")) {
                replacement = "minecraft:short_grass" + key.substring("minecraft:grass".length());
            }

            if (Objects.equals(replacement, key) || !map.has(replacement)) {
                upgraded.add(replacement, entry.getValue());
            }
        });
        return upgraded;
    }

    private static boolean isBlockKey(String key, String blockId) {
        int length = blockId.length();
        return key.startsWith(blockId) && (key.length() == length
                || key.charAt(length) == '.' || key.charAt(length) == '[');
    }

    @Override
    public Stream<Preset> presets() {
        if (!hasLegacyResources) {
            return current.presets();
        }
        return presets(current, packPriorities);
    }

    public static Stream<Preset> presets(ResourceManager resources) {
        var current = new MinecraftSoundPack(resources);
        return hasLegacyResources(resources) ? presets(current, packPriorities(resources)) : current.presets();
    }

    private static Stream<Preset> presets(MinecraftSoundPack current, Map<String, Integer> packPriorities) {
        var split = current.splitPresets(namespace -> namespace.equals(STEREO) || namespace.equals(TheSoundOfWalking.MOD_ID));
        return merge(current.config(LIBRARY_V2), split, packPriorities).flatMap(layer -> {
            if (layer.id().equals(LIBRARY_V2)) {
                return upgradeLibraryV2(layer);
            }
            return Stream.ofNullable(MinecraftSoundPack.decodePreset(layer, !isLegacyConfig(layer)));
        });
    }

    @SuppressWarnings("deprecation")
    private static Stream<Preset> upgradeLibraryV2(Layer layer) {
        var presets = Stream.<Preset>builder();
        layer.read(reader -> AcousticsFile.read(reader, (name, acoustic) -> presets.add(new Preset(name, acoustic, false)), false));
        return presets.build();
    }

    private static Stream<Layer> merge(Stream<Layer> first, Stream<Layer> second, Map<String, Integer> packPriorities) {
        return Stream.concat(first, second).sorted(
                Comparator.comparingInt((Layer layer) -> packPriority(layer, packPriorities))
                        .thenComparing(layer -> !isLegacyConfig(layer))
        );
    }

    private int packPriority(Layer layer) {
        return packPriority(layer, packPriorities);
    }

    private static int packPriority(Layer layer, Map<String, Integer> packPriorities) {
        return packPriorities.getOrDefault(layer.resource().sourcePackId(), -1);
    }

    private static boolean isLegacyConfig(Layer layer) {
        return layer.id().getNamespace().equals(STEREO);
    }

    @Override
    public void forEachEntityMap(BiConsumer<Identifier, Stream<? extends ConfigLayer>> consumer) {
        current.forEachEntityMap(consumer);
    }

    @Override
    public SoundEvents soundEvents() {
        return this;
    }

    @Override
    public Identifier preferred(Identifier requested, boolean local) {
        String path = nativePath(requested.getPath());
        if (!path.equals(requested.getPath())) {
            requested = Identifier.fromNamespaceAndPath(requested.getNamespace(), path);
        }
        if (!hasLegacyResources) {
            return requested;
        }
        var matching = preferredVariant(requested, local);
        if (matching != null) {
            return matching;
        }
        var other = Identifier.fromNamespaceAndPath(SoundEvents.namespace(!local), requested.getPath());
        var alternate = preferredVariant(other, !local);
        return alternate == null ? requested : alternate;
    }

    private Identifier preferredVariant(Identifier requested, boolean local) {
        String path = requested.getPath();
        if (path.startsWith(NATIVE_EVENT_PREFIX)) {
            path = UPSTREAM_EVENT_PREFIX + path.substring(NATIVE_EVENT_PREFIX.length());
        }
        var legacy = Identifier.fromNamespaceAndPath(local ? STEREO : MONO, path);
        boolean currentPlayable = SoundEvents.isPlayable(requested, sounds);
        if (SoundEvents.isPlayable(legacy, sounds) && (!currentPlayable
                || eventPriorities.getOrDefault(legacy, -1) > eventPriorities.getOrDefault(requested, -1))) {
            return legacy;
        }
        return currentPlayable ? requested : null;
    }

    @Override
    public Identifier fallbackAlias(Identifier requested) {
        String namespace = requested.getNamespace();
        String path = requested.getPath();
        if (isLegacyNamespace(namespace)) {
            return Identifier.fromNamespaceAndPath(SoundEvents.namespace(namespace.equals(STEREO)), nativePath(path));
        }
        if (path.startsWith(UPSTREAM_EVENT_PREFIX)
                && (namespace.equals(SoundEvents.namespace(true)) || namespace.equals(SoundEvents.namespace(false)))) {
            return Identifier.fromNamespaceAndPath(namespace, nativePath(path));
        }
        return null;
    }

    private static String nativePath(String path) {
        return path.startsWith(UPSTREAM_EVENT_PREFIX)
                ? NATIVE_EVENT_PREFIX + path.substring(UPSTREAM_EVENT_PREFIX.length())
                : path;
    }

    private void indexSoundEvents() {
        for (String namespace : List.of(STEREO, MONO, SoundEvents.namespace(true), SoundEvents.namespace(false))) {
            var file = Identifier.fromNamespaceAndPath(namespace, "sounds.json");
            current.config(file).forEachOrdered(layer -> {
                var registrations = layer.object(json -> SOUNDS_JSON.fromJson(json, REGISTRATIONS));
                if (registrations != null) {
                    int priority = packPriority(layer);
                    registrations.forEach((name, registration) -> indexEvent(namespace, name, registration, priority));
                }
            });
        }
    }

    private void indexEvent(String namespace, String name, SoundEventRegistration registration, int priority) {
        Identifier event = Identifier.tryBuild(namespace, name);
        if (event == null || registration == null) {
            return;
        }
        if (registration.isReplace()) {
            eventPriorities.remove(event);
        }
        for (Sound sample : registration.getSounds()) {
            if (sample.getType() == Sound.Type.FILE
                    ? current.resources().getResource(sample.getPath()).isPresent()
                    : SoundEvents.isPlayable(sample.getLocation(), sounds)) {
                eventPriorities.put(event, priority);
                return;
            }
        }
    }
}
