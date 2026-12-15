package com.etheller.warsmash.lan.hall;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A four-digit code finds a virtual network; a live member identifies the actual hall on it. */
public final class HallAdmission {
	public enum Result {
		CHECKING, SEARCHING, READY, CONFLICT, NOT_FOUND
	}

	private static final long CHECK_MS = 4000;
	private static final long SETTLE_MS = 2000;
	private static final long SEARCH_MS = 25000;

	private HallInvite invite;
	private long start = -1;
	private HallRoomPresence.Claim candidate;
	private long candidateSince;
	private boolean ready;

	public HallAdmission(final HallInvite invite) {
		this.invite = invite;
	}

	public HallInvite invite() {
		return this.invite;
	}

	public boolean ready() {
		return this.ready;
	}

	/** A lost interface must not contribute elapsed time or peers to the next observation. */
	public void disconnected() {
		this.start = -1;
		this.candidate = null;
		this.ready = false;
	}

	/** Only called with fresh announcements from current peers of an attached tunnel. */
	public Result observe(final List<HallRoomPresence.Claim> claims, final long nowMs) {
		if (this.start < 0) {
			this.start = nowMs;
		}
		HallRoomPresence.Claim first = null;
		for (final HallRoomPresence.Claim claim : claims) {
			if ((first != null && (!first.hallId.equals(claim.hallId) || !first.name.equals(claim.name)))
					|| (this.invite.hasRoomIdentity() && (!this.invite.hallId().equals(claim.hallId)
							|| !this.invite.lobbyName().equals(claim.name)))) {
				this.ready = false;
				return Result.CONFLICT;
			}
			first = claim;
		}
		if (this.invite.hasRoomIdentity()) {
			// Let an existing hall advertise before a new creator claims its number.
			this.ready = this.ready || first != null || nowMs - this.start >= CHECK_MS;
			return this.ready ? Result.READY : Result.CHECKING;
		}
		if (first == null) {
			this.candidate = null;
		}
		else if (this.candidate == null || !first.hallId.equals(this.candidate.hallId)
				|| !first.name.equals(this.candidate.name)) {
			this.candidate = first;
			this.candidateSince = nowMs;
		}
		else if (nowMs - this.candidateSince >= SETTLE_MS) {
			try {
				this.invite = this.invite.confirmRoom(first.hallId, first.name);
				this.ready = true;
				return Result.READY;
			}
			catch (final HallInvite.InvalidInviteException ignored) {
				// A malformed identity is not an invitation.
				this.candidate = null;
			}
		}
		return nowMs - this.start >= SEARCH_MS ? Result.NOT_FOUND : Result.SEARCHING;
	}

	/** Only confirmed members are handed to the game's directed LAN search. */
	public List<HallMember> members(final List<HallMember> routes, final List<HallRoomPresence.Claim> claims) {
		final Set<String> allowed = new HashSet<>();
		if (this.ready) {
			for (final HallRoomPresence.Claim claim : claims) {
				if (this.invite.hallId().equals(claim.hallId) && this.invite.lobbyName().equals(claim.name)) {
					allowed.add(claim.address);
				}
			}
		}
		final List<HallMember> members = new ArrayList<>();
		for (final HallMember member : routes) {
			if (member.self() || allowed.contains(member.address())) {
				members.add(member);
			}
		}
		return members;
	}
}
