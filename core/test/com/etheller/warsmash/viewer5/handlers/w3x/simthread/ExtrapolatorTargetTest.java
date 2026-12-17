package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A missile carried on past the newest frame heads for the unit it chases, not for a later unit with its handle. */
class ExtrapolatorTargetTest {
	private static final int TARGET_HANDLE = 42;

	private static PresentationClock extrapolating(final SimFrame frame, final long millis) {
		return new PresentationClock() {
			@Override
			public void advance(final long realNanos) {
			}

			@Override
			public long presentationMillis() {
				return 0;
			}

			@Override
			public SimFrame frameBefore() {
				return frame;
			}

			@Override
			public SimFrame frameAfter() {
				return null;
			}

			@Override
			public float interpolation() {
				return 1f;
			}

			@Override
			public State state() {
				return State.EXTRAPOLATING;
			}

			@Override
			public SimFrame framePrevious() {
				return null;
			}

			@Override
			public long extrapolatedMillis() {
				return millis;
			}

			@Override
			public float presentationMillisExact() {
				return 0;
			}

			@Override
			public long retainFromSequence() {
				return 0;
			}

			@Override
			public long leadMillis() {
				return 0;
			}

			@Override
			public void setTimeScale(final float scale) {
			}

			@Override
			public void setPaused(final boolean paused) {
			}

			@Override
			public void reset(final long gameTimeMillis) {
			}
		};
	}

	/** A missile at the origin chasing the unit of the handle with the serial; its point is straight up the y axis. */
	private static SimFrame frame(final int chasedSerial, final int unitSerial) {
		final SimFrame frame = new SimFrame();
		final WorldObjectFrameState missiles = frame.projectiles;
		final int row = missiles.addRow();
		missiles.handle[row] = 7;
		missiles.speed[row] = 1000f;
		missiles.target[row] = TARGET_HANDLE;
		missiles.targetSerial[row] = chasedSerial;
		missiles.targetX[row] = 0f;
		missiles.targetY[row] = 1000f;
		missiles.flags[row] = WorldObjectFrameState.VISIBLE;
		final UnitFrameState units = frame.units;
		final int unitRow = units.addRow();
		units.handle[unitRow] = TARGET_HANDLE;
		units.serial[unitRow] = unitSerial;
		units.x[unitRow] = 1000f;
		units.y[unitRow] = 0f;
		return frame;
	}

	@Test
	void headsForTheChasedUnit() {
		final Extrapolator.ObjectPose pose = new Extrapolator.ObjectPose();
		assertTrue(Extrapolator.sampleObject(extrapolating(frame(5, 5), 100), Extrapolator.PROJECTILES, 7, 0, pose));
		assertTrue(pose.extrapolated);
		assertEquals(100f, pose.x, 0.01f);
		assertEquals(0f, pose.y, 0.01f);
	}

	@Test
	void aReusedHandleIsNotTheChasedUnit() {
		final Extrapolator.ObjectPose pose = new Extrapolator.ObjectPose();
		assertTrue(Extrapolator.sampleObject(extrapolating(frame(5, 9), 100), Extrapolator.PROJECTILES, 7, 0, pose));
		assertTrue(pose.extrapolated);
		assertEquals(0f, pose.x, 0.01f);
		assertEquals(100f, pose.y, 0.01f);
	}
}
