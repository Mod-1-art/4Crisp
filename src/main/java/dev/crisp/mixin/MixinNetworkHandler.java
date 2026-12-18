package dev.crisp.mixin;

import dev.crisp.module.impl.explore.AutoSchematic;
import dev.crisp.client.FourCrispClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinNetworkHandler {
	@Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
	private void fourcrisp$handleSchematicCommand(String message, CallbackInfo callback) {
		if (AutoSchematic.handleChatCommand(message)) callback.cancel();
	}

	@Inject(method = "onPlayerPositionLook", at = @At("TAIL"))
	private void fourcrisp$handleTeleport(PlayerPositionLookS2CPacket packet, CallbackInfo callback) {
		FourCrispClient client = FourCrispClient.getInstance();
		if (client != null && client.getModuleManager() != null) {
			client.getModuleManager().disableCombatAndMovementOnFlag();
		}
		AutoSchematic.onServerTeleport();
	}
}
