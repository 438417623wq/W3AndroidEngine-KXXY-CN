package com.etheller.warsmash.viewer5;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.ModelHandler;

/**
 * A model let go to save memory and read again: a reading that fails (a phone's heap ran out while it was parsed)
 * leaves it pending under its own file name and reads it again later, instead of an empty model for the rest of the
 * game, and the model can be let go again only once it is built.
 */
class ModelReloadTest {
	private static final String FILE = "units\\human\\footman\\footman.mdx";

	private static class FileModel extends Model<ModelHandler> {
		private boolean untouched = true;

		FileModel(final String fetchUrl) {
			super(null, null, ".mdx", PathSolver.DEFAULT, fetchUrl);
		}

		@Override
		protected ModelInstance createInstance(final int type) {
			throw new UnsupportedOperationException();
		}

		@Override
		protected boolean isUntouched() {
			return this.untouched;
		}

		@Override
		protected void lateLoad() {
		}

		@Override
		protected void load(final InputStream src, final Object options) {
			this.untouched = false;
		}

		@Override
		protected void error(final Exception e) {
		}
	}

	/** The state the viewer leaves a model in when it completes one whose reading failed. */
	private static void readingFailed(final FileModel model, final long now) {
		model.loadData(null, null);
		assertTrue(model.loadsAgainAfterFailure());
		model.waitToLoadAgain(now);
	}

	@Test
	void aFailedReadingOfAModelReadBeforeIsTriedAgainUnderItsOwnName() {
		final FileModel model = new FileModel(FILE);
		model.loadedBefore = true;
		model.requested();
		model.claim();
		model.setPending(true);
		readingFailed(model, 0);
		assertFalse(model.ok);
		assertFalse(model.loaded);
		assertTrue(model.isPending(), "its waiting instances stay with it");
		assertEquals(FILE, model.lazySource);
		assertFalse(model.isReleasable(), "a model whose reading is due again is never let go");
		assertTrue(model.waitsToLoadAgain(Model.RELOAD_RETRY_FIRST_NANOS - 1));
		assertFalse(model.waitsToLoadAgain(Model.RELOAD_RETRY_FIRST_NANOS));

		model.lazySource = null;
		model.loadData(new ByteArrayInputStream(new byte[] { 1 }), null);
		assertTrue(model.ok);
		assertFalse(model.loadsAgainAfterFailure());
		model.setPending(false);
		assertTrue(model.isReleasable(), "built again, it can be let go again when idle");
	}

	@Test
	void eachFailedReadingWaitsLongerUpToAHalfMinute() {
		final FileModel model = new FileModel(FILE);
		model.loadedBefore = true;
		model.setPending(true);
		long previous = 0;
		for (int i = 0; i < 10; i++) {
			readingFailed(model, 0);
			final long wait = model.reloadAtNanos;
			assertTrue(wait >= previous);
			assertTrue(wait <= Model.RELOAD_RETRY_MAX_NANOS);
			previous = wait;
		}
		assertEquals(Model.RELOAD_RETRY_MAX_NANOS, previous);
	}

	@Test
	void aWaitingModelIsNotBuiltAheadOfTheOthers() {
		final FileModel model = new FileModel(FILE);
		model.loadedBefore = true;
		model.setPending(true);
		readingFailed(model, 0);
		model.setUrgent(true);
		assertFalse(model.isUrgent());
	}

	@Test
	void aModelNeverReadBeforeOrOneHalfBuiltIsNotReadAgain() {
		final FileModel first = new FileModel(FILE);
		first.loadData(null, null);
		assertFalse(first.loadsAgainAfterFailure(), "a missing file stays missing");

		final FileModel halfBuilt = new FileModel(FILE) {
			@Override
			protected void load(final InputStream src, final Object options) {
				super.load(src, options);
				throw new IllegalStateException("bad file");
			}
		};
		halfBuilt.loadedBefore = true;
		halfBuilt.loadData(new ByteArrayInputStream(new byte[] { 1 }), null);
		assertFalse(halfBuilt.ok);
		assertFalse(halfBuilt.loadsAgainAfterFailure(), "what failed inside the build fails again");
	}
}
