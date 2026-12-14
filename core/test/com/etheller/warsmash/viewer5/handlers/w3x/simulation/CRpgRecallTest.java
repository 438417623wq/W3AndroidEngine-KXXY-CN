package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.GameDataConstants;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrder;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.region.CRegionManager;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CPlayerSlotState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderController;

class CRpgRecallTest {
	static class Hero extends CUnit {
		boolean hidden, paused, stunned;
		int stops;
		private Hero() { super(0,0,0,0,0,null,0,0,0,0,0,0,0,0,null); }
		@Override public boolean isHero() { return true; }
		@Override public boolean isMovementDisabled() { return false; }
		@Override public boolean isHidden() { return hidden; }
		@Override public boolean isPaused() { return paused; }
		@Override public boolean isStunnedBySpell() { return stunned; }
		@Override public CBehavior getCurrentBehavior() { return null; }
		@Override public void order(CSimulation game, COrder order, boolean queue) {
			assertNull(order); assertFalse(queue); stops++;
		}
	}
	static class Fixture {
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		final Hero hero = TestObjects.allocate(Hero.class);
		final PathingGrid grid;
		final List<CPlayer> players = new ArrayList<>();
		final List<CUnit> units = new ArrayList<>();
		Fixture() throws Exception {
			final var wpm = new War3MapWpm(null);
			wpm.getSize()[0] = 64; wpm.getSize()[1] = 64;
			wpm.setPathing(new short[4096]); grid = new PathingGrid(wpm, new float[] {0, 0});
			TestObjects.set(game, "gameData", GameDataConstants.current());
			for (int i = 0; i < WarsmashConstants.MAX_PLAYERS; i++) {
				final CPlayer p = TestObjects.allocate(CPlayer.class);
				TestObjects.set(p, "mapControl", i == 0 ? CMapControl.USER : CMapControl.COMPUTER);
				TestObjects.set(p, "slotState", CPlayerSlotState.PLAYING);
				TestObjects.set(p, "startLocation", new float[] {128, 128}); players.add(p);
			}
			TestObjects.set(game, "players", players);
			TestObjects.set(game, "pathingGrid", grid);
			TestObjects.set(game, "worldCollision", new CWorldCollision(new Rectangle(0,0,2048,2048),64));
			TestObjects.set(game, "regionManager", new CRegionManager(new Rectangle(0,0,2048,2048),grid));
			TestObjects.set(game, "simulationRenderController", Proxy.newProxyInstance(getClass().getClassLoader(),
					new Class<?>[] {SimulationRenderController.class}, (p,m,a) -> null));
			TestObjects.set(game, "handleIdToUnit", new HashMap<>(Map.of(101, hero)));
			TestObjects.set(game, "units", units);
			TestObjects.set(hero, "handleId", 101); TestObjects.set(hero, "playerIndex", 0);
			TestObjects.set(hero, "life", 100f);
			final CUnitType type = TestObjects.allocate(CUnitType.class);
			TestObjects.set(type, "movementType", MovementType.FOOT); TestObjects.set(type,"collisionSize",16f);
			TestObjects.set(hero, "unitType", type);
			TestObjects.set(hero, "placement", new CUnitPlacementState());
			TestObjects.set(hero, "movement", new CUnitMovementState());
			TestObjects.set(hero, "containingRegions", new HashSet<>());
			TestObjects.set(hero, "priorContainingRegions", new HashSet<>());
			TestObjects.set(hero, "classifications", EnumSet.noneOf(CUnitClassification.class));
			hero.setX(1500); hero.setY(1500); units.add(hero);
		}
		void recall(float x, float y) { new CPlayerUnitOrderExecutor(game, 0).cheat(CRpgRecall.command(hero,new float[] {x,y})); }
	}

	@Test void teleportsAndStopsThroughTheCommandExecutor() throws Exception {
		final var f = new Fixture(); f.recall(128,128);
		assertEquals(128,f.hero.getX()); assertEquals(128,f.hero.getY()); assertEquals(1,f.hero.stops);
	}
	@Test void refusesOtherPlayersDeadHiddenStunnedAndMultiplayer() throws Exception {
		final var f = new Fixture();
		TestObjects.set(f.hero,"playerIndex",1); f.recall(128,128);
		TestObjects.set(f.hero,"playerIndex",0); TestObjects.set(f.hero,"life",0f); f.recall(128,128);
		TestObjects.set(f.hero,"life",100f); f.hero.hidden=true; f.recall(128,128);
		f.hero.hidden=false; f.hero.stunned=true; f.recall(128,128);
		f.hero.stunned=false; f.hero.paused=true; f.recall(128,128);
		f.hero.paused=false; TestObjects.set(f.players.get(1),"mapControl",CMapControl.USER); f.recall(128,128);
		assertEquals(1500,f.hero.getX()); assertEquals(0,f.hero.stops);
	}
	@Test void rejectsInvalidCoordinatesAndMalformedCommands() throws Exception {
		final var f = new Fixture();
		f.recall(Float.NaN,128); f.recall(Float.POSITIVE_INFINITY,128); f.recall(-100,128);
		assertTrue(CRpgRecall.accept(f.game,0,CRpgRecall.PREFIX + "oops"));
		assertFalse(CRpgRecall.accept(f.game,0,"greedisgood"));
		assertEquals(0,f.hero.stops);
	}
	@Test void findsFreeTerrainAndRefusesFullyBlockedMap() throws Exception {
		final var f = new Fixture();
		f.grid.setCellPathing(f.grid.getCellX(128),f.grid.getCellY(128),PathingGrid.PathingFlags.UNWALKABLE);
		f.recall(128,128);
		assertEquals(1,f.hero.stops);
		assertTrue(f.grid.isPathable(f.hero.getX(),f.hero.getY(),MovementType.FOOT,16));
		for (int y=0;y<64;y++) for(int x=0;x<64;x++) f.grid.setCellPathing(x,y,PathingGrid.PathingFlags.UNWALKABLE);
		f.recall(800,800); assertEquals(1,f.hero.stops);
	}
	@Test void automaticRecallChoosesOwnNearestTownHallAndFallsBackToStart() throws Exception {
		final var f = new Fixture(); assertArrayEquals(new float[] {128,128},CRpgRecall.automaticPoint(f.game,0));
		for (int i=0;i<3;i++) {
			final Hero base = TestObjects.allocate(Hero.class);
			TestObjects.set(base,"life",100f); TestObjects.set(base,"playerIndex",i==0?1:0);
			TestObjects.set(base,"classifications",EnumSet.of(CUnitClassification.TOWNHALL));
			base.setX(i==0?128:i==1?300:1000); base.setY(128); f.units.add(base);
		}
		assertArrayEquals(new float[] {300,128},CRpgRecall.automaticPoint(f.game,0));
		TestObjects.set(f.units.get(2),"life",0f);
		assertArrayEquals(new float[] {1000,128},CRpgRecall.automaticPoint(f.game,0));
	}
}
