package projectred.client.mixin;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import projectred.client.animation.WeaponAnimations;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
	@Unique
	private WeaponAnimations.Baked projectred$weaponAnimations;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void projectred$animateWeapon(AvatarRenderState state, CallbackInfo ci) {
		WeaponAnimations.Pose pose = state.getData(WeaponAnimations.POSE);
		if (pose == null) return;

		PlayerModel model = (PlayerModel)(Object)this;
		if (projectred$weaponAnimations == null) {
			projectred$weaponAnimations = WeaponAnimations.bakeThirdPerson(model.root());
		}

		WeaponAnimations.animateThirdPerson(model, projectred$weaponAnimations, pose, state.mainArm);
	}
}
