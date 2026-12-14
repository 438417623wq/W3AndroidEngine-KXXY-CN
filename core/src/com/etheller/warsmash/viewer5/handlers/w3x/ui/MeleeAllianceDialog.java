package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.datamodel.AnchorDefinition;
import com.etheller.warsmash.parsers.fdf.datamodel.FramePoint;
import com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame;
import com.etheller.warsmash.parsers.fdf.frames.BackdropFrame;
import com.etheller.warsmash.parsers.fdf.frames.CheckBoxFrame;
import com.etheller.warsmash.parsers.fdf.frames.GlueTextButtonFrame;
import com.etheller.warsmash.parsers.fdf.frames.SetPoint;
import com.etheller.warsmash.parsers.fdf.frames.SimpleFrame;
import com.etheller.warsmash.parsers.fdf.frames.StringFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CPlayerSlotState;

/**
 * The Allies dialog (F11) of the original game: one row for each other player in the game, with its Ally, Vision and
 * Units boxes and the gold and lumber to send. Changes take effect only on Accept.
 */
public class MeleeAllianceDialog {
	private static final CAllianceType[] ALLY_TYPES = { CAllianceType.PASSIVE, CAllianceType.HELP_REQUEST,
			CAllianceType.HELP_RESPONSE, CAllianceType.SHARED_XP, CAllianceType.SHARED_SPELLS };
	private static final float FIRST_ROW_LEFT = 0.024f;
	private static final float FIRST_ROW_TOP = -0.0745f;
	private static final float ROW_HEIGHT = 0.024f;
	private static final long AVAILABLE_RECHECK_NANOS = 250_000_000L;

	private final GameUI rootFrame;
	private final Viewport uiViewport;
	private final CSimulation simulation;
	private final CPlayer localPlayer;
	private final CPlayerUnitOrderListener commandListener;
	private final SimpleFrame container;
	private final UIFrame dialog;
	private final List<Row> rows = new ArrayList<>();
	private final CheckBoxFrame alliedVictory;
	/**
	 * Campaign missions are scripted, so their alliances are not the player's to change: the button stays grey and
	 * F11 does nothing. 1.29 does this in every single player game; Custom Game keeps the dialog (owner's choice).
	 */
	private final boolean campaign;
	private java.util.function.Consumer<Runnable> simulationHold = Runnable::run;
	/** Runs the action when no step runs and says whether it did; for the look at the slots, which can wait. */
	private java.util.function.Predicate<Runnable> availabilityHold = action -> {
		action.run();
		return true;
	};
	private java.util.function.BooleanSupplier simulationThreaded = () -> false;
	private boolean availableShown;
	private long availableCheckedAt;

	public MeleeAllianceDialog(final GameUI rootFrame, final Viewport uiViewport, final CSimulation simulation,
			final CPlayer localPlayer, final boolean campaignGame, final CPlayerUnitOrderListener commandListener) {
		this.campaign = campaignGame;
		this.commandListener = commandListener;
		this.rootFrame = rootFrame;
		this.uiViewport = uiViewport;
		this.simulation = simulation;
		this.localPlayer = localPlayer;
		this.container = (SimpleFrame) rootFrame.createSimpleFrame("SmashAllianceDialog", rootFrame, 0);
		this.container.addAnchor(new AnchorDefinition(FramePoint.CENTER, 0, 0));
		this.dialog = rootFrame.createFrame("AllianceDialog", this.container, 0, 0);
		this.dialog.addSetPoint(new SetPoint(FramePoint.CENTER, this.container, FramePoint.CENTER, 0, 0));
		this.container.add(this.dialog);
		this.container.setWidth(this.dialog.getAssignedWidth());
		this.container.setHeight(this.dialog.getAssignedHeight());

		for (int playerIndex = 0; playerIndex < (this.simulation.getGameData().getMaxPlayers() - 4); playerIndex++) {
			final CPlayer other = simulation.getPlayer(playerIndex);
			if ((playerIndex == localPlayer.getId()) || (other.getSlotState() != CPlayerSlotState.PLAYING)) {
				continue;
			}
			this.rows.add(new Row(other));
		}

		final GlueTextButtonFrame acceptButton = (GlueTextButtonFrame) rootFrame
				.getFrameByName("AllianceAcceptButton", 0);
		acceptButton.setOnClick(() -> {
			apply();
			setVisible(false);
		});
		final GlueTextButtonFrame cancelButton = (GlueTextButtonFrame) rootFrame
				.getFrameByName("AllianceCancelButton", 0);
		cancelButton.setOnClick(() -> setVisible(false));
		// Melee victory (Blizzard.j MeleeCheckForVictors) reads this as the player's allied victory state.
		this.alliedVictory = (CheckBoxFrame) rootFrame.getFrameByName("AlliedVictoryCheckBox", 0);
		// Every other player's row fits in the dialog, and the bar has no place set in the FDF.
		final UIFrame scrollBar = rootFrame.getFrameByName("AllianceDialogScrollBar", 0);
		if (scrollBar != null) {
			scrollBar.setVisible(false);
		}
		this.container.setVisible(false);
	}

