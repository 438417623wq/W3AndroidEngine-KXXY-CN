package com.etheller.warsmash.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;

import org.junit.Test;

import com.etheller.warsmash.android.HallPage.RoomActions;
import com.etheller.warsmash.lan.hall.HallInvite;
import com.etheller.warsmash.lan.hall.HallRoomCode;
import com.etheller.warsmash.lan.hall.HallState;
import com.etheller.warsmash.lan.hall.HallStatus;

public class HallPageTest {
	private static final String CUSTOM = "tcp://relay.example:11010";

	@Test
	public void shortCodesUseTheEncodedNodeOrTheExplicitCustomAddress() throws Exception {
		final HallInvite builtIn = RoomActions.decode("1232", null);
		assertEquals(HallRoomCode.builtInNode(1), builtIn.node());
		assertFalse(builtIn.hasRoomIdentity());
		assertEquals(CUSTOM, RoomActions.decode("1238", CUSTOM).node());
		assertThrows(HallInvite.InvalidInviteException.class, () -> RoomActions.decode("1238", null));
		assertThrows(HallInvite.InvalidInviteException.class, () -> RoomActions.decode("１２３２", CUSTOM));
	}

	@Test
	public void pasteAcceptsBothLegacyFormsButNotEvenAValidLocalRoomRecord() throws Exception {
		final HallInvite old = HallInvite.create(CUSTOM, "Old hall", "");
		final String encoded = old.encode();
		final String readable = new String(Base64.getUrlDecoder().decode(encoded.substring(HallInvite.PREFIX.length())),
				StandardCharsets.UTF_8);
		assertEquals(old, RoomActions.decode(encoded, null));
		assertEquals(old, RoomActions.decode(readable, null));
		final HallInvite known = RoomActions.decode("1232", null).confirmRoom("0123456789", "Private name");
		assertEquals(known, HallInvite.decode(known.encode()));
		assertThrows(HallInvite.InvalidInviteException.class, () -> RoomActions.decode(known.encode(), CUSTOM));
	}

	@Test
	public void roomActionsFollowConfirmationDisconnectAndRecovery() throws Exception {
		final HallInvite pending = RoomActions.decode("1232", null);
		final HallInvite known = pending.confirmRoom("0123456789", "Hall");
		final String code = known.displayId();
		assertFalse(RoomActions.canEnterLan(state(HallStatus.ONLINE, pending)));
		assertNull(RoomActions.forwardable(state(HallStatus.ONLINE, pending), code));
		for (final HallStatus status : new HallStatus[] { HallStatus.CONNECTING, HallStatus.ONLINE,
				HallStatus.RECONNECTING, HallStatus.FAILED, HallStatus.ONLINE }) {
			final HallState state = state(status, known);
			assertEquals(status == HallStatus.ONLINE, RoomActions.canEnterLan(state));
			assertEquals(status == HallStatus.ONLINE ? code : null, RoomActions.forwardable(state, code));
			assertNull(RoomActions.forwardable(state, null));
			assertNull(RoomActions.forwardable(state, known.encode()));
			assertNull(RoomActions.forwardable(state, "5678"));
		}
		assertFalse(RoomActions.canEnterLan(HallState.IDLE));
		assertNull(RoomActions.forwardable(HallState.IDLE, code));
	}

	@Test
	public void legacyHallStillForwardsTheWholeInvitationWithoutANewAdmissionGate() throws Exception {
		final HallInvite old = HallInvite.create(CUSTOM, "Old hall", "password");
		final HallState oldState = state(HallStatus.CONNECTING, old);
		assertTrue(RoomActions.canEnterLan(oldState));
		assertEquals(old.encode(), RoomActions.forwardable(oldState, old.encode()));
		assertNull(RoomActions.forwardable(oldState, null));
	}

	private static HallState state(final HallStatus status, final HallInvite invite) {
		return new HallState(status, invite, "", "", Collections.emptyList(), null);
	}
}
