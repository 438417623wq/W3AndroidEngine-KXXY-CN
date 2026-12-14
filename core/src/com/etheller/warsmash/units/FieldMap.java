package com.etheller.warsmash.units;

import java.util.ArrayList;
import java.util.List;

/**
 * The fields of one object: an open addressing table of two arrays. The game's object data holds about a million
 * fields, which cost a hash map node each in the plain map.
 */
final class FieldMap {
	private StringKey[] keys;
	private FieldList[] values;
	private int size;
	// Set by compact(): the keys and values are exactly size long and sorted by hash, and the entries are found by
	// binary search; the table takes up half as much, and the first change makes it an open addressing table again.
	private boolean sorted;

	int size() {
		return this.size;
	}

	FieldList get(final StringKey key) {
		if (this.keys == null) {
			return null;
		}
		if (this.sorted) {
			final int hash = key.hashCode();
			for (int i = firstWithHash(hash); (i < this.size) && (this.keys[i].hashCode() == hash); i++) {
				if (this.keys[i].equals(key)) {
					return this.values[i];
				}
			}
			return null;
		}
		final int mask = this.keys.length - 1;
		for (int i = key.hashCode() & mask;; i = (i + 1) & mask) {
			final StringKey found = this.keys[i];
			if (found == null) {
				return null;
			}
			if (found.equals(key)) {
				return this.values[i];
			}
		}
	}

	/** The lookup of {@link #get(StringKey)} for a key not made yet: the same hash and the same case blind match. */
	FieldList get(final String name) {
		if (this.keys == null) {
			return null;
		}
		if (this.sorted) {
			final int hash = StringKey.hashOf(name);
			for (int i = firstWithHash(hash); (i < this.size) && (this.keys[i].hashCode() == hash); i++) {
				if (this.keys[i].getString().equalsIgnoreCase(name)) {
					return this.values[i];
				}
			}
			return null;
		}
		final int mask = this.keys.length - 1;
		for (int i = StringKey.hashOf(name) & mask;; i = (i + 1) & mask) {
			final StringKey found = this.keys[i];
			if (found == null) {
				return null;
			}
			if (found.getString().equalsIgnoreCase(name)) {
				return this.values[i];
			}
		}
	}

	boolean containsKey(final String name) {
		return get(name) != null;
	}

	boolean containsKey(final StringKey key) {
		return get(key) != null;
	}

	void put(final StringKey key, final FieldList value) {
		unsort();
		if ((this.keys == null) || (((this.size + 1) * 4) > (this.keys.length * 3))) {
			resize(this.keys == null ? 4 : this.keys.length * 2);
		}
		final int mask = this.keys.length - 1;
		for (int i = key.hashCode() & mask;; i = (i + 1) & mask) {
			final StringKey found = this.keys[i];
			if (found == null) {
				this.keys[i] = key;
				this.values[i] = value;
				this.size++;
				return;
			}
			if (found.equals(key)) {
				// An existing key keeps its spelling, as the plain map does.
				this.values[i] = value;
				return;
			}
		}
	}

	void remove(final StringKey key) {
		if (this.keys == null) {
			return;
		}
		unsort();
		final int mask = this.keys.length - 1;
		int i = key.hashCode() & mask;
		while (this.keys[i] != null) {
			if (this.keys[i].equals(key)) {
				this.keys[i] = null;
				this.values[i] = null;
				this.size--;
				// Entries that probed past the freed slot move up so that lookups still find them.
				for (int j = (i + 1) & mask; this.keys[j] != null; j = (j + 1) & mask) {
					final StringKey moveKey = this.keys[j];
					final FieldList moveValue = this.values[j];
					this.keys[j] = null;
					this.values[j] = null;
					this.size--;
					put(moveKey, moveValue);
				}
				return;
			}
			i = (i + 1) & mask;
		}
	}

	List<StringKey> keyList() {
		final List<StringKey> list = new ArrayList<>(this.size);
		if (this.keys != null) {
			for (final StringKey key : this.keys) {
				if (key != null) {
					list.add(key);
				}
			}
		}
		return list;
	}

	/**
	 * Packs the table for fields that are only read from here on. The open addressing table keeps a quarter to two
	 * thirds of its slots empty, which on the game's thirty-odd thousand objects is most of what their fields cost.
	 */
	void compact() {
		if (this.sorted || (this.keys == null)) {
			return;
		}
		final int count = this.size;
		final long[] order = new long[count];
		int n = 0;
		for (int i = 0; i < this.keys.length; i++) {
			if (this.keys[i] != null) {
				// the hash in the high half, the slot below it: a sort of numbers, no objects to compare
				order[n++] = ((long) this.keys[i].hashCode() << 32) | i;
			}
		}
		java.util.Arrays.sort(order);
		final StringKey[] packedKeys = new StringKey[count];
		final FieldList[] packedValues = new FieldList[count];
		for (int i = 0; i < count; i++) {
			final int slot = (int) order[i];
			packedKeys[i] = this.keys[slot];
			packedValues[i] = this.values[slot];
		}
		this.keys = packedKeys;
		this.values = packedValues;
		this.sorted = true;
	}

	/** The first index whose key hash is not below the given one. */
	private int firstWithHash(final int hash) {
		int low = 0;
		int high = this.size;
		while (low < high) {
			final int middle = (low + high) >>> 1;
			if (this.keys[middle].hashCode() < hash) {
				low = middle + 1;
			}
			else {
				high = middle;
			}
		}
		return low;
	}

	private void unsort() {
		if (!this.sorted) {
			return;
		}
		this.sorted = false;
		final StringKey[] packedKeys = this.keys;
		final FieldList[] packedValues = this.values;
		this.keys = null;
		this.values = null;
		this.size = 0;
		for (int i = 0; i < packedKeys.length; i++) {
			put(packedKeys[i], packedValues[i]);
		}
	}

	private void resize(final int capacity) {
		final StringKey[] oldKeys = this.keys;
		final FieldList[] oldValues = this.values;
		this.keys = new StringKey[capacity];
		this.values = new FieldList[capacity];
		this.size = 0;
		for (int i = 0; oldKeys != null && i < oldKeys.length; i++) {
			if (oldKeys[i] != null) {
				put(oldKeys[i], oldValues[i]);
			}
		}
	}
}
