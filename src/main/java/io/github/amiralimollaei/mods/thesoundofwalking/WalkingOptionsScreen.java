package io.github.amiralimollaei.mods.thesoundofwalking;

import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.google.gson.internal.Streams;
import com.google.gson.stream.JsonWriter;
import dev.isxander.yacl3.api.*;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;

import io.github.amiralimollaei.mods.thesoundofwalking.config.DebugHudVisibility;
import io.github.amiralimollaei.mods.thesoundofwalking.config.EntitySelector;
import io.github.amiralimollaei.mods.thesoundofwalking.sound.generator.Locomotion;
import io.github.amiralimollaei.mods.thesoundofwalking.util.BlockReport;
import io.github.amiralimollaei.mods.thesoundofwalking.util.Hud;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class WalkingOptionsScreen {
    public static final Component TITLE = Component.translatable("menu.the_sound_of_walking.title");

    public Screen build(Screen parentScreen) {
        WalkingConfig config = TheSoundOfWalking.getInstance().getConfig();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("%s (%s)", TITLE, TheSoundOfWalking.getInstance().getOptionsKeyBinding().getTranslatedKeyMessage()))
                .category(ConfigCategory.createBuilder()
                        .name(TITLE)
                        .tooltip(Component.literal("Main options."))
                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("General"))
                                .description(OptionDescription.of(Component.literal("General mod settings.")))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.translatable("key.the_sound_of_walking.toggle"))
                                        .description(OptionDescription.of(Component.translatable("menu.the_sound_of_walking.disable_mod")))
                                        .binding(false, config::getDisabled, config::setDisabled)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .formatValue(state ->
                                                        Component.translatable(
                                                                "key.the_sound_of_walking.toggle." + (state ? "disabled": "enabled")
                                                        ).withStyle(state ? ChatFormatting.RED : ChatFormatting.GREEN))
                                                .coloured(false))
                                        .build())
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.multiplayer"))
                                        .binding(true, config::getEnabledMP, config::setMultiplayer)
                                        .controller(TickBoxControllerBuilder::create)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .formatValue(state -> Component.translatable("menu.the_sound_of_walking.multiplayer." + state))
                                                .coloured(true))
                                        .build())
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("menu.the_sound_of_walking.group.volume"))
                                .description(OptionDescription.of(Component.literal("Volume settings for footstep sounds.")))
                                .option(createVolumeOption("volume", 0.7F, 0F, config::getGlobalVolume, config::setGlobalVolume))
                                .option(createVolumeOption("volume.player", 1F, 0F, config::getClientPlayerVolume, config::setClientPlayerVolume))
                                .option(createVolumeOption("volume.other_players", 1F, 0F, config::getOtherPlayerVolume, config::setOtherPlayerVolume))
                                .option(createVolumeOption("volume.hostile_entities", 1F, 0F, config::getHostileEntitiesVolume, config::setHostileEntitiesVolume))
                                .option(createVolumeOption("volume.passive_entities", 1F, 0F, config::getPassiveEntitiesVolume, config::setPassiveEntitiesVolume))
                                .option(createVolumeOption("volume.wet", 0.5F, 0F, config::getWetSoundsVolume, config::setWetSoundsVolume))
                                .option(createVolumeOption("volume.foliage", 1F, 0F, config::getFoliageSoundsVolume, config::setFoliageSoundsVolume))
                                .option(createVolumeOption("volume.running", 0F, -1F, config::getRunningVolumeIncrease, config::setRunningVolumeIncrease))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("menu.the_sound_of_walking.group.footsteps"))
                                .description(OptionDescription.of(Component.literal("Volume settings for footstep sounds.")))
                                .option(Option.<Locomotion>createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.stance"))
                                        .description(v -> OptionDescription.of(v.getOptionTooltip()))
                                        .binding(new Binding<>() {
                                            @Override
                                            public void setValue(Locomotion value) {
                                                config.setLocomotion(value);
                                            }

                                            @Override
                                            public Locomotion getValue() {
                                                return config.getLocomotion();
                                            }

                                            @Override
                                            public Locomotion defaultValue() {
                                                return Locomotion.NONE;
                                            }
                                        })
                                        .controller(opt -> EnumControllerBuilder.create(opt)
                                                .enumClass(Locomotion.class)
                                                .formatValue(Locomotion::getOptionName)
                                        )
                                        .build())
                                .option(Option.<EntitySelector>createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.global"))
                                        .binding(new Binding<>() {
                                            @Override
                                            public void setValue(EntitySelector value) {
                                                config.setEntitySelector(value);
                                            }

                                            @Override
                                            public EntitySelector getValue() {
                                                return config.getEntitySelector();
                                            }

                                            @Override
                                            public EntitySelector defaultValue() {
                                                return EntitySelector.ALL;
                                            }
                                        })
                                        .controller(opt -> EnumControllerBuilder.create(opt).
                                                enumClass(EntitySelector.class)
                                                .formatValue(EntitySelector::getOptionName)
                                        )
                                        .build())
                                .option(createOnOffOption("footwear", true, config::getEnabledFootwear, config::setFootwear))
                                .option(createOnOffOption("exclusive_mode", false, config::isExclusiveMode, config::setExclusive))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("menu.the_sound_of_walking.group.debugging"))
                                .option(Option.<DebugHudVisibility>createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.debug_hud"))
                                        .binding(Hud.DEFAULT_DEBUG_HUD_VISIBILITY, Hud::debugHudVisibility, Hud::setDebugHudVisibility)
                                        .controller(opt -> EnumControllerBuilder.create(opt)
                                                .enumClass(DebugHudVisibility.class)
                                                .formatValue(DebugHudVisibility::label))
                                        .build())
                                .option(ButtonOption.createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.report.concise"))
                                        .description(OptionDescription.of(Component.translatable("menu.the_sound_of_walking.report.concise.tooltip")))
                                        .available(Minecraft.getInstance().level != null)
                                        .action((screen, opt) -> {
                                            opt.setAvailable(false);
                                            BlockReport.execute(TheSoundOfWalking.getInstance().getEngine().getIsolator(), "report_concise", false)
                                                    .thenRun(() -> opt.setAvailable(true));
                                        })
                                        .build())
                                .option(ButtonOption.createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.report.full"))
                                        .description(OptionDescription.of(Component.translatable("menu.the_sound_of_walking.report.full.tooltip")))
                                        .available(Minecraft.getInstance().level != null)
                                        .action((screen, opt) -> {
                                            opt.setAvailable(false);
                                            BlockReport.execute(TheSoundOfWalking.getInstance().getEngine().getIsolator(), "report_full", false)
                                                    .thenRun(() -> opt.setAvailable(true));
                                        })
                                        .build())
                                .option(ButtonOption.createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.report.missing_sounds"))
                                        .description(OptionDescription.of(Component.translatable("menu.the_sound_of_walking.report.missing_sounds.tooltip")))
                                        .available(Minecraft.getInstance().level != null)
                                        .action((screen, opt) -> {
                                            var report = TheSoundOfWalking.getInstance().getEngine().missingSoundReport();
                                            opt.setAvailable(false);
                                            BlockReport.execute(loc -> {
                                                try (var writer = new JsonWriter(Files.newBufferedWriter(loc))) {
                                                    writer.setIndent("    ");
                                                    Streams.write(report, writer);
                                                }
                                            }, "report_missing_sounds", ".json").thenRun(() -> opt.setAvailable(true));
                                        })
                                        .build())
                                .option(ButtonOption.createBuilder()
                                        .name(Component.translatable("menu.the_sound_of_walking.report.acoustics"))
                                        .description(OptionDescription.of(Component.translatable("menu.the_sound_of_walking.report.acoustics.tooltip")))
                                        .action((screen, opt) -> {
                                            opt.setAvailable(false);
                                            var resources = Minecraft.getInstance().getResourceManager();
                                            BlockReport.execute(loc -> AcousticExport.write(resources, loc), "acoustics", "")
                                                    .thenRun(() -> opt.setAvailable(true));
                                        })
                                        .build())
                                .build())
                        .build())
                .save(() -> TheSoundOfWalking.getInstance().saveAndReloadConfig())
                .build()
                .generateScreen(parentScreen);
    }

    private Option<Float> createVolumeOption(String key, float def, float min, Supplier<Float> getter, Consumer<Float> setter) {
        return Option.<Float>createBuilder()
                .name(Component.translatable("menu.the_sound_of_walking." + key))
                .description(OptionDescription.of(Component.translatable("menu.the_sound_of_walking." + key + ".tooltip")))
                .binding(def, getter, setter)
                .controller(opt -> FloatSliderControllerBuilder.create(opt)
                        .range(min, 1F)
                        .step(0.05F)
                        .formatValue(value -> Component.literal(Integer.toString(Math.round(value * 100F)))))
                .build();
    }

    public Option<Boolean> createOnOffOption(String key, Boolean def, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return Option.<Boolean>createBuilder()
                .name(Component.translatable("menu.the_sound_of_walking." + key))
                .binding(def, getter, setter)
                .controller(opt -> BooleanControllerBuilder.create(opt)
                        .onOffFormatter()
                        .coloured(true))
                .build();
    }
}