package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.SecondaryTag;
import com.hiveworkshop.rms.parsers.mdlx.MdlxSequence;

class SequenceNameMatchTest {
	private static final String[] NAMES = { "Stand 1", "Walk 1", "Cinematic Agree One", "Cinematic Headnod One",
			"Cinematic Headshake One", "Cinematic Listening One", "Cinematic Standard One", "Cinematic Walk one" };

	private static List<Sequence> model() {
		final List<Sequence> sequences = new ArrayList<>();
		for (final String name : NAMES) {
			final MdlxSequence sequence = new MdlxSequence();
			sequence.name = name;
			sequences.add(new Sequence(sequence));
		}
		return sequences;
	}

	@Test
	void aScriptNameThatTagsDoNotSpellOutIsASequenceName() {
		final EnumSet<PrimaryTag> primary = EnumSet.noneOf(PrimaryTag.class);
		final EnumSet<SecondaryTag> secondary = EnumSet.noneOf(SecondaryTag.class);
		assertFalse(Sequence.populateTags(primary, secondary, "Cinematic Listening One"));
		assertTrue(Sequence.populateTags(primary, secondary, "stand work"));
		assertTrue(Sequence.populateTags(primary, secondary, "Stand"));
	}

	@Test
	void everyCinematicNameFindsItsOwnSequence() {
		final List<Sequence> sequences = model();
		for (int i = 2; i < NAMES.length; i++) {
			if (NAMES[i].startsWith("Cinematic Walk")) {
				continue;
			}
			final IndexedSequence found = SequenceUtils.selectSequenceByName(NAMES[i].toUpperCase(), sequences, true,
					() -> 0.5);
			assertEquals(i, found.index, NAMES[i]);
		}
	}

	@Test
	void theTagsAloneCouldPlayAnyCinematicSequence() {
		final List<Sequence> sequences = model();
		final EnumSet<PrimaryTag> primary = EnumSet.noneOf(PrimaryTag.class);
		final EnumSet<SecondaryTag> secondary = EnumSet.noneOf(SecondaryTag.class);
		Sequence.populateTags(primary, secondary, "Cinematic Listening One");
		final Set<Integer> picked = new HashSet<>();
		for (int step = 0; step < 20; step++) {
			final double roll = step / 20.0;
			picked.add(SequenceUtils.selectSequence(Sequence.any(primary), secondary, sequences, true,
					() -> roll).index);
		}
		assertTrue(picked.size() > 1, "the tag lookup is not specific to the name: " + picked);
	}

	@Test
	void anUnknownOrEmptyNameFindsNothing() {
		final List<Sequence> sequences = model();
		assertNull(SequenceUtils.selectSequenceByName("Cinematic Dance One", sequences, true, () -> 0.5));
		assertNull(SequenceUtils.selectSequenceByName("  ", sequences, true, () -> 0.5));
		assertNull(SequenceUtils.selectSequenceByName(null, sequences, true, () -> 0.5));
	}
}
