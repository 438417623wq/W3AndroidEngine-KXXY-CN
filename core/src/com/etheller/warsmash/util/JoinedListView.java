package com.etheller.warsmash.util;

import java.util.AbstractList;
import java.util.List;
import java.util.RandomAccess;

/**
 * The entries of one list followed by those of another, as the two were when the view was made, with no copy. It
 * reads like the list {@code new ArrayList<>(first)} plus {@code addAll(second)} as long as the first list does not
 * change and the second only gets entries added at its end.
 */
public final class JoinedListView<T> extends AbstractList<T> implements RandomAccess {
	private final List<T> first;
	private final List<T> second;
	private final int firstSize;
	private final int size;

	public JoinedListView(final List<T> first, final List<T> second) {
		this.first = first;
		this.second = second;
		this.firstSize = first.size();
		this.size = this.firstSize + second.size();
	}

	@Override
	public T get(final int index) {
		if ((index < 0) || (index >= this.size)) {
			throw new IndexOutOfBoundsException("Index: " + index);
		}
		return (index < this.firstSize) ? this.first.get(index) : this.second.get(index - this.firstSize);
	}

	@Override
	public int size() {
		return this.size;
	}
}
