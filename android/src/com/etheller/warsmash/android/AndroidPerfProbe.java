package com.etheller.warsmash.android;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Debug;
import android.os.PowerManager;
import android.os.SystemClock;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.PerfIndicator;

/** What the in-game performance display reads from the device: the battery's temperature, the thermal status, native memory. */
final class AndroidPerfProbe implements PerfIndicator.Probe {
	/** The battery temperature moves by a tenth of a degree in minutes; asking the system twice a second is not needed. */
	private static final long TEMPERATURE_INTERVAL_MS = 2000;

	private final Context context;
	private final PowerManager power;
	private float temperature = Float.NaN;
	private long temperatureReadAt = -TEMPERATURE_INTERVAL_MS;

	AndroidPerfProbe(final Context context) {
		this.context = context.getApplicationContext();
		this.power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
	}

	@Override
	public float temperatureC() {
		final long now = SystemClock.elapsedRealtime();
		if ((now - this.temperatureReadAt) < TEMPERATURE_INTERVAL_MS) {
			return this.temperature;
		}
		this.temperatureReadAt = now;
		this.temperature = readTemperature();
		return this.temperature;
	}

	private float readTemperature() {
		// The battery is the one temperature every device reports; the sticky broadcast needs no receiver.
		final Intent battery = this.context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
		if (battery == null) {
			return Float.NaN;
		}
		final int tenths = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
		return tenths == Integer.MIN_VALUE ? Float.NaN : tenths / 10f;
	}

	@Override
	public int thermalStatus() {
		return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) && (this.power != null)
				? this.power.getCurrentThermalStatus()
				: -1;
	}

	@Override
	public long nativeBytes() {
		return Debug.getNativeHeapAllocatedSize();
	}
}
