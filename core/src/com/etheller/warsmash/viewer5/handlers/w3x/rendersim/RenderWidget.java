package com.etheller.warsmash.viewer5.handlers.w3x.rendersim;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.viewer5.GenericNode;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxNode;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.SecondaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.IndexedSequence;
import com.etheller.warsmash.viewer5.handlers.w3x.SequenceUtils;
import com.etheller.warsmash.viewer5.handlers.w3x.SplatModel.SplatMover;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.SimThreadGuard;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitAnimationListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;

public interface RenderWidget {
	MdxComplexInstance getInstance();

	CWidget getSimulationWidget();

	void updateAnimations(War3MapViewer war3MapViewer);

	boolean isIntersectedOnMeshAlways();

	float getSelectionScale();

	float getX();

	float getY();

	float getZ();

	void unassignSelectionCircle();

	void assignSelectionCircle(SplatMover t);

	void unassignSelectionPreviewHighlight();

	void assignSelectionPreviewHighlight(SplatMover t);

	SplatMover getSelectionCircle();

	boolean isSelectable(CSimulation simulation, int byPlayer);

	boolean isShowSelectionCircleAboveWater();

	public static final class UnitAnimationListenerImpl implements CUnitAnimationListener {
		private final MdxComplexInstance instance;
		protected final EnumSet<AnimationTokens.SecondaryTag> secondaryAnimationTags = EnumSet
				.noneOf(AnimationTokens.SecondaryTag.class);
		private final EnumSet<AnimationTokens.SecondaryTag> recycleSet = EnumSet
				.noneOf(AnimationTokens.SecondaryTag.class);
		private PrimaryTag currentAnimation;

		/** Whether the model is on a death, decay or dissipate animation, or still holds the last frame of one. */
		public boolean isDeathAnimation() {
			return (this.currentAnimation == PrimaryTag.DEATH) || (this.currentAnimation == PrimaryTag.DECAY)
					|| (this.currentAnimation == PrimaryTag.DISSIPATE);
		}
		private EnumSet<SecondaryTag> currentAnimationSecondaryTags = SequenceUtils.EMPTY;
		private float currentSpeedRatio = 1.0f;
		private float animationTimeScale = 1.0f;
		private boolean waitingAnimation;
		private boolean currentlyAllowingRarityVariations;
		private int currentSequenceIndex = -1;
		/** The duration asked for the current animation while the model was not built yet, 0 for none. */
		private float waitingDuration;
		/** The sequence name a script asked for while the model was not built yet, null for none. */
		private String waitingName;
		private final Queue<QueuedAnimation> animationQueue = new LinkedList<>();
		private int lastWalkFrame = -1;
		private float animationWalkSpeed;
		private float animationRunSpeed;
		/** Positive only when movement, rather than a script, selected the current walk. */
		private float walkMovementSpeed;
		private MdxNode turretBone;
		private LockTarget turretFacingLock;
		private MdxNode headBone;
		private LockTarget headFacingLock;
		// The bones are looked up when a lock first turns one: the lookup makes the instance's nodes, and most units on a
		// big map are never seen. Until then no bone is turned, so none has to be put back either.
		private boolean bonesToFind;
		private Runnable activityObserver;

		public UnitAnimationListenerImpl(final MdxComplexInstance instance, final float animationWalkSpeed,
				final float animationRunSpeed) {
			this.instance = instance;
			this.animationWalkSpeed = animationWalkSpeed;
			this.animationRunSpeed = animationRunSpeed;
			this.bonesToFind = this.instance.hasNodes();
			if (isWaiting()) {
				instance.modelLoadedObserver = this::modelLoaded;
			}
		}

		/**
		 * While the model's file is still being read, the instance has no sequences: what the game asks for is kept
		 * and played when the model is built.
		 */
		private boolean isWaiting() {
			return this.instance.isWaiting();
		}

