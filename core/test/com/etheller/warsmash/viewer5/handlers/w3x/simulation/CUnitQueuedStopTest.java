package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorStop;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrderNoTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderExecutor;

class CUnitQueuedStopTest {
	static final class TestSimulation extends CSimulation {
		CUnit unit;

		TestSimulation() {
			super(null, 0, 0, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
					null);
		}

		@Override
		public CUnit getUnit(final int handleId) {
			return this.unit;
		}
	}

	static final class TestUnit extends CUnit {
		COrderNoTarget eventOrder;

		TestUnit() {
			super(0, 0, 0f, 0f, 0f, null, 0f, 0f, 0, 0f, 0, 0, 0, 0, null);
		}

		@Override
		public void fireOrderEvents(final CSimulation game, final COrderNoTarget order) {
			this.eventOrder = order;
		}
	}

	@ParameterizedTest
	@ValueSource(ints = { OrderIds.stop, OrderIds.holdposition })
	void queuedImmediateOrderWaitsForCurrentBehaviorAndReturnsToDefault(final int orderId) {
		final TestSimulation game = TestObjects.allocate(TestSimulation.class);
		final TestUnit unit = TestObjects.allocate(TestUnit.class);
		final CUnitOrderState orders = new CUnitOrderState();
		TestObjects.set(unit, "life", 100f);
		TestObjects.set(unit, "orders", orders);
		TestObjects.set(unit, "aggro", new CUnitAggroState());
		TestObjects.set(unit, "stateNotifier", new CUnitStateListener.CUnitStateNotifier());
		game.unit = unit;
		final CBehavior moving = behavior();
		final CBehaviorStop idle = new CBehaviorStop(unit);
		unit.stopBehavior = idle;
		orders.currentBehavior = moving;
		orders.defaultBehavior = idle;
		// A preceding order must stay ahead of the queued stop marker.
		final COrderNoTarget preceding = new COrderNoTarget(0, 0, OrderIds.move, true);
		orders.orderQueue.add(preceding);
		orders.lastStartedOrder = preceding;

		new CPlayerUnitOrderExecutor(game, 0).issueImmediateOrder(1, 0, orderId, true);

		assertSame(moving, orders.currentBehavior);
		assertEquals(2, orders.orderQueue.size());
		assertSame(preceding, orders.orderQueue.remove());
		assertNull(orders.orderQueue.peek());
		if (orderId == OrderIds.stop) {
			assertEquals(OrderIds.stop, unit.eventOrder.getOrderId());
		}
		// Completing the preceding behavior consumes the null marker and returns to idle.
		assertSame(idle, unit.pollNextOrderBehavior(game));
		assertTrue(orders.orderQueue.isEmpty());
		assertNull(orders.lastStartedOrder);
	}

	private static CBehavior behavior() {
		return (CBehavior) Proxy.newProxyInstance(CBehavior.class.getClassLoader(), new Class<?>[] { CBehavior.class },
				(proxy, method, args) -> method.getName().equals("interruptable") ? true : null);
	}
}
