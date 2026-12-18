package dev.crisp.mixin;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.impl.EventMotion;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public class MixinClientPlayerEntity {
    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void onPreMove(CallbackInfo ci) {
        ClientPlayerEntity player = (ClientPlayerEntity)(Object)this;
        EventMotion event = new EventMotion(
            player.getX(), player.getY(), player.getZ(),
            player.getYaw(), player.getPitch(),
            player.isOnGround(), true);
        FourCrispClient.getInstance().getEventBus().post(event);
        if (!event.isCancelled()) {
            player.setYaw(event.getYaw());
            player.setPitch(event.getPitch());
        }
    }
}