		/** Script time scale belongs to the unit, and survives selection of a different sequence. */
		public void setAnimationTimeScale(final float timeScale) {
			if (!Float.isFinite(timeScale)) {
				return;
			}
			this.animationTimeScale = timeScale;
			applyAnimationSpeed();
			wake();
		}

		private void applyAnimationSpeed() {
			this.instance.setAnimationSpeed(this.currentSpeedRatio * this.animationTimeScale);
		}

		private void keepWhileWaiting(final PrimaryTag animationName, final EnumSet<SecondaryTag> secondaryAnimationTags,
				final int sequenceIndex, final float speedRatio, final float duration,
				final boolean allowRarityVariations) {
			this.currentAnimation = animationName;
			this.currentAnimationSecondaryTags = secondaryAnimationTags;
			this.currentSequenceIndex = sequenceIndex;
			this.currentSpeedRatio = speedRatio;
			this.waitingDuration = duration;
			this.waitingName = null;
			this.waitingAnimation = true;
			this.currentlyAllowingRarityVariations = allowRarityVariations;
		}

		void modelLoaded() {
			this.turretBone = null;
			this.headBone = null;
			this.bonesToFind = this.instance.hasNodes();
			final List<QueuedAnimation> queued = new ArrayList<>(this.animationQueue);
			final boolean requested = this.waitingAnimation;
			this.waitingAnimation = false;
			this.animationQueue.clear();
			final float duration = this.waitingDuration;
			this.waitingDuration = 0;
			final String name = this.waitingName;
			this.waitingName = null;
			if ((name != null) && playAnimationNamed(name, this.currentAnimation, this.currentAnimationSecondaryTags,
					this.currentlyAllowingRarityVariations)) {
				// played by its own name
			}
			else if (this.walkMovementSpeed > 0) {
				playWalkAnimation(true, this.walkMovementSpeed, this.currentlyAllowingRarityVariations);
			}
			else if (this.currentSequenceIndex != -1) {
				playAnimation(true, this.currentSequenceIndex, this.currentSpeedRatio,
						this.currentlyAllowingRarityVariations);
			}
			else if (requested) {
				if (duration > 0) {
					playAnimationWithDuration(true, this.currentAnimation, this.currentAnimationSecondaryTags, duration,
							this.currentlyAllowingRarityVariations);
				}
				else {
					playAnimation(true, this.currentAnimation, this.currentAnimationSecondaryTags,
							this.currentSpeedRatio, this.currentlyAllowingRarityVariations);
				}
			}
			this.animationQueue.addAll(queued);
		}

		@Override
		public void playWalkAnimation(final boolean force, final float currentMovementSpeed,
				final boolean allowRarityVariations) {
			EnumSet<SecondaryTag> secondaryWalkTags;
			float animationMoveSpeed;
			if (this.animationWalkSpeed < this.animationRunSpeed) {
				final float midpoint = (this.animationWalkSpeed + this.animationRunSpeed) / 2;
				if (currentMovementSpeed >= midpoint) {
					secondaryWalkTags = SequenceUtils.FAST;
					animationMoveSpeed = this.animationRunSpeed;
				}
				else {
					secondaryWalkTags = SequenceUtils.EMPTY;
					animationMoveSpeed = this.animationWalkSpeed;
				}
			}
			else {
				secondaryWalkTags = SequenceUtils.EMPTY;
				animationMoveSpeed = this.animationWalkSpeed;
			}
			animationMoveSpeed *= this.instance.localScale.x;
			final float speedRatio = animationMoveSpeed > 0 ? currentMovementSpeed / animationMoveSpeed : 1.0f;
			playAnimation(force, PrimaryTag.WALK, secondaryWalkTags,
					Float.isFinite(speedRatio) ? speedRatio : 1.0f, allowRarityVariations);
			this.walkMovementSpeed = (this.currentAnimation == PrimaryTag.WALK)
					&& Float.isFinite(currentMovementSpeed) && (currentMovementSpeed > 0)
					? currentMovementSpeed : 0;
		}

