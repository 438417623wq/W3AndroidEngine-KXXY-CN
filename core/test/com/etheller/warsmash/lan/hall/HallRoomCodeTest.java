package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.etheller.warsmash.lan.hall.HallInvite.InvalidInviteException;
import com.etheller.warsmash.lan.hall.HallInvite.Problem;

class HallRoomCodeTest {
	private static final String[] NODES = { "tcp://public.easytier.top:11010", "tcp://easytier.weiai.org.cn:11010",
			"tcp://225284.xyz:11010", "udp://us01.225284.xyz:11010" };
	private static final String CUSTOM = "tcp://relay.example.com:11010";
	private static final String ID = "0123456789";

	@Test
	void onlyFourAsciiDigitsInRangeAreRoomCodes() {
		assertTrue(HallRoomCode.isCode("1000"));
		assertTrue(HallRoomCode.isCode("9999"));
		for (final String invalid : new String[] { null, "", "   ", "0000", "0999", "123", "12345", "-123", "+123",
				" 1234", "1234\n", "12 3", "123a", "１２３４", "١٢٣٤", "123９", "1\t23", "code-1234" }) {
			assertFalse(HallRoomCode.isCode(invalid));
			assertFalse(HallRoomCode.needsCustomNode(invalid));
			assertThrows(InvalidInviteException.class, () -> HallInvite.fromRoomCode(invalid, CUSTOM));
		}
		for (int digit = 0; digit <= 9; digit++) {
			assertEquals(digit >= 8, HallRoomCode.needsCustomNode("123" + digit));
		}
	}

	@Test
	void eachBuiltInSlotBringsTwoIndependentPhonesToTheCreatorsNetwork() throws Exception {
		for (int slot = 0; slot < NODES.length; slot++) {
			assertEquals(NODES[slot], HallRoomCode.builtInNode(slot));
			for (int lock = 0; lock <= 1; lock++) {
				final String password = lock == 0 ? null : "组队口令";
				final HallInvite creator = HallInvite.createShort(slot == 0 ? "PUBLIC.EASYTIER.TOP" : NODES[slot],
						" 周五=夜 ", password);
				final String code = creator.roomCode();
				assertTrue(HallRoomCode.isCode(code));
				assertEquals(slot * 2 + lock, code.charAt(3) - '0');
				assertEquals(code, creator.displayId());
				assertEquals(code, creator.shareText());
				assertTrue(creator.hasRoomIdentity());
				assertTrue(creator.hallId().matches("[0123456789ABCDEFGHJKMNPQRSTVWXYZ]{10}"));
				assertEquals("周五=夜", creator.lobbyName());

				final HallInvite phone = HallInvite.fromRoomCode(code, null);
				final HallInvite otherPhone = HallInvite.fromRoomCode(code, "unusable local node setting");
				assertEquals(phone, otherPhone);
				assertEquals(NODES[slot], phone.node());
				assertEquals(lock == 1, phone.passwordRequired());
				assertEquals(creator.networkName(), phone.networkName());
				assertEquals(creator.networkSecret(password), phone.networkSecret(password));
				assertEquals(otherPhone.networkSecret(password), phone.networkSecret(password));
				assertFalse(phone.hasRoomIdentity());
				assertEquals("code-" + code, phone.hallId());
				assertEquals(phone.hallId(), otherPhone.hallId());
				assertEquals(code, phone.lobbyName());
				assertThrows(IllegalStateException.class, phone::encode);

				final HallInvite confirmed = phone.confirmRoom(creator.hallId(), creator.lobbyName());
				assertEquals(creator, confirmed);
				assertEquals(creator.encode(), confirmed.encode());
				final HallInvite restored = HallInvite.decode(confirmed.encode());
				assertTrue(restored.hasRoomIdentity());
				assertEquals(creator, restored);
				assertEquals(code, restored.shareText());
				assertEquals(creator.networkSecret(password), restored.networkSecret(password));
			}
		}
	}

	@Test
	void customCodesRequireAnActualNonPresetNode() throws Exception {
		for (final String code : new String[] { "1008", "9999" }) {
			for (final String preset : NODES) {
				assertProblem(Problem.NODE, () -> HallInvite.fromRoomCode(code, preset));
			}
			for (final String bad : new String[] { null, "", "  ", "bad host", "http://host", "tcp://host:70000",
					"PUBLIC.EASYTIER.TOP", "tcp://public.easytier.top.:011010/", "UDP://US01.225284.XYZ" }) {
				assertProblem(Problem.NODE, () -> HallInvite.fromRoomCode(code, bad));
			}
		}
		for (final String password : new String[] { "", "不同的密码" }) {
			final boolean locked = !password.isEmpty();
			final HallInvite creator = HallInvite.createShort("WSS://Relay.Example.com/Path", "Web relay", password);
			final String code = creator.shareText();
			assertEquals(locked ? '9' : '8', code.charAt(3));
			final HallInvite phone = HallInvite.fromRoomCode(code, "wss://relay.example.com/Path");
			final HallInvite otherPath = HallInvite.fromRoomCode(code, "wss://relay.example.com/path");
			assertEquals(creator.node(), phone.node());
			assertEquals(creator.networkName(), phone.networkName());
			assertEquals(creator.networkSecret(password), phone.networkSecret(password));
			assertNotEquals(creator.networkName(), otherPath.networkName());
			assertNotEquals(creator.networkSecret(password), otherPath.networkSecret(password));
			assertEquals(creator, HallInvite.decode(phone.confirmRoom(creator.hallId(), creator.lobbyName()).encode()));
		}
	}

