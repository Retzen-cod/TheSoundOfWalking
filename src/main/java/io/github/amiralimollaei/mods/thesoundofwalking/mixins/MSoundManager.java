package io.github.amiralimollaei.mods.thesoundofwalking.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.amiralimollaei.mods.thesoundofwalking.sound.pack.LegacySoundPack;
import io.github.amiralimollaei.mods.thesoundofwalking.sound.pack.PackSoundEvent;
import net.minecraft.client.resources.sounds.SoundEventRegistration;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(SoundManager.class)
abstract class MSoundManager {
    @WrapOperation(
            method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/client/sounds/SoundManager$Preparations;",
            at = @At(
                    value = "INVOKE",
                    //~ if 1.21.1 Identifier -> ResourceLocation
                    target = "Lnet/minecraft/client/sounds/SoundManager$Preparations;handleRegistration(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/sounds/SoundEventRegistration;)V"
            ),
            require = 1
    )
    private void theSoundOfWalking$register(@Coerce Object preparations, Identifier id, SoundEventRegistration registration,
            Operation<Void> register, @Local Resource resource) {
        register.call(preparations, id, registration);
        if (LegacySoundPack.isSoundNamespace(id.getNamespace())
                && ((PackSoundEvent.Lookup) preparations).theSoundOfWalking$getEvent(id) instanceof PackSoundEvent event) {
            event.recordSource(resource.sourcePackId(), registration);
        }
    }
}
