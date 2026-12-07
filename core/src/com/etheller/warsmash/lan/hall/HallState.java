package com.etheller.warsmash.lan.hall;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A hall as the pages draw it: the status, the invitation, this phone's place in it and who else is there. */
public final class HallState {
	public static final HallState IDLE = new HallState(HallStatus.IDLE, null, "", "", Collections.emptyList(), null);

	private final HallStatus status;
	private final HallInvite invite;
	private final String selfName;
	private final String selfAddress;
	private final List<HallMember> members;
	private final String note;

	public HallState(final HallStatus status, final HallInvite invite, final String selfName,
			final String selfAddress, final List<HallMember> members, final String note) {
		this.status = status;
		this.invite = invite;
		this.selfName = selfName;
		this.selfAddress = selfAddress;
		this.members = Collections.unmodifiableList(new ArrayList<>(members));
		this.note = note;
	}

	public HallStatus status() {
		return this.status;
	}

	/** The hall this phone is in, or null when it is in none. */
	public HallInvite invite() {
		return this.invite;
	}

	public String selfName() {
		return this.selfName;
	}

	/** This phone's address inside the hall, or an empty string while it has none. */
	public String selfAddress() {
		return this.selfAddress;
	}

	/** Everyone on the virtual network, this phone among them. */
	public List<HallMember> members() {
		return this.members;
	}

	/** A line about the last problem or the waiting state, or null. */
	public String note() {
		return this.note;
	}

	public boolean active() {
		return (this.status != HallStatus.IDLE) && (this.invite != null);
	}

	public HallState withNote(final String message) {
		return new HallState(this.status, this.invite, this.selfName, this.selfAddress, this.members, message);
	}

	public HallState withStatus(final HallStatus next) {
		return new HallState(next, this.invite, this.selfName, this.selfAddress, this.members, this.note);
	}
}
