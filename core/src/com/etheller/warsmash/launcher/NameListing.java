package com.etheller.warsmash.launcher;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A folder's children as a provider listed them, read once and looked up by name in any letter case. The listing is
 * kept until {@link #invalidate} drops it, which whoever changes the folder (or finds a listed child gone) has to call;
 * a lookup after that lists again.
 */
public final class NameListing<T> {
	/** Lists the folder; every call is a query to the provider. */
	public interface Loader<T> {
		List<T> load() throws IOException;
	}

	private final Loader<T> loader;
	private final Function<T, String> nameOf;
	private final Consumer<String> log;
	private List<T> listing;
	private Map<String, List<T>> byName;

	public NameListing(final Loader<T> loader, final Function<T, String> nameOf, final Consumer<String> log) {
		this.loader = loader;
		this.nameOf = nameOf;
		this.log = log;
	}

	/** Forgets the listing: the next call lists the folder again. */
	public synchronized void invalidate() {
		this.listing = null;
		this.byName = null;
	}

	public synchronized List<T> entries() throws IOException {
		load();
		return Collections.unmodifiableList(this.listing);
	}

	/**
	 * The child of this name: the exact letter case first, else the one of the other cases that sorts first (the order
	 * the provider lists in says nothing), with a line in the log; only of the kind the filter takes.
	 */
	public synchronized T find(final String name, final Predicate<T> kind) throws IOException {
		load();
		final List<T> same = this.byName.get(name.toLowerCase(Locale.ROOT));
		if (same == null) {
			return null;
		}
		T other = null;
		int candidates = 0;
		for (final T entry : same) {
			if (!kind.test(entry)) {
				continue;
			}
			candidates++;
			final String found = this.nameOf.apply(entry);
			if (name.equals(found)) {
				return entry;
			}
			if ((other == null) || (found.compareTo(this.nameOf.apply(other)) < 0)) {
				other = entry;
			}
		}
		if ((other != null) && (candidates > 1)) {
			this.log.accept("several names match " + name + " in other letter cases; " + this.nameOf.apply(other)
					+ " is taken");
		}
		return other;
	}

	private void load() throws IOException {
		if (this.listing != null) {
			return;
		}
		final List<T> found = this.loader.load();
		final Map<String, List<T>> names = new HashMap<>();
		for (final T entry : found) {
			names.computeIfAbsent(this.nameOf.apply(entry).toLowerCase(Locale.ROOT), k -> new ArrayList<>(1))
					.add(entry);
		}
		this.byName = names;
		this.listing = found;
	}
}
