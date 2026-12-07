package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * Turns the lean of the Hero Arena stick into the hero's ordinary orders: a move order towards a point a short way
 * ahead of the hero in the direction of the lean, given again only when that direction has turned noticeably or the
 * last order has aged, and a stop order when the stick comes back to the middle or lets go. While the hero carries out
 * a spell or an item the player picked with the other finger, also on its way into range, the stick leaves that order
 * alone: it gives no new move order unless it turns clearly away, and no stop when it lets go, so the spell is cast and
 * the stick takes the hero back once the order ends. Nothing here reads or changes the game; the orders go where the
 * player's own orders go, so a network game and a replay get the same ones.
 */
final class HeroStick {
	/** How far ahead of the hero the move order points, in world units. */
	static final float LOOKAHEAD = 360f;
	/** The turn of the direction that gives a new order, in degrees. */
	static final float TURN_DEGREES = 15f;
	/** The shortest time between two orders, however the direction turns. */
	static final long MIN_GAP_MS = 120;
	/** The age at which the order is given again whatever the direction. */
	static final long REISSUE_MS = 280;
	/** The turn of the direction that takes the hero away from an order given otherwise, in degrees. */
	static final float BUSY_TURN_DEGREES = 60f;

	/** Where the orders go. */
	interface Orders {
		void move(float x, float y);

		void stop();

		/** Whether the hero casts a spell or uses an item now, or walks into range for one. */
		default boolean busy() {
			return false;
		}

		/** The stick let go while the hero was busy: it got no stop, so the other order goes on. */
		default void letGoWhileBusy() {
		}
	}

	private final Orders orders;
	private boolean moving;
	private float lastX;
	private float lastY;
	private long lastMs;

	HeroStick(final Orders orders) {
		this.orders = orders;
	}

	boolean isMoving() {
		return this.moving;
	}

	/**
	 * @param dirX the direction of the lean on the ground, any length; both 0 for no lean
	 */
	void update(final long nowMs, final float dirX, final float dirY, final float heroX, final float heroY) {
		final float length = (float) Math.sqrt((dirX * dirX) + (dirY * dirY));
		if (length <= 0f) {
			release();
			return;
		}
		final float x = dirX / length;
		final float y = dirY / length;
		if (this.moving) {
			final float cos = (x * this.lastX) + (y * this.lastY);
			final long age = nowMs - this.lastMs;
			if (age < MIN_GAP_MS) {
				return;
			}
			if (this.orders.busy()) {
				if (cos >= (float) Math.cos(Math.toRadians(BUSY_TURN_DEGREES))) {
					return;
				}
			}
			else if ((cos >= (float) Math.cos(Math.toRadians(TURN_DEGREES))) && (age < REISSUE_MS)) {
				return;
			}
		}
		this.moving = true;
		this.lastX = x;
		this.lastY = y;
		this.lastMs = nowMs;
		this.orders.move(heroX + (x * LOOKAHEAD), heroY + (y * LOOKAHEAD));
	}

	/** The finger let go or came back to the middle: the hero stops, if the stick had it moving and nothing else. */
	void release() {
		if (this.moving) {
			this.moving = false;
			if (!this.orders.busy()) {
				this.orders.stop();
			}
			else {
				this.orders.letGoWhileBusy();
			}
		}
	}
}
