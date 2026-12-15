package io.github.amiralimollaei.mods.thesoundofwalking.sound.pack;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundEventRegistration;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.client.sounds.Weighted;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

public final class PackSoundEvent extends WeighedSoundEvents {
    public interface Lookup {
        WeighedSoundEvents theSoundOfWalking$getEvent(Identifier id);
    }

    private record Reference(String pack, Identifier target, @Nullable Reference previous) {}

    private final @Nullable Component fallback;
    private boolean addedFile;
    private @Nullable String filePack;
    private @Nullable Reference references;

    //? if >=26.4 {
    /*public PackSoundEvent(Identifier id, @Nullable Component subtitle) {
        super(subtitle);
        String key = subtitle != null && subtitle.getContents() instanceof TranslatableContents text ? text.getKey() : null;
    *///?} else {
    public PackSoundEvent(Identifier id, @Nullable String key) {
        super(id, key);
    //?}
        String fallbackKey = LegacySoundPack.subtitleFallbackKey(id, key);
        fallback = fallbackKey == null ? null : Component.translatable(fallbackKey);
    }

    @Override
    public void addSound(Weighted<Sound> sample) {
        super.addSound(sample);
        addedFile |= sample instanceof Sound;
    }

    public void recordSource(String pack, SoundEventRegistration registration) {
        if (addedFile) {
            addedFile = false;
            filePack = pack;
            references = null;
            return;
        }
        for (Sound sample : registration.getSounds()) {
            if (sample.getType() == Sound.Type.SOUND_EVENT) {
                references = new Reference(pack, sample.getLocation(), references);
            }
        }
    }

    @Nullable
    String sourcePack(SoundManager sounds) {
        for (var ref = references; ref != null; ref = ref.previous()) {
            if (SoundPack.SoundEvents.isPlayable(ref.target(), sounds)) {
                return ref.pack();
            }
        }
        return filePack;
    }

    @Override
    public @Nullable Component getSubtitle() {
        var subtitle = super.getSubtitle();
        if (fallback != null && subtitle != null && subtitle.getContents() instanceof TranslatableContents original) {
            Language language = Language.getInstance();
            if (!language.has(original.getKey()) && language.has(((TranslatableContents) fallback.getContents()).getKey())) {
                return fallback;
            }
        }
        return subtitle;
    }
}