		/** The displacement actually shown, after interpolation and any network catch-up. */
		public void updateWalkAnimation(final float dx, final float dy, final boolean locomotionAllowed) {
			if (locomotionAllowed && (this.walkMovementSpeed > 0) && (this.currentAnimation == PrimaryTag.WALK)) {
				this.instance.setNextWalkAnimationTime((float) Math.hypot(dx, dy) / this.walkMovementSpeed);
			}
			else {
				this.instance.clearWalkAnimationTime();
			}
		}

		private void clearMovementAnimation() {
			this.walkMovementSpeed = 0;
			this.instance.clearWalkAnimationTime();
		}

		@Override
		public boolean addSecondaryTag(final AnimationTokens.SecondaryTag tag) {
			return this.secondaryAnimationTags.add(tag);
		}

		@Override
		public boolean removeSecondaryTag(final AnimationTokens.SecondaryTag tag) {
			return this.secondaryAnimationTags.remove(tag);
		}

		@Override
		public void forceResetCurrentAnimation() {
			if (isWaiting()) {
				return;
			}
			if (!this.animationQueue.isEmpty()) {
				playQueued(this.animationQueue.poll());
			}
			else if (this.walkMovementSpeed > 0) {
				playWalkAnimation(true, this.walkMovementSpeed, this.currentlyAllowingRarityVariations);
			}
			else {
				playAnimation(true, this.currentAnimation, this.currentAnimationSecondaryTags, this.currentSpeedRatio,
						this.currentlyAllowingRarityVariations);
			}
		}

		@Override
		public void replayEndedAnimation() {
			if (isWaiting() || !this.instance.sequenceEnded) {
				return;
			}
			final QueuedAnimation nextAnimation = this.animationQueue.poll();
			if (nextAnimation != null) {
				playQueued(nextAnimation);
			}
			else if (this.walkMovementSpeed > 0) {
				playWalkAnimation(true, this.walkMovementSpeed, this.currentlyAllowingRarityVariations);
			}
			else if (this.currentSequenceIndex != -1) {
				playAnimation(true, this.currentSequenceIndex, this.currentSpeedRatio,
						this.currentlyAllowingRarityVariations);
			}
			else {
				playAnimation(true, this.currentAnimation, this.currentAnimationSecondaryTags, this.currentSpeedRatio,
						this.currentlyAllowingRarityVariations);
			}
		}

		@Override
		public EnumSet<SecondaryTag> getSecondaryTags() {
			return this.secondaryAnimationTags;
		}

		/**
		 * Sets who is told when the animation state changes from outside the instance (a new animation or a queued
		 * one), so an owner with nothing to do need not be updated every frame.
		 */
		public void setActivityObserver(final Runnable activityObserver) {
			this.activityObserver = activityObserver;
		}

		public void wake() {
			SimThreadGuard.assertGl();
			if (this.activityObserver != null) {
				this.activityObserver.run();
			}
		}

		@Override
		public void playAnimation(final boolean force, final int sequenceIndex, final float speedRatio,
				final boolean allowRarityVariations) {
			clearMovementAnimation();
			wake();
			this.animationQueue.clear();
			if (isWaiting()) {
				keepWhileWaiting(null, SequenceUtils.EMPTY, sequenceIndex, speedRatio, 0, allowRarityVariations);
				return;
			}
			if (force || this.instance.sequenceEnded) {
				this.currentSpeedRatio = speedRatio;
				applyAnimationSpeed();
				final MdxModel model = (MdxModel) this.instance.model;
				if ((sequenceIndex >= 0) && (sequenceIndex < model.sequences.size())) {
					final Sequence sequence = model.sequences.get(sequenceIndex);
					final boolean isWalk = sequence.getPrimaryTags().contains(PrimaryTag.WALK);
					if (!isWalk && (this.currentAnimation == PrimaryTag.WALK)) {
						this.lastWalkFrame = this.instance.frame;
					}
					this.instance.setSequence(sequenceIndex);
					if ((this.lastWalkFrame != -1) && (isWalk) && (this.currentAnimation != PrimaryTag.WALK)) {
						this.instance.setFrame(this.instance.clampFrame(this.lastWalkFrame));
					}
					this.currentAnimation = Sequence.any(sequence.getPrimaryTags());
					this.currentAnimationSecondaryTags = sequence.getSecondaryTags();
					this.currentlyAllowingRarityVariations = allowRarityVariations;
					this.currentSequenceIndex = sequenceIndex;
				}
			}
		}

