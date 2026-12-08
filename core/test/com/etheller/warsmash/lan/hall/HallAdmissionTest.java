package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class HallAdmissionTest {
	private static final String HOST = "10.126.126.7";
	private static final String GUEST = "10.126.126.8";
	private static final String OTHER = "10.126.126.9";

	private static HallRoomPresence.Claim claim(final HallInvite invite, final String address) {
		return new HallRoomPresence.Claim(address, invite.hallId(), invite.lobbyName());
	}

	@Test
	void onlyTheDigitsTravelBetweenInstallationsAndAMemberCanInviteTheNextPlayer() throws Exception {
		for (final String password : new String[] { "", "密语" }) {
			final HallInvite host = HallInvite.createShort(HallRoomCode.builtInNode(1), "周五联机", password);
			final HallAdmission creator = new HallAdmission(host);
			assertEquals(HallAdmission.Result.CHECKING, creator.observe(List.of(), 0));
			assertEquals(HallAdmission.Result.READY, creator.observe(List.of(), 5000));
			final String shared = creator.invite().shareText();
			assertTrue(shared.matches("[1-9][0-9]{3}"));

			final HallInvite decoded = HallInvite.fromRoomCode(shared, null);
			assertEquals(host.node(), decoded.node());
			assertEquals(host.networkName(), decoded.networkName());
			assertEquals(host.networkSecret(password), decoded.networkSecret(password));
			assertFalse(decoded.hasRoomIdentity());
			final HallAdmission guest = new HallAdmission(decoded);
			final List<HallRoomPresence.Claim> hosts = List.of(claim(host, HOST));
			final HallMember self = new HallMember("B", GUEST, true, true, 0);
			final HallMember a = new HallMember("A", HOST, false, true, 8);
			final HallMember unknown = new HallMember("other", OTHER, false, true, 9);
			final List<HallMember> routes = List.of(self, a, unknown);
			assertEquals(HallAdmission.Result.SEARCHING, guest.observe(hosts, 0));
			assertEquals(List.of(self), guest.members(routes, hosts));
			assertEquals(HallAdmission.Result.READY, guest.observe(hosts, 2500));
			assertEquals(List.of(self, a), guest.members(routes, hosts));
			assertEquals(host.hallId(), guest.invite().hallId());
			assertEquals(host.lobbyName(), guest.invite().lobbyName());

			// A has left. B can restore its own record, then C can join B with the same four digits.
			final HallAdmission restored = new HallAdmission(HallInvite.decode(guest.invite().encode()));
			assertEquals(HallAdmission.Result.CHECKING, restored.observe(List.of(), 0));
			assertEquals(HallAdmission.Result.READY, restored.observe(List.of(), 5000));
			assertEquals(shared, restored.invite().shareText());
			final HallAdmission third = new HallAdmission(HallInvite.fromRoomCode(restored.invite().shareText(), null));
			final List<HallRoomPresence.Claim> guests = List.of(claim(restored.invite(), GUEST));
			assertEquals(HallAdmission.Result.SEARCHING, third.observe(guests, 0));
			assertEquals(HallAdmission.Result.READY, third.observe(guests, 2500));
			assertEquals(host.hallId(), third.invite().hallId());
		}
	}

	@Test
	void anUnusedCodeOrWrongPasswordDoesNotTurnAnEmptyTunnelIntoARoom() throws Exception {
		final HallInvite guest = HallInvite.fromRoomCode("7341", null);
		assertNotEquals(guest.networkSecret("right"), guest.networkSecret("wrong"));
		final HallAdmission admission = new HallAdmission(guest);
		assertEquals(HallAdmission.Result.SEARCHING, admission.observe(List.of(), 1000));
		assertEquals(HallAdmission.Result.NOT_FOUND, admission.observe(List.of(), 27000));
		assertFalse(admission.ready());
		assertFalse(admission.invite().hasRoomIdentity());
	}

	@Test
	void differentLiveIdentitiesAreRejectedEvenIfTheirTitlesMatch() throws Exception {
		final HallInvite pending = HallInvite.fromRoomCode("3498", "custom.example:11010");
		final HallInvite first = pending.confirmRoom("0123456789", "同名大厅");
		final HallInvite second = pending.confirmRoom("123456789A", "同名大厅");
		final List<HallRoomPresence.Claim> conflict = List.of(claim(first, HOST), claim(second, OTHER));
		assertEquals(HallAdmission.Result.CONFLICT, new HallAdmission(pending).observe(conflict, 0));
		assertEquals(HallAdmission.Result.CONFLICT, new HallAdmission(second).observe(List.of(claim(first, HOST)), 0));
		final HallAdmission current = new HallAdmission(first);
		assertEquals(HallAdmission.Result.READY, current.observe(List.of(claim(first, GUEST)), 0));
		assertEquals(HallAdmission.Result.CONFLICT, current.observe(conflict, 1000));
		assertFalse(current.ready());
	}

	@Test
	void aDepartedClaimAndADetachedTunnelDoNotConfirmTheNextObservation() throws Exception {
		final HallInvite pending = HallInvite.fromRoomCode("7340", null);
		final List<HallRoomPresence.Claim> one = List.of(claim(pending.confirmRoom("123456789A", "A"), HOST));
		final HallAdmission guest = new HallAdmission(pending);
		assertEquals(HallAdmission.Result.SEARCHING, guest.observe(one, 0));
		assertEquals(HallAdmission.Result.SEARCHING, guest.observe(List.of(), 3000));
		assertEquals(HallAdmission.Result.SEARCHING, guest.observe(one, 4000));
		guest.disconnected();
		assertEquals(HallAdmission.Result.SEARCHING, guest.observe(one, 35000));
		assertEquals(HallAdmission.Result.READY, guest.observe(one, 38000));
	}
}
