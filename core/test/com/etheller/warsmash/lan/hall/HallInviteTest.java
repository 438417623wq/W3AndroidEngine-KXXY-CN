package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HallInviteTest {
	private static HallInvite create(final String password) throws Exception {
		return HallInvite.create("relay.example.com", "Friday Night", password);
	}

	@Test
	void anInvitationSurvivesTheRoundTrip() throws Exception {
		final HallInvite made = create("");
		final HallInvite read = HallInvite.decode(made.encode());
		assertEquals(made.hallId(), read.hallId());
		assertEquals("Friday Night", read.lobbyName());
		assertEquals("tcp://relay.example.com:11010", read.node());
		assertFalse(read.passwordRequired());
		assertEquals(made.networkName(), read.networkName());
		assertEquals(made.networkSecret(""), read.networkSecret(null));
	}

	@Test
	void theOneLineFormToleratesWhitespace() throws Exception {
		final HallInvite made = create("");
		final String code = made.encode();
		final String wrapped = code.substring(0, 12) + "\n  " + code.substring(12, 24) + "\n" + code.substring(24);
		assertEquals(made.hallId(), HallInvite.decode(wrapped).hallId());
	}

	@Test
	void anOpenHallCarriesItsKey() throws Exception {
		final HallInvite made = create("");
		final String code = made.encode();
		assertTrue(code.length() > HallInvite.PREFIX.length());
		final String secret = made.networkSecret(null);
		assertEquals(secret, made.networkSecret("anything ignored"));
		assertTrue(secret.length() >= 32);
	}

	@Test
	void aLockedHallCarriesNoKeyAndItsSecretComesFromThePassword() throws Exception {
		final HallInvite made = create("open sesame");
		assertTrue(made.passwordRequired());
		final String code = made.encode();
		final HallInvite read = HallInvite.decode(code);
		assertTrue(read.passwordRequired());
		assertEquals(made.networkSecret("open sesame"), read.networkSecret("open sesame"));
		assertNotEquals(read.networkSecret("open sesame"), read.networkSecret("other"));
	}

	@Test
	void aWrongPasswordIsADifferentHall() throws Exception {
		final HallInvite made = create("one");
		final HallInvite read = HallInvite.decode(made.encode());
		// The secret never travels; a wrong password simply makes a different network with the same name.
		assertNotEquals(made.networkSecret("one"), read.networkSecret("two"));
	}

	@Test
	void aLockedInvitationNeedsItsPassword() throws Exception {
		final HallInvite made = create("secret");
		final HallInvite read = HallInvite.decode(made.encode());
		assertThrows(IllegalArgumentException.class, () -> read.networkSecret(""));
		assertThrows(IllegalArgumentException.class, () -> read.networkSecret(null));
	}

	@Test
	void twoHallsOfOneNameStayApart() throws Exception {
		final HallInvite first = create("");
		final HallInvite second = create("");
		assertNotEquals(first.hallId(), second.hallId());
		assertNotEquals(first.networkName(), second.networkName());
		assertNotEquals(first.encode(), second.encode());
		assertEquals(11, first.displayId().length());
	}

	@Test
	void aDamagedInvitationSaysWhatIsWrong() {
		assertEquals(HallInvite.Problem.EMPTY, problem(null));
		assertEquals(HallInvite.Problem.EMPTY, problem("   "));
		assertEquals(HallInvite.Problem.FORMAT, problem("hello"));
		assertEquals(HallInvite.Problem.FORMAT, problem(HallInvite.PREFIX + "!!!"));
		assertEquals(HallInvite.Problem.FORMAT, problem("v=1\nid=ABCDE-FGHIJ\nnode=tcp://host:11010\nname=Hi\npw=1\nkey=00"));
		assertEquals(HallInvite.Problem.VERSION, problem("v=9\nid=ABCDE-FGHIJ\nnode=tcp://host:11010\nname=Hi\npw=0\nkey="
				+ "0123456789abcdef0123456789abcdef"));
		assertEquals(HallInvite.Problem.HALL_ID, problem("v=1\nid=short\nnode=tcp://host:11010\nname=Hi\npw=0\nkey="
				+ "0123456789abcdef0123456789abcdef"));
		assertEquals(HallInvite.Problem.NODE, problem("v=1\nid=ABCDE-FGHIJ\nnode=http://host\nname=Hi\npw=0\nkey="
				+ "0123456789abcdef0123456789abcdef"));
		assertEquals(HallInvite.Problem.NAME, problem("v=1\nid=ABCDE-FGHIJ\nnode=tcp://host:11010\nname=\npw=0\nkey="
				+ "0123456789abcdef0123456789abcdef"));
		assertEquals(HallInvite.Problem.KEY, problem("v=1\nid=ABCDE-FGHIJ\nnode=tcp://host:11010\nname=Hi\npw=0\nkey=zz"));
	}

	@Test
	void theReadableFormIsAcceptedToo() throws Exception {
		final HallInvite made = create("");
		final String payload = "v=1\r\nid=" + made.displayId() + "\r\nnode=" + made.node() + "\r\nname="
				+ made.lobbyName() + "\r\npw=0\r\nkey=" + made.networkSecret(null) + "\r\n";
		assertEquals(made.hallId(), HallInvite.decode(payload).hallId());
		// A lowercase hall id and the characters crockford reads alike work as the same id.
		assertEquals(made.hallId(), HallInvite.decode(payload.replace(made.displayId(),
				made.displayId().toLowerCase().replace('0', 'o'))).hallId());
	}

	private static HallInvite.Problem problem(final String text) {
		try {
			HallInvite.decode(text);
			return null;
		}
		catch (final HallInvite.InvalidInviteException e) {
			return e.problem();
		}
	}
}