	@Test
	void networkDerivationUsesNodeCodeAndOptionalPasswordButNotTheClaimedIdentity() throws Exception {
		final HallInvite phone = HallInvite.fromRoomCode("3819", "Relay.Example.com");
		final HallInvite first = phone.confirmRoom(ID, "一厅");
		final HallInvite second = HallInvite.fromRoomCode("3819", CUSTOM).confirmRoom("ABCDEFGHJK", "二厅");
		final String password = "upon a tide";
		assertFalse(phone.hasRoomIdentity());
		assertNotEquals(first, second);
		assertEquals("W3HALL2-25a248e031ed6a9c7781a063", first.networkName());
		assertEquals("2df63f460059eba5dd2f95efc56adf69b05d5e31fc1d5012c8aad3deb055a98f", first.networkSecret(password));
		assertEquals(first.networkName(), second.networkName());
		assertEquals(first.networkSecret(password), phone.networkSecret(password));
		assertEquals(first.networkSecret(password), second.networkSecret(password));
		assertNotEquals(first.networkSecret(password), phone.networkSecret(password + "!"));
		for (final HallInvite other : new HallInvite[] { HallInvite.fromRoomCode("3829", CUSTOM),
				HallInvite.fromRoomCode("3819", "relay2.example.com") }) {
			assertNotEquals(first.networkName(), other.networkName());
			assertNotEquals(first.networkSecret(password), other.networkSecret(password));
		}
		for (final String bad : new String[] { null, "", "x".repeat(HallInvite.MAX_PASSWORD + 1), "\ud800" }) {
			assertThrows(IllegalArgumentException.class, () -> phone.networkSecret(bad));
		}
		assertProblem(Problem.PASSWORD, () -> HallInvite.createShort(CUSTOM, "Hall", "x".repeat(HallInvite.MAX_PASSWORD + 1)));
		final HallInvite open = HallInvite.fromRoomCode("3818", CUSTOM);
		assertFalse(open.passwordRequired());
		assertEquals(open.networkSecret(null), open.networkSecret("ignored"));
		assertNotEquals(open.networkSecret(null), first.networkSecret(password));
	}

	@Test
	void confirmationRequiresACanonicalIdAndNameAndCannotRetargetAKnownHall() throws Exception {
		final HallInvite phone = HallInvite.fromRoomCode("1234", null);
		for (final String id : new String[] { null, "", phone.hallId(), "123456789", "12345678901", "12345-67890",
				"O123456789", "I123456789", "L123456789", "U123456789", "a123456789", "０123456789" }) {
			assertFalse(HallInvite.isStrictId(id));
			assertProblem(Problem.HALL_ID, () -> phone.confirmRoom(id, "Hall"));
		}
		for (final String name : new String[] { null, "", "  ", "\u3000", " Hall", "Hall ", "\nHall", "A\tB", "A\rB",
				"A\u2028B", "A\u2029B", "A\u007fB", "\ud800", "\udc00", "x".repeat(HallInvite.MAX_NAME + 1) }) {
			assertFalse(HallInvite.isRoomName(name));
			assertProblem(Problem.NAME, () -> phone.confirmRoom(ID, name));
		}
		assertTrue(HallInvite.isStrictId(ID));
		assertTrue(HallInvite.isRoomName("\ud840\udc00厅")); // a supplementary CJK character, not a lone surrogate
		final String name = "厅".repeat(HallInvite.MAX_NAME);
		final HallInvite known = phone.confirmRoom(ID, name);
		assertEquals(known, known.confirmRoom(ID, name));
		assertProblem(Problem.HALL_ID, () -> known.confirmRoom("ABCDEFGHJK", name));
		assertProblem(Problem.NAME, () -> known.confirmRoom(ID, "other"));
		assertEquals(phone.shareText(), known.displayId());
		assertEquals(phone.node(), known.node());
	}