	public UIFrame getFrame() {
		return this.container;
	}

	public boolean isVisible() {
		return this.container.isVisible();
	}

	public boolean contains(final float uiX, final float uiY) {
		return isVisible() && ((AbstractRenderableFrame) this.dialog).getRenderBounds().contains(uiX, uiY);
	}

	/**
	 * The original greys the Allies button out when the local player has nobody to deal with, for instance alone on the
	 * map.
	 */
	public boolean isAvailable() {
		if (!this.simulationThreaded.getAsBoolean()) {
			return computeAvailable();
		}
		// Asked every frame; the players' slots change rarely, so the simulation is looked at only now and then, and
		// only between two steps: a frame that finds one running asks again on the next.
		final long now = System.nanoTime();
		if ((now - this.availableCheckedAt) >= AVAILABLE_RECHECK_NANOS) {
			if (this.availabilityHold.test(() -> this.availableShown = computeAvailable())) {
				this.availableCheckedAt = now;
			}
		}
		return this.availableShown;
	}

	/** How the look at the slots is made: between two steps only, saying whether the action ran. */
	public void setAvailabilityHold(final java.util.function.Predicate<Runnable> hold) {
		this.availabilityHold = hold;
	}

	/**
	 * Reads of the simulation from the render thread (the dialog's own state is the render side's) go through this
	 * hold; the default runs them at once, with the simulation on the render thread.
	 */
	public void setSimulationHold(final java.util.function.Consumer<Runnable> hold,
			final java.util.function.BooleanSupplier threaded) {
		this.simulationHold = hold;
		this.simulationThreaded = threaded;
	}

	private boolean computeAvailable() {
		if (this.campaign || (this.localPlayer.getSlotState() != CPlayerSlotState.PLAYING)
				|| this.localPlayer.isObserver()) {
			return false;
		}
		for (final Row row : this.rows) {
			if (row.isInGame()) {
				return true;
			}
		}
		return false;
	}


	public void setVisible(final boolean visible) {
		if (visible) {
			this.simulationHold.accept(this::showRows);
		}
		this.container.setVisible(visible);
		this.container.positionBounds(this.rootFrame, this.uiViewport);
	}

	private void showRows() {
		{
			int rowIndex = 0;
			for (final Row row : this.rows) {
				final boolean inGame = row.isInGame();
				row.slot.setVisible(inGame);
				if (inGame) {
					row.moveTo(rowIndex++);
					row.refresh();
				}
			}
			this.alliedVictory.setChecked(
					this.localPlayer.getPlayerState(this.simulation, CPlayerState.ALLIED_VICTORY) != 0);
			this.alliedVictory.setEnabled(!this.simulation.isAllianceChangesLocked());
		}
	}

	/**
	 * A click on a row's gold or lumber field: the left button (a tap) adds to the amount to send, the right button (a
	 * long press) takes away, and Shift doubles the step, as in the original game.
	 */
	public boolean tradeClick(final float uiX, final float uiY, final boolean decrease, final boolean largeStep) {
		if (!isVisible()) {
			return false;
		}
		final boolean[] handled = new boolean[1];
		this.simulationHold.accept(() -> handled[0] = tradeClickHeld(uiX, uiY, decrease, largeStep));
		return handled[0];
	}

