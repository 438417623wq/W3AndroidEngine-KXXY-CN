package com.etheller.warsmash.lan.hall;

/** Where a hall connection stands, as the pages show it. */
public enum HallStatus {
	/** Not in a hall. */
	IDLE,
	/** The virtual network is being made: the tunnel starts and asks the network for an address. */
	CONNECTING,
	/** The phone is on the hall's virtual network and has an address in it. */
	ONLINE,
	/** The node or the network went away; the tunnel is being made again. */
	RECONNECTING,
	/** The tunnel could not be made; the hall stays until the player leaves or tries again. */
	FAILED
}
