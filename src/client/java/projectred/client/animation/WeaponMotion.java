package projectred.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import projectred.network.WeaponAction;

enum WeaponMotion {
	CHARGE(
		AnimationDefinition.Builder.withLength(0.3F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.05F, 10, 0, -5), smooth(0.15F, -4, 0, 2), smooth(0.3F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), snap(0.05F, 0, -0.5F, 1.2F), smooth(0.3F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(0.3F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.05F, 12, 0, 0), smooth(0.15F, -5, 0, 0), smooth(0.3F, 0, 0, 0)))
			.addAnimation("left_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.05F, 12, 0, 0), smooth(0.15F, -5, 0, 0), smooth(0.3F, 0, 0, 0)))
			.build()
	),
	LUNGE(
		AnimationDefinition.Builder.withLength(0.55F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.06F, -35, 0, 0), smooth(0.3F, -30, 0, 3), smooth(0.55F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), snap(0.06F, 0, 1.5F, -5), smooth(0.3F, 0, 1, -4), smooth(0.55F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(0.55F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.06F, -12, 0, 0), smooth(0.3F, -10, 0, 0), smooth(0.55F, 0, 0, 0)))
			.addAnimation("left_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.06F, -12, 0, 0), smooth(0.3F, -10, 0, 0), smooth(0.55F, 0, 0, 0)))
			.addAnimation("body", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.06F, 6, 0, 0), smooth(0.3F, 5, 0, 0), smooth(0.55F, 0, 0, 0)))
			.build()
	),
	PLUNGE(
		AnimationDefinition.Builder.withLength(1.2F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.08F, -70, 0, 0), smooth(0.18F, -38, 0, 7), smooth(0.28F, -50, 0, -5),
				smooth(0.38F, -44, 0, 4), smooth(0.5F, -47, 0, -2), smooth(0.65F, -45, 0, 0), smooth(1.2F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), snap(0.08F, 0, -3, -4), smooth(0.18F, 0, -1, -2), smooth(0.65F, 0, -2, -3),
				smooth(1.2F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(1.2F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.08F, 55, 0, 0), smooth(0.18F, 30, 0, 0), smooth(0.28F, 42, 0, 0),
				smooth(0.38F, 36, 0, 0), smooth(0.65F, 40, 0, 0), smooth(1.2F, 0, 0, 0)))
			.addAnimation("left_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.08F, 55, 0, 0), smooth(0.18F, 30, 0, 0), smooth(0.28F, 42, 0, 0),
				smooth(0.38F, 36, 0, 0), smooth(0.65F, 40, 0, 0), smooth(1.2F, 0, 0, 0)))
			.addAnimation("body", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.08F, 12, 0, 0), smooth(0.65F, 8, 0, 0), smooth(1.2F, 0, 0, 0)))
			.build()
	),
	SLAM(
		AnimationDefinition.Builder.withLength(0.9F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.05F, 50, 0, -10), snap(0.15F, -75, 0, 8), smooth(0.25F, -55, 0, 4),
				smooth(0.35F, -62, 0, 0), smooth(0.9F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), smooth(0.05F, 0, 5, 3), snap(0.15F, 0, -6, -4), smooth(0.25F, 0, -4, -3),
				smooth(0.35F, 0, -5, -3), smooth(0.9F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(0.9F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.05F, -150, 0, 10), snap(0.15F, -45, 0, 0), smooth(0.25F, -62, 0, 0),
				smooth(0.35F, -50, 0, 0), smooth(0.9F, 0, 0, 0)))
			.addAnimation("left_arm", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.05F, -140, 0, -10), snap(0.15F, -40, 0, 0), smooth(0.25F, -55, 0, 0),
				smooth(0.35F, -45, 0, 0), smooth(0.9F, 0, 0, 0)))
			.addAnimation("body", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.05F, -8, 0, 0), snap(0.15F, 16, 0, 0), smooth(0.35F, 8, 0, 0),
				smooth(0.9F, 0, 0, 0)))
			.build()
	),
	REAP(
		AnimationDefinition.Builder.withLength(0.6F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.05F, -25, -20, 15), smooth(0.22F, 18, 28, -10), smooth(0.6F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), snap(0.05F, -2, 1, -5), smooth(0.22F, 2, -1, 3), smooth(0.6F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(0.6F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.05F, -50, -30, 0), smooth(0.22F, 15, 25, 0), smooth(0.6F, 0, 0, 0)))
			.addAnimation("body", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.05F, 0, -14, 0), smooth(0.22F, 0, 16, 0), smooth(0.6F, 0, 0, 0)))
			.build()
	),
	CALL(
		AnimationDefinition.Builder.withLength(1.4F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.2F, 20, 0, -25), smooth(0.45F, 18, 0, -22), smooth(0.6F, 21, 0, -26),
				smooth(0.75F, 19, 0, -23), smooth(0.9F, 20, 0, -25), smooth(1.4F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), smooth(0.2F, -2, 6, -1), smooth(0.9F, -2, 6, -1), smooth(1.4F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(1.4F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.2F, -155, 0, 10), smooth(0.45F, -150, 0, 9), smooth(0.6F, -157, 0, 11),
				smooth(0.9F, -153, 0, 10), smooth(1.4F, 0, 0, 0)))
			.build()
	),
	CHIP(
		AnimationDefinition.Builder.withLength(0.45F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.08F, 18, 0, -6), snap(0.14F, -22, 0, 4), smooth(0.2F, -16, 0, 3),
				smooth(0.45F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), smooth(0.08F, 0, 0.8F, 1.5F), snap(0.14F, 0, -0.6F, -2.5F), smooth(0.2F, 0, -0.3F, -1.8F),
				smooth(0.45F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(0.45F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.08F, -10, 0, 0), snap(0.14F, -38, -8, 0), smooth(0.2F, -32, -6, 0),
				smooth(0.45F, 0, 0, 0)))
			.addAnimation("left_arm", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.14F, -20, 10, 0), smooth(0.45F, 0, 0, 0)))
			.build()
	),
	PULSE(
		AnimationDefinition.Builder.withLength(1.0F)
			.addAnimation("item", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.06F, 25, 0, -8), snap(0.12F, -15, 0, 6), smooth(0.25F, 22, 0, -6),
				smooth(0.4F, 18, 0, -5), smooth(0.5F, 21, 0, -7), smooth(0.6F, 19, 0, -5), smooth(1.0F, 0, 0, 0)))
			.addAnimation("item", position(
				smooth(0.0F, 0, 0, 0), smooth(0.06F, -1.5F, 4, -2), snap(0.12F, -1.5F, 3, 1.5F), smooth(0.25F, -1.5F, 4, -1.5F),
				smooth(0.65F, -1.5F, 4, -1.5F), smooth(1.0F, 0, 0, 0)))
			.build(),
		AnimationDefinition.Builder.withLength(1.0F)
			.addAnimation("right_arm", rotation(
				smooth(0.0F, 0, 0, 0), smooth(0.06F, -95, -10, 0), snap(0.12F, -80, -10, 0), smooth(0.25F, -92, -10, 0),
				smooth(0.65F, -90, -10, 0), smooth(1.0F, 0, 0, 0)))
			.addAnimation("body", rotation(
				smooth(0.0F, 0, 0, 0), snap(0.12F, -4, 0, 0), smooth(0.4F, 0, 0, 0)))
			.build()
	);

	final AnimationDefinition firstPerson;
	final AnimationDefinition thirdPerson;

	WeaponMotion(AnimationDefinition firstPerson, AnimationDefinition thirdPerson) {
		this.firstPerson = firstPerson;
		this.thirdPerson = thirdPerson;
	}

	static @Nullable WeaponMotion of(WeaponAction action) {
		return switch (action) {
			case CHARGE -> CHARGE;
			case DASH -> LUNGE;
			case DETONATE -> PLUNGE;
			case SMASH -> SLAM;
			case REAP -> REAP;
			case PREY -> CALL;
			case CHIP -> CHIP;
			case PULSE -> PULSE;
			case WHIPLASH -> null;
		};
	}

	int lengthInTicks() {
		return (int)Math.ceil(thirdPerson.lengthInSeconds() * 20.0F);
	}

	private static AnimationChannel rotation(Keyframe... keyframes) {
		Keyframe[] radians = new Keyframe[keyframes.length];
		for (int i = 0; i < keyframes.length; i++) {
			Keyframe frame = keyframes[i];
			Vector3f angles = KeyframeAnimations.degreeVec(frame.postTarget().x(), frame.postTarget().y(), frame.postTarget().z());
			radians[i] = new Keyframe(frame.timestamp(), angles, frame.interpolation());
		}
		return new AnimationChannel(AnimationChannel.Targets.ROTATION, radians);
	}

	private static AnimationChannel position(Keyframe... keyframes) {
		return new AnimationChannel(AnimationChannel.Targets.POSITION, keyframes);
	}

	private static Keyframe smooth(float time, float x, float y, float z) {
		return new Keyframe(time, new Vector3f(x, y, z), AnimationChannel.Interpolations.CATMULLROM);
	}

	private static Keyframe snap(float time, float x, float y, float z) {
		return new Keyframe(time, new Vector3f(x, y, z), AnimationChannel.Interpolations.LINEAR);
	}
}