	private boolean tradeClickHeld(final float uiX, final float uiY, final boolean decrease,
			final boolean largeStep) {
		final int step = largeStep ? this.simulation.getGameplayConstants().getTradingIncLarge()
				: this.simulation.getGameplayConstants().getTradingIncSmall();
		for (final Row row : this.rows) {
			if (!row.isInGame() || !row.canTrade()) {
				continue;
			}
			if (row.goldField.getRenderBounds().contains(uiX, uiY)) {
				row.gold = changeAmount(row.gold, decrease ? -step : step, this.localPlayer.getGold() - sentGold(row));
				row.updateTradeTexts();
				return true;
			}
			if (row.lumberField.getRenderBounds().contains(uiX, uiY)) {
				row.lumber = changeAmount(row.lumber, decrease ? -step : step,
						this.localPlayer.getLumber() - sentLumber(row));
				row.updateTradeTexts();
				return true;
			}
		}
		return false;
	}

	private static int changeAmount(final int amount, final int change, final int available) {
		return Math.max(0, Math.min(amount + change, Math.max(0, available)));
	}

	private int sentGold(final Row except) {
		int total = 0;
		for (final Row row : this.rows) {
			if (row != except) {
				total += row.gold;
			}
		}
		return total;
	}

	private int sentLumber(final Row except) {
		int total = 0;
		for (final Row row : this.rows) {
			if (row != except) {
				total += row.lumber;
			}
		}
		return total;
	}

	private void apply() {
		this.simulationHold.accept(this::applyHeld);
	}

	private void applyHeld() {
		for (final Row row : this.rows) {
			if (row.isInGame()) {
				row.apply();
			}
		}
		this.localPlayer.setPlayerState(this.simulation, CPlayerState.ALLIED_VICTORY,
				this.alliedVictory.isChecked() ? 1 : 0);
	}

	private final class Row {
		private final CPlayer other;
		private final UIFrame slot;
		private final CheckBoxFrame ally;
		private final CheckBoxFrame vision;
		private final CheckBoxFrame units;
		private final AbstractRenderableFrame goldField;
		private final AbstractRenderableFrame lumberField;
		private final StringFrame goldText;
		private final StringFrame lumberText;
		private final StringFrame nameLabel;
		private boolean allyShown;
		private boolean visionShown;
		private boolean unitsShown;
		private int gold;
		private int lumber;

		private Row(final CPlayer other) {
			this.other = other;
			final int context = other.getId();
			this.slot = MeleeAllianceDialog.this.rootFrame.createFrame("AllianceSlot",
					MeleeAllianceDialog.this.container, 0, context);
			moveTo(MeleeAllianceDialog.this.rows.size());
			MeleeAllianceDialog.this.container.add(this.slot);
			final GameUI rootFrame = MeleeAllianceDialog.this.rootFrame;
			((BackdropFrame) rootFrame.getFrameByName("ColorBackdrop", context))
					.setBackground(rootFrame.loadTeamColorTexture(other.getColor()));
			this.nameLabel = (StringFrame) rootFrame.getFrameByName("PlayerNameLabel", context);
			rootFrame.setText(this.nameLabel, other.getName());
			this.ally = (CheckBoxFrame) rootFrame.getFrameByName("AllyCheckBox", context);
			this.vision = (CheckBoxFrame) rootFrame.getFrameByName("VisionCheckBox", context);
			this.units = (CheckBoxFrame) rootFrame.getFrameByName("UnitsCheckBox", context);
			this.ally.setOnClick(this::updateEnabled);
			this.goldField = (AbstractRenderableFrame) rootFrame.getFrameByName("GoldBackdrop", context);
			this.lumberField = (AbstractRenderableFrame) rootFrame.getFrameByName("LumberBackdrop", context);
			this.goldText = (StringFrame) rootFrame.getFrameByName("GoldText", context);
			this.lumberText = (StringFrame) rootFrame.getFrameByName("LumberText", context);
			updateTradeTexts();
		}

