package io.github.amiralimollaei.mods.thesoundofwalking.mixins.compat;

import java.util.Set;
import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.amiralimollaei.mods.thesoundofwalking.TheSoundOfWalking;
import io.github.amiralimollaei.mods.thesoundofwalking.sound.StepSoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, priority = 1100)
abstract class MCreateEntity {
    @Unique
    private boolean createCollisionLookup;

    @Dynamic("Create adds this helper to Entity")
    @WrapOperation(
            method = "create$forCollision",
            remap = false,
            require = 0,
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Set;forEach(Ljava/util/function/Consumer;)V"
            )
    )
    private void theSoundOfWalking$scopeCreateCollisionLookup(Set<?> contraptions, Consumer<?> action, Operation<Void> original) {
        boolean previous = createCollisionLookup;
        createCollisionLookup = true;
        try {
            original.call(contraptions, action);
        } finally {
            createCollisionLookup = previous;
        }
    }

    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void theSoundOfWalking$recoverCreateStep(BlockPos pos, BlockState state, CallbackInfo info) {
        if (!createCollisionLookup || !(this instanceof StepSoundSource source)) {
            return;
        }
        Entity entity = (Entity)(Object)this;
        var engine = TheSoundOfWalking.getInstance().getEngine();
        if (!entity.level().isClientSide() || !engine.isStepTarget(entity) || !source.theSoundOfWalking$isStepBlocked()) {
            return;
        }
        var generator = source.theSoundOfWalking$getStepGenerator(engine).orElse(null);
        if (generator != null && generator.recoverStep(state)) {
            info.cancel();
        }
    }
}
