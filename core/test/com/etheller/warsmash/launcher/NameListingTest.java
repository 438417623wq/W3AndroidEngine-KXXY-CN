package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The listing a document tree is read through: kept until dropped, names in any letter case. */
class NameListingTest {
	private final List<String> names = new ArrayList<>();
	private final List<String> log = new ArrayList<>();
	private int loads;

	private NameListing<String> listing() {
		return new NameListing<>(() -> {
			this.loads++;
			return new ArrayList<>(this.names);
		}, name -> name, this.log::add);
	}

	@Test
	void theListingIsReadOnceUntilItIsDropped() throws IOException {
		this.names.add("War3.mpq");
		final NameListing<String> listing = listing();
		assertEquals("War3.mpq", listing.find("war3.mpq", any -> true));
		this.names.add("war3x.mpq");
		assertNull(listing.find("war3x.mpq", any -> true));
		assertEquals(1, this.loads);
		listing.invalidate();
		assertEquals("war3x.mpq", listing.find("WAR3X.MPQ", any -> true));
		assertEquals(2, this.loads);
	}

	@Test
	void theExactLetterCaseWinsWhateverTheProviderListsFirst() throws IOException {
		this.names.addAll(Arrays.asList("Units", "units", "UNITS"));
		final NameListing<String> listing = listing();
		assertEquals("units", listing.find("units", any -> true));
		assertEquals("Units", listing.find("Units", any -> true));
		assertEquals(0, this.log.size());
	}

	@Test
	void withoutTheExactCaseTheFirstBySortOrderIsTakenAndSaid() throws IOException {
		this.names.addAll(Arrays.asList("units", "Units"));
		assertEquals("Units", listing().find("UNITS", any -> true));
		final List<String> reversed = new ArrayList<>(this.names);
		this.names.clear();
		this.names.addAll(Arrays.asList(reversed.get(1), reversed.get(0)));
		assertEquals("Units", listing().find("UNITS", any -> true));
		assertEquals(2, this.log.size());
	}

	@Test
	void aSingleNameInAnotherCaseIsTakenWithoutALogLine() throws IOException {
		this.names.add("Units");
		assertEquals("Units", listing().find("units", any -> true));
		assertEquals(0, this.log.size());
	}

	@Test
	void theKindFiltersWhatIsCountedAsTheSameName() throws IOException {
		this.names.addAll(Arrays.asList("data", "Data.d"));
		assertEquals("data", listing().find("DATA", name -> !name.contains(".")));
		assertEquals(0, this.log.size());
	}
}
