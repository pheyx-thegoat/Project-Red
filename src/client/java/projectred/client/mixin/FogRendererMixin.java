package projectred.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import projectred.client.CoreFieldClient;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void projectred$fieldFog(
		Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darkenWorldAmount, ClientLevel level,
		CallbackInfoReturnable<FogData> cir
	) {
		float hazard = CoreFieldClient.hazard(deltaTracker.getGameTimeDeltaPartialTick(false));
		if (hazard <= 0.0F) return;

		FogData fog = cir.getReturnValue();
		float end = Mth.lerp(hazard, renderDistanceInChunks * 16.0F, 8.0F);
		fog.environmentalEnd = Math.min(fog.environmentalEnd, end);
		fog.environmentalStart = Math.min(fog.environmentalStart, end * 0.4F * (1.0F - hazard));
		fog.skyEnd = Math.min(fog.skyEnd, end);
		fog.cloudEnd = Math.min(fog.cloudEnd, end);

		float tint = Math.min(1.0F, hazard * 1.2F);
		fog.color.set(
			Mth.lerp(tint, fog.color.x, 0.42F),
			Mth.lerp(tint, fog.color.y, 0.02F),
			Mth.lerp(tint, fog.color.z, 0.03F),
			fog.color.w
		);
	}
}
