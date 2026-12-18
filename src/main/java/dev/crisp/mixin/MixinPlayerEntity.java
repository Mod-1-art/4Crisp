package dev.crisp.mixin;

import dev.crisp.client.FourCrispClient;
import dev.crisp.module.impl.combat.Reach;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class MixinPlayerEntity {
    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void crisp$entityInteractionRange(CallbackInfoReturnable<Double> cir) {
        Reach reach = FourCrispClient.getInstance().getModuleManager().get(Reach.class);
        if (reach != null && reach.isEnabled()) cir.setReturnValue(reach.getReachValue());
    }

    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void crisp$blockInteractionRange(CallbackInfoReturnable<Double> cir) {
        Reach reach = FourCrispClient.getInstance().getModuleManager().get(Reach.class);
        if (reach != null && reach.isEnabled()) cir.setReturnValue(reach.getBlockReachValue());
    }
}