		private void moveTo(final int rowIndex) {
			this.slot.addSetPoint(new SetPoint(FramePoint.TOPLEFT, MeleeAllianceDialog.this.dialog, FramePoint.TOPLEFT,
					GameUI.convertX(MeleeAllianceDialog.this.uiViewport, FIRST_ROW_LEFT),
					GameUI.convertY(MeleeAllianceDialog.this.uiViewport, FIRST_ROW_TOP - (rowIndex * ROW_HEIGHT))));
		}

		private boolean isInGame() {
			return (this.other.getSlotState() == CPlayerSlotState.PLAYING) && !this.other.isObserver();
		}

		private boolean canTrade() {
			final CSimulation simulation = MeleeAllianceDialog.this.simulation;
			final boolean[] result = new boolean[1];
			MeleeAllianceDialog.this.simulationHold.accept(() -> result[0] = !simulation.isResourceTradingLocked()
					&& (!simulation.isResourceTradingAlliesOnly() || this.ally.isChecked()));
			return result[0];
		}

		private void updateTradeTexts() {
			MeleeAllianceDialog.this.rootFrame.setText(this.goldText, Integer.toString(this.gold));
			MeleeAllianceDialog.this.rootFrame.setText(this.lumberText, Integer.toString(this.lumber));
		}

		private void refresh() {
			// A script renames players, and a loaded game's names are read after the dialog is built.
			MeleeAllianceDialog.this.rootFrame.setText(this.nameLabel, this.other.getName());
			this.gold = 0;
			this.lumber = 0;
			updateTradeTexts();
			final CPlayer local = MeleeAllianceDialog.this.localPlayer;
			final int otherIndex = this.other.getId();
			this.allyShown = local.hasAlliance(otherIndex, CAllianceType.PASSIVE);
			this.visionShown = local.hasAlliance(otherIndex, CAllianceType.SHARED_VISION);
			this.unitsShown = local.hasAlliance(otherIndex, CAllianceType.SHARED_CONTROL);
			this.ally.setChecked(this.allyShown);
			this.vision.setChecked(this.visionShown);
			this.units.setChecked(this.unitsShown);
			this.ally.setEnabled(!MeleeAllianceDialog.this.simulation.isAllianceChangesLocked());
			updateEnabled();
		}

		// Vision and units can only be shared with an ally, as in the original game.
		private void updateEnabled() {
			this.vision.setEnabled(this.ally.isChecked());
			this.units.setEnabled(this.ally.isChecked());
			final boolean canTrade = canTrade();
			if (!canTrade) {
				this.gold = 0;
				this.lumber = 0;
				updateTradeTexts();
			}
			this.goldText.setColor(canTrade ? Color.WHITE : Color.GRAY);
			this.lumberText.setColor(canTrade ? Color.WHITE : Color.GRAY);
		}

		private void apply() {
			final CPlayerUnitOrderListener commands = MeleeAllianceDialog.this.commandListener;
			final int otherIndex = this.other.getId();
			final boolean allied = this.ally.isChecked();
			// Only what the player changed is set: a script's partial alliance stays as it is on a plain Accept.
			if (allied != this.allyShown) {
				for (final CAllianceType type : ALLY_TYPES) {
					commands.setAlliance(otherIndex, type.ordinal(), allied);
				}
			}
			final boolean shareVision = allied && this.vision.isChecked();
			if (shareVision != this.visionShown) {
				commands.setAlliance(otherIndex, CAllianceType.SHARED_VISION.ordinal(), shareVision);
			}
			final boolean shareUnits = allied && this.units.isChecked();
			if (shareUnits != this.unitsShown) {
				commands.setAlliance(otherIndex, CAllianceType.SHARED_CONTROL.ordinal(), shareUnits);
				if (MeleeAllianceDialog.this.simulation.isSharedAdvancedControl()) {
					commands.setAlliance(otherIndex, CAllianceType.SHARED_ADVANCED_CONTROL.ordinal(), shareUnits);
				}
			}
			if ((this.gold > 0) || (this.lumber > 0)) {
				commands.transferResources(otherIndex, this.gold, this.lumber);
			}
		}
	}
}
