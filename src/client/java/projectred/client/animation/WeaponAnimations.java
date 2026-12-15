package projectred.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Ease;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import projectred.item.CarmineLongswordItem;
import projectred.network.WeaponAction;

public class WeaponAnimations {
	public static final RenderStateDataKey<Pose> POSE = RenderStateDataKey.create(() -> "project-red:weapon_pose");

	private static final Map<Integer, Playback> PLAYING = new HashMap<>();

	private static final ModelPart FIRST_PERSON_ROOT = new ModelPart(
		List.of(), Map.of("item", new ModelPart(List.of(), Map.of()))
	);
	private static final ModelPart FIRST_PERSON_ITEM = FIRST_PERSON_ROOT.getChild("item");
	private static final Baked FIRST_PERSON = bake(FIRST_PERSON_ROOT, true);

	public static void play(Entity entity, WeaponAction action, InteractionHand hand) {
		if (!(entity instanceof LivingEntity living)) return;

		WeaponMotion motion = WeaponMotion.of(action);
		if (motion == null) return;

		Item item = living.getItemInHand(hand).getItem();
		PLAYING.put(entity.getId(), new Playback(motion, hand, item, entity.tickCount));
	}

	public static void tick(ClientLevel level) {
		PLAYING.entrySet().removeIf(entry ->
			!(level.getEntity(entry.getKey()) instanceof LivingEntity entity) || !entry.getValue().isActive(entity)
		);
	}

	public static void clear() {
		PLAYING.clear();
	}

	public static boolean holdsTwoHanded(LivingEntity entity) {
		return entity.getMainHandItem().getItem() instanceof CarmineLongswordItem && entity.getOffhandItem().isEmpty();
	}

	public static @Nullable Pose sample(Player player, float partialTick) {
		boolean longsword = player.getMainHandItem().getItem() instanceof CarmineLongswordItem;
		boolean twoHanded = holdsTwoHanded(player);
		float chop = longsword ? player.getAttackAnim(partialTick) : 0.0F;

		Playback playback = PLAYING.get(player.getId());
		if (playback != null && playback.isActive(player)) {
			return new Pose(playback.motion, armFor(player, playback.hand), playback.millis(player, partialTick), twoHanded, chop);
		}
		return longsword ? new Pose(null, player.getMainArm(), 0.0F, twoHanded, chop) : null;
	}

	public static void animateThirdPerson(HumanoidModel<?> model, Baked baked, Pose pose, HumanoidArm mainArm) {
		if (pose.twoHanded()) {
			holdTwoHanded(model, mainArm, pose.chop());
		} else {
			model.getArm(mainArm).xRot += chopAngle(pose.chop());
		}

		if (pose.motion() != null) {
			baked.get(pose.motion(), pose.arm()).apply((long)pose.millis(), 1.0F);
		}
	}

	private static void holdTwoHanded(HumanoidModel<?> model, HumanoidArm mainArm, float chop) {
		float lift = chopAngle(chop) + model.body.xRot;
		float side = mainArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		ModelPart main = model.getArm(mainArm);
		ModelPart off = model.getArm(mainArm.getOpposite());
		main.xRot = -0.85F + lift;
		main.yRot = -0.42F * side;
		main.zRot = 0.0F;
		off.xRot = -0.95F + lift;
		off.yRot = 0.62F * side;
		off.zRot = 0.0F;
	}

	private static float chopAngle(float progress) {
		if (progress <= 0.0F) return 0.0F;
		if (progress < 0.3F) return -1.4F * Mth.sin(progress / 0.3F * Mth.HALF_PI);
		if (progress < 0.55F) return Mth.lerp((progress - 0.3F) / 0.25F, -1.4F, 0.5F);
		return Mth.lerp(Ease.inOutSine((progress - 0.55F) / 0.45F), 0.5F, 0.0F);
	}

	public static void animateFirstPerson(Player player, InteractionHand hand, PoseStack poseStack, float partialTick) {
		HumanoidArm arm = armFor(player, hand);
		Playback playback = PLAYING.get(player.getId());
		if (playback != null && playback.hand == hand && playback.isActive(player)) {
			apply(FIRST_PERSON.get(playback.motion, arm), playback.millis(player, partialTick), poseStack);
		}
	}

	public static Baked bakeThirdPerson(ModelPart root) {
		return bake(root, false);
	}

	private static void apply(KeyframeAnimation animation, float millis, PoseStack poseStack) {
		FIRST_PERSON_ITEM.resetPose();
		animation.apply((long)millis, 1.0F);
		FIRST_PERSON_ITEM.translateAndRotate(poseStack);
	}

	private static HumanoidArm armFor(Player player, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
	}

	private static Baked bake(ModelPart root, boolean firstPerson) {
		Map<WeaponMotion, KeyframeAnimation> right = new EnumMap<>(WeaponMotion.class);
		Map<WeaponMotion, KeyframeAnimation> left = new EnumMap<>(WeaponMotion.class);
		for (WeaponMotion motion : WeaponMotion.values()) {
			AnimationDefinition definition = firstPerson ? motion.firstPerson : motion.thirdPerson;
			right.put(motion, definition.bake(root));
			left.put(motion, mirrored(definition).bake(root));
		}
		return new Baked(right, left);
	}

	private static AnimationDefinition mirrored(AnimationDefinition definition) {
		Map<String, List<AnimationChannel>> bones = new HashMap<>();
		definition.boneAnimations().forEach((bone, channels) -> {
			String mirroredBone = switch (bone) {
				case "right_arm" -> "left_arm";
				case "left_arm" -> "right_arm";
				default -> bone;
			};
			bones.put(mirroredBone, channels.stream().map(WeaponAnimations::mirrored).toList());
		});
		return new AnimationDefinition(definition.lengthInSeconds(), definition.looping(), bones);
	}

	private static AnimationChannel mirrored(AnimationChannel channel) {
		boolean rotation = channel.target() == AnimationChannel.Targets.ROTATION;
		Keyframe[] keyframes = Arrays.stream(channel.keyframes())
			.map(frame -> new Keyframe(
				frame.timestamp(), mirrored(frame.preTarget(), rotation), mirrored(frame.postTarget(), rotation), frame.interpolation()
			))
			.toArray(Keyframe[]::new);
		return new AnimationChannel(channel.target(), keyframes);
	}

	private static Vector3f mirrored(Vector3fc vector, boolean rotation) {
		return rotation ? new Vector3f(vector.x(), -vector.y(), -vector.z()) : new Vector3f(-vector.x(), vector.y(), vector.z());
	}

	public record Pose(@Nullable WeaponMotion motion, HumanoidArm arm, float millis, boolean twoHanded, float chop) {
	}

	public record Baked(Map<WeaponMotion, KeyframeAnimation> right, Map<WeaponMotion, KeyframeAnimation> left) {
		KeyframeAnimation get(WeaponMotion motion, HumanoidArm arm) {
			return (arm == HumanoidArm.RIGHT ? right : left).get(motion);
		}
	}

	private record Playback(WeaponMotion motion, InteractionHand hand, Item item, int startTick) {
		boolean isActive(LivingEntity entity) {
			int elapsed = entity.tickCount - startTick;
			return entity.isAlive()
				&& elapsed >= 0
				&& elapsed <= motion.lengthInTicks()
				&& entity.getItemInHand(hand).is(item);
		}

		float millis(Entity entity, float partialTick) {
			return (entity.tickCount - startTick + partialTick) * 50.0F;
		}
	}
}