	@Test
	void savedRecordsAreNotShareTextAndTheLegacyPastePathCannotRestoreThem() throws Exception {
		final String password = "not-in-local-record";
		final HallInvite creator = HallInvite.createShort(CUSTOM, "晚间=对局", password);
		final String record = creator.encode();
		assertTrue(record.startsWith("W3HALL2:"));
		final String body = new String(Base64.getUrlDecoder().decode(record.substring("W3HALL2:".length())),
				StandardCharsets.UTF_8);
		assertFalse(body.contains(password));
		assertFalse(body.contains(creator.networkSecret(password)));
		assertFalse(body.contains("key="));
		assertEquals(creator, HallInvite.decode(record));
		assertThrows(InvalidInviteException.class, () -> HallInvite.fromRoomCode(record, CUSTOM));
		assertThrows(InvalidInviteException.class, () -> HallInvite.decodeLegacy(record));
		assertThrows(InvalidInviteException.class, () -> HallInvite.decode(creator.shareText()));
		assertThrows(InvalidInviteException.class, () -> HallInvite.decode(body));
		assertThrows(InvalidInviteException.class, () -> HallInvite.decode(HallInvite.PREFIX + record.substring("W3HALL2:".length())));
		assertThrows(InvalidInviteException.class, () -> HallInvite.decodeLegacy(body + "v=1\n"));
	}

	@Test
	void storedV2RecordsMustBeCompleteCanonicalAndConsistentWithTheCode() throws Exception {
		final String body = "v=2\ncode=1231\nnode=" + NODES[0] + "\npw=1\nid=" + ID + "\nname=Night\n";
		final HallInvite read = HallInvite.decode(record(body));
		assertEquals("1231", read.shareText());
		assertTrue(read.passwordRequired());
		assertTrue(read.hasRoomIdentity());
		for (final String damaged : new String[] { body.replace("v=2", "v=1"), body.replace("1231", "0991"),
				body.replace("1231", "1233"), body.replace("1231", "1239"), body.replace(NODES[0], CUSTOM),
				body.replace(NODES[0], "PUBLIC.EASYTIER.TOP"), body.replace("pw=1", "pw=0"), body.replace("pw=1", "pw=01"),
				body.replace("pw=1\n", ""), body.replace("code=1231\n", ""), body.replace(ID, "code-1231"),
				body.replace(ID, "O123456789"), body.replace("Night", " Night"), body.replace("name=Night", "id=" + ID),
				body + "code=1231\n", body + "key=\n", body + "password=x\n" }) {
			assertThrows(InvalidInviteException.class, () -> HallInvite.decode(record(damaged)), damaged);
		}
		final byte[] malformed = body.getBytes(StandardCharsets.UTF_8);
		malformed[malformed.length - 2] = (byte) 0xff;
		assertThrows(InvalidInviteException.class, () -> HallInvite.decode("W3HALL2:" + base64(malformed)));
	}

	@Test
	void existingV1StorageStaysByteCompatibleAndInItsOwnNetworkDomain() throws Exception {
		// Records produced by the pre-short-code format, independent of today's encoder.
		final String base = "W3HALL1:dj0xCmlkPTAxMjM0NTY3ODkKbm9kZT10Y3A6Ly9yZWxheS5leGFtcGxlLmNvbToxMTAxMApuYW1lPUZyaWRheSBOaWdodApwdz0";
		final String lockedRecord = base + "xCg";
		final String openRecord = base + "wCmtleT0wMTIzNDU2Nzg5YWJjZGVmMDEyMzQ1Njc4OWFiY2RlZgo";
		final HallInvite open = HallInvite.decode(openRecord);
		assertFalse(open.passwordRequired());
		assertEquals("0123456789abcdef0123456789abcdef", open.networkSecret(null));
		final HallInvite locked = HallInvite.decode(lockedRecord);
		assertTrue(locked.passwordRequired());
		assertEquals("3d167af449c6bdec40067764c3ef3ac53c67694d376b6a152b2d0a6180f6b764", locked.networkSecret("upon a tide"));
		for (final String saved : new String[] { openRecord, lockedRecord }) {
			final HallInvite invite = HallInvite.decodeLegacy(saved);
			assertNull(invite.roomCode());
			assertTrue(invite.hasRoomIdentity());
			assertEquals(ID, invite.hallId());
			assertEquals("01234-56789", invite.displayId());
			assertEquals("Friday Night", invite.lobbyName());
			assertEquals(CUSTOM, invite.node());
			assertEquals("W3HALL-" + ID, invite.networkName());
			assertEquals(saved, invite.encode());
			assertEquals(saved, invite.shareText());
		}
		final HallInvite v2 = HallInvite.fromRoomCode("3819", CUSTOM).confirmRoom(ID, locked.lobbyName());
		assertNotEquals(locked, v2);
		assertNotEquals(locked.networkName(), v2.networkName());
		assertNotEquals(locked.networkSecret("upon a tide"), v2.networkSecret("upon a tide"));
	}

	private static void assertProblem(final Problem expected, final Executable action) {
		assertEquals(expected, assertThrows(InvalidInviteException.class, action).problem());
	}

	private static String record(final String payload) {
		return "W3HALL2:" + base64(payload.getBytes(StandardCharsets.UTF_8));
	}

	private static String base64(final byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