		@Override
		public void playAnimation(final boolean force, final PrimaryTag animationName,
				final EnumSet<SecondaryTag> secondaryAnimationTags, final float speedRatio,
				final boolean allowRarityVariations) {
			clearMovementAnimation();
			wake();
			this.animationQueue.clear();
			if (isWaiting()) {
				keepWhileWaiting(animationName, secondaryAnimationTags, -1, speedRatio, 0, allowRarityVariations);
				return;
			}
			if (force || (animationName != this.currentAnimation)
					|| !secondaryAnimationTags.equals(this.currentAnimationSecondaryTags)
					|| this.instance.sequenceEnded) {
				this.currentSpeedRatio = speedRatio;
				this.recycleSet.clear();
				this.recycleSet.addAll(this.secondaryAnimationTags);
				this.recycleSet.addAll(secondaryAnimationTags);
				applyAnimationSpeed();
				if ((animationName != PrimaryTag.WALK) && (this.currentAnimation == PrimaryTag.WALK)) {
					this.lastWalkFrame = this.instance.frame;
				}
				if (SequenceUtils.randomSequence(this.instance, animationName, this.recycleSet,
						allowRarityVariations) != null) {
					if ((this.lastWalkFrame != -1) && (animationName == PrimaryTag.WALK)
							&& (this.currentAnimation != PrimaryTag.WALK)) {
						this.instance.setFrame(this.instance.clampFrame(this.lastWalkFrame));
					}
					this.currentAnimation = animationName;
					this.currentAnimationSecondaryTags = secondaryAnimationTags;
					this.currentlyAllowingRarityVariations = allowRarityVariations;
					this.currentSequenceIndex = -1;
				}
			}
		}

		@Override
		public void playAnimationWithDuration(final boolean force, final PrimaryTag animationName,
				final EnumSet<SecondaryTag> secondaryAnimationTags, final float duration,
				final boolean allowRarityVariations) {
			clearMovementAnimation();
			wake();
			this.animationQueue.clear();
			if (isWaiting()) {
				keepWhileWaiting(animationName, secondaryAnimationTags, -1, 1.0f, duration, allowRarityVariations);
				return;
			}
			if (force || (animationName != this.currentAnimation)
					|| !secondaryAnimationTags.equals(this.currentAnimationSecondaryTags)) {
				this.recycleSet.clear();
				this.recycleSet.addAll(this.secondaryAnimationTags);
				this.recycleSet.addAll(secondaryAnimationTags);
				if ((animationName != PrimaryTag.WALK) && (this.currentAnimation == PrimaryTag.WALK)) {
					this.lastWalkFrame = this.instance.frame;
				}
				final Sequence sequence = SequenceUtils.randomSequence(this.instance, animationName, this.recycleSet,
						allowRarityVariations);
				if (sequence != null) {
					if ((this.lastWalkFrame != -1) && (animationName == PrimaryTag.WALK)
							&& (this.currentAnimation != PrimaryTag.WALK)) {
						this.instance.setFrame(this.instance.clampFrame(this.lastWalkFrame));
					}
					this.currentAnimation = animationName;
					this.currentAnimationSecondaryTags = secondaryAnimationTags;
					this.currentlyAllowingRarityVariations = allowRarityVariations;
					this.currentSequenceIndex = -1;
					// A script's zero or negative duration has no speed to fit: the sequence plays at its own pace.
					this.currentSpeedRatio = duration > 0
							? ((sequence.getInterval()[1] - sequence.getInterval()[0]) / 1000.0f) / duration
							: 1.0f;
					applyAnimationSpeed();
					if (this.currentSpeedRatio == 0) {
						// An endless duration (a corpse that never decays) holds the first frame; a blend into a
						// pose that never advances would never finish.
						this.instance.endBlending();
					}
				}
			}
		}

