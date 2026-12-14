package com.etheller.warsmash.compat;

/**
 * One family of the natives a map platform adds: the names it answers, and the calls it registers. A family is
 * registered whole or not at all, so that a profile can leave one out for a map that is known not to use it.
 *
 * <p>
 * A family is stateless between map loads: {@link #register(CompatContext)} is called once per load of a map's script
 * and keeps whatever it remembers for that load only.
 */
public interface NativeFamily {
	/** The id a map profile names this family by. */
	String id();

	/** Whether a native of this name belongs to this family, so that a map's script may declare it. */
	boolean provides(String name);

	/** Registers this family's natives, and starts it over for the load that is registering it. */
	void register(CompatContext context);
}
