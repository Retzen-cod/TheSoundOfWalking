package io.github.amiralimollaei.mods.thesoundofwalking.mixins;

import java.util.Map;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >=26.4 {
/*import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.chat.Component;
*///?}
import io.github.amiralimollaei.mods.thesoundofwalking.sound.pack.LegacySoundPack;
import io.github.amiralimollaei.mods.thesoundofwalking.sound.pack.PackSoundEvent;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.sounds.SoundManager$Preparations")
abstract class MSoundPreparations implements PackSoundEvent.Lookup {
    @Shadow @Final private Map<Identifier, WeighedSoundEvents> registry;

    @Override
    public WeighedSoundEvents theSoundOfWalking$getEvent(Identifier id) {
        return registry.get(id);
    }

    @WrapOperation(
            method = "handleRegistration",
            at = @At(
                    value = "INVOKE",
                    //~ if 1.21.1 Identifier -> ResourceLocation
                    target = "Lnet/minecraft/client/sounds/SoundManager;validateSoundResource(Lnet/minecraft/client/resources/sounds/Sound;Lnet/minecraft/resources/Identifier;Lnet/minecraft/server/packs/resources/ResourceProvider;)Z"
            ),
            require = 1
    )
    private boolean theSoundOfWalking$validateSample(Sound sound, Identifier eventLocation, ResourceProvider resourceProvider, Operation<Boolean> validate) {
        if (LegacySoundPack.isLegacyNamespace(eventLocation.getNamespace()) && resourceProvider.getResource(sound.getPath()).isEmpty()) {
            return false;
        }
        return validate.call(sound, eventLocation, resourceProvider);
    }

    @WrapOperation(
            method = "handleRegistration",
            at = @At(value = "NEW", target = "net/minecraft/client/sounds/WeighedSoundEvents"),
            require = 1
    )
    //? if >=26.4 {
    /*private WeighedSoundEvents theSoundOfWalking$createEvent(Component subtitle, Operation<WeighedSoundEvents> create,
            @Local(argsOnly = true) Identifier event) {
        return LegacySoundPack.isSoundNamespace(event.getNamespace())
                ? new PackSoundEvent(event, subtitle) : create.call(subtitle);
    *///?} else {
    private WeighedSoundEvents theSoundOfWalking$createEvent(Identifier event, String subtitle, Operation<WeighedSoundEvents> create) {
        return LegacySoundPack.isSoundNamespace(event.getNamespace())
                ? new PackSoundEvent(event, subtitle) : create.call(event, subtitle);
    //?}
    }
}