		@Override
		public void queueAnimation(final PrimaryTag animationName, final EnumSet<SecondaryTag> secondaryAnimationTags,
				final boolean allowRarityVariations) {
			wake();
			this.animationQueue.add(new QueuedAnimation(animationName, secondaryAnimationTags, allowRarityVariations,
					null));
		}

		/** Queues an animation a script named by a sequence's own name, with the tags it falls back to. */
		public void queueAnimationNamed(final String name, final PrimaryTag animationName,
				final EnumSet<SecondaryTag> secondaryAnimationTags, final boolean allowRarityVariations) {
			wake();
			this.animationQueue.add(new QueuedAnimation(animationName, secondaryAnimationTags, allowRarityVariations,
					name));
		}

		/**
		 * Plays the sequence a script names by its own name (Reforged's "Cinematic Listening One", which no tag
		 * spells out). The tags alone would match every sequence with a "Cinematic" tag and play any of them.
		 *
		 * @return false when the model has no sequence of that name, so the tags are used instead
		 */
		public boolean playAnimationNamed(final String name, final PrimaryTag animationName,
				final EnumSet<SecondaryTag> secondaryAnimationTags, final boolean allowRarityVariations) {
			clearMovementAnimation();
			wake();
			if (isWaiting()) {
				this.animationQueue.clear();
				keepWhileWaiting(animationName, secondaryAnimationTags, -1, 1.0f, 0, allowRarityVariations);
				this.waitingName = name;
				return true;
			}
			final IndexedSequence sequence = SequenceUtils.selectSequenceByName(name,
					((MdxModel) this.instance.model).sequences, allowRarityVariations, Math::random);
			if (sequence == null) {
				return false;
			}
			playAnimation(true, sequence.index, 1.0f, allowRarityVariations);
			return true;
		}

		/** Plays the next queued animation; those behind it stay queued. */
		private void playQueued(final QueuedAnimation next) {
			final List<QueuedAnimation> rest = new ArrayList<>(this.animationQueue);
			if ((next.sequenceName == null) || !playAnimationNamed(next.sequenceName, next.animationName,
					next.secondaryAnimationTags, next.allowRarityVariations)) {
				playAnimation(true, next.animationName, next.secondaryAnimationTags, 1.0f,
						next.allowRarityVariations);
			}
			this.animationQueue.clear();
			this.animationQueue.addAll(rest);
		}

		public void setAnimationWalkSpeed(final float animationWalkSpeed) {
			this.animationWalkSpeed = animationWalkSpeed;
		}

		public void setAnimationRunSpeed(final float animationRunSpeed) {
			this.animationRunSpeed = animationRunSpeed;
		}
		
		@Override
		public void playStopAnimation() {
			if (!isAnimationQueued(PrimaryTag.STAND)) {
				playAnimation(false, PrimaryTag.STAND, SequenceUtils.EMPTY, 1.0f, true);
			}
		}

		private boolean isAnimationQueued(final PrimaryTag animationName) {
			for (QueuedAnimation anim : this.animationQueue) {
				// A name without a primary tag, like Reforged's "Cinematic Standard One", queues none.
				if (anim.animationName == animationName) {
					return true;
				}
			}
			return false;
		}

