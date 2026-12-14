package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class JoinedListViewTest {
	private static List<String> copy(final List<String> first, final List<String> second) {
		final List<String> all = new ArrayList<>(first);
		all.addAll(second);
		return all;
	}

	@Test
	void readsLikeTheCopy() {
		final List<List<String>> samples = Arrays.asList(Arrays.asList(), Arrays.asList("a"), Arrays.asList("a", "b", "c"));
		for (final List<String> first : samples) {
			for (final List<String> second : samples) {
				final List<String> view = new JoinedListView<>(first, second);
				final List<String> copy = copy(first, second);
				assertEquals(copy, view);
				assertEquals(copy.size(), view.size());
				final List<String> walked = new ArrayList<>();
				for (final String s : view) {
					walked.add(s);
				}
				assertEquals(copy, walked);
			}
		}
	}

	@Test
	void anEntryAddedToTheSecondListDuringTheWalkIsNotSeenAsInTheCopy() {
		final List<String> first = new ArrayList<>(Arrays.asList("a", "b"));
		final List<String> second = new ArrayList<>(Arrays.asList("c"));
		final List<String> copy = copy(first, second);
		final List<String> walkedView = new ArrayList<>();
		for (final String s : new JoinedListView<>(first, second)) {
			walkedView.add(s);
			second.add("new-" + s);
		}
		final List<String> walkedCopy = new ArrayList<>();
		for (final String s : copy) {
			walkedCopy.add(s);
		}
		assertEquals(walkedCopy, walkedView);
	}

	@Test
	void outOfRangeThrows() {
		final List<String> view = new JoinedListView<>(Arrays.asList("a"), Arrays.asList("b"));
		assertThrows(IndexOutOfBoundsException.class, () -> view.get(2));
		assertThrows(IndexOutOfBoundsException.class, () -> view.get(-1));
	}
}
