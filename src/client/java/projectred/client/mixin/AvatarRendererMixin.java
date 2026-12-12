package projectred.client.mixin;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import projectred.client.animation.WeaponAnimations;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL")
	)
	private void projectred$extractWeaponPose(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		WeaponAnimations.Pose pose = avatar instanceof Player player ? WeaponAnimations.sample(player, partialTicks) : null;
		state.setData(WeaponAnimations.POSE, pose);

		if (pose != null && pose.chop() > 0.0F) {
			state.attackTime = 0.0F;
		}
	}
}