		public void update() {
			if (isWaiting()) {
				return;
			}
			if (this.instance.sequenceEnded || (this.instance.sequence == -1)) {
				// animation done
				if ((this.instance.sequence != -1) && (((MdxModel) this.instance.model).getSequences()
						.get(this.instance.sequence).getFlags() == 0)) {
					// animation is a looping animation
					if (this.walkMovementSpeed > 0) {
						playWalkAnimation(true, this.walkMovementSpeed, this.currentlyAllowingRarityVariations);
					}
					else if (this.currentSequenceIndex != -1) {
						playAnimation(true, this.currentSequenceIndex, this.currentSpeedRatio,
								this.currentlyAllowingRarityVariations);
					}
					else {
						playAnimation(true, this.currentAnimation, this.currentAnimationSecondaryTags,
								this.currentSpeedRatio, this.currentlyAllowingRarityVariations);
					}
				}
				else {
					final QueuedAnimation nextAnimation = this.animationQueue.poll();
					if (nextAnimation != null) {
						playQueued(nextAnimation);
					}
					else if ((this.instance.sequence != -1) && (this.currentAnimation == null)) {
						// A one-shot a script asked for by a name with no primary tag (Reforged's "Cinematic Agree
						// One") would otherwise hold its last frame for good; the unit goes back to standing.
						playAnimation(true, PrimaryTag.STAND, SequenceUtils.EMPTY, 1.0f, true);
					}
				}
			}
			if (this.bonesToFind && ((this.turretFacingLock != null) || (this.headFacingLock != null))) {
				this.bonesToFind = false;
				this.turretBone = this.instance.inefficientlyGetNodeByNameSearch("bone_turret");
				this.headBone = this.instance.inefficientlyGetNodeByNameSearch("bone_head");
			}
			applyLock(this.turretBone, this.turretFacingLock);
			applyLock(this.headBone, this.headFacingLock);
		}

		private static void applyLock(final MdxNode turretBone, final LockTarget turretFacingLock) {
			if (turretBone != null) {
				if (turretFacingLock == null) {
					if (turretBone.overrideWorldRotation != null) {
						turretBone.setOverrideWorldRotation(null);
					}
				}
				else {
					if (turretBone.overrideWorldRotation == null) {
						turretBone.setOverrideWorldRotation(new Quaternion());
					}
					turretFacingLock.apply(turretBone, turretBone.overrideWorldRotation);
				}
			}
		}

		@Override
		public void lockTurretFacing(final AbilityTarget target) {
			this.turretFacingLock = new LockTargetGame(target);
		}

		public void lockTurretFacing(final GenericNode modelComponent, final Vector3 offset) {
			this.turretFacingLock = new LockTargetRenderGeometry(modelComponent, offset);
		}

		@Override
		public void clearTurretFacing() {
			this.turretFacingLock = null;
		}

		@Override
		public void lockHeadFacing(final AbilityTarget target) {
			this.headFacingLock = new LockTargetGame(target);
		}

		public void lockHeadFacing(final GenericNode modelComponent, final Vector3 offset) {
			this.headFacingLock = new LockTargetRenderGeometry(modelComponent, offset);
		}

		@Override
		public void clearHeadFacing() {
			this.headFacingLock = null;
		}
	}

	public static final class QueuedAnimation {
		private final PrimaryTag animationName;
		private final EnumSet<SecondaryTag> secondaryAnimationTags;
		private final boolean allowRarityVariations;
		private final String sequenceName;

		public QueuedAnimation(final PrimaryTag animationName, final EnumSet<SecondaryTag> secondaryAnimationTags,
				final boolean allowRarityVariations, final String sequenceName) {
			this.animationName = animationName;
			this.secondaryAnimationTags = secondaryAnimationTags;
			this.allowRarityVariations = allowRarityVariations;
			this.sequenceName = sequenceName;
		}
	}

	SplatMover getSelectionPreviewHighlight();
}
