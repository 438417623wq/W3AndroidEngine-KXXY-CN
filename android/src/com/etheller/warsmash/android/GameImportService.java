package com.etheller.warsmash.android;

import java.io.File;
import java.util.Locale;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import com.etheller.warsmash.BuildInfo;
import com.etheller.warsmash.launcher.GameImport;
import com.etheller.warsmash.launcher.GameImportRunner;
import com.etheller.warsmash.launcher.PackerBackend;

/**
 * Keeps the game data build of "Import your game" going while the player uses another app or turns the screen off:
 * a data sync foreground service with the build's progress in its notification, a partial wake lock, and the battery
 * watched for heat and charge (the build pauses and goes on by itself). The build itself lives in the process, not in
 * the service, so the gate window shows the same build when it is made again. The system may end a data sync service
 * after six hours a day (Android 15); the build then stops as if cancelled and the next start continues it.
 */
public final class GameImportService extends Service {
	private static final String CHANNEL = "game-import";
	private static final int NOTIFICATION_ID = 6113;
	private static final long TICK_MILLIS = 1000;

	/** The build of this process, or null; made by the gate window. */
	private static GameImportRunner runner;

	private final Handler handler = new Handler(Looper.getMainLooper());
	private final Runnable tick = this::tick;
	private PowerManager.WakeLock wakeLock;
	private Notification.Builder notification;

	/** The build of this process, made once per process; the app folder's data is the target. */
	static synchronized GameImportRunner runner(final Context context) {
		if (runner == null) {
			final Context app = context.getApplicationContext();
			final File target = new File(EngineResources.appFolder(app), "data");
			runner = new GameImportRunner(new GameImport(true),
					new PackerBackend("Warsmash launcher " + BuildInfo.current().getVersionName()), target,
					() -> freeMemory(app), into -> SkinCache.invalidateAll(app));
		}
		return runner;
	}

	/** The build of this process if one was made, else null; never makes one. */
	static synchronized GameImportRunner existing() {
		return runner;
	}

	/** Memory the system says it can give without pressure. */
	static long freeMemory(final Context context) {
		final ActivityManager manager = context.getSystemService(ActivityManager.class);
		final ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
		manager.getMemoryInfo(info);
		return info.availMem;
	}

	/** Starts the service for a build that runs; from the visible window only, as Android 12+ requires. */
	static void start(final Context context) {
		context.startForegroundService(new Intent(context, GameImportService.class));
	}

	@Override
	public void onCreate() {
		super.onCreate();
		// Before anything can stop it: a service started as foreground that never shows its notification crashes the app.
		showNotification();
		final PowerManager power = getSystemService(PowerManager.class);
		this.wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "warsmash:game-import");
		this.wakeLock.setReferenceCounted(false);
		this.wakeLock.acquire();
		this.handler.post(this.tick);
	}

	@Override
	public int onStartCommand(final Intent intent, final int flags, final int startId) {
		showNotification();
		return START_NOT_STICKY;
	}

	/** Android 14: the time a data sync service may run is used up; the build keeps its files for the next start. */
	@Override
	public void onTimeout(final int startId) {
		timedOut();
	}

	/** Android 15 and newer. */
	@Override
	public void onTimeout(final int startId, final int foregroundServiceType) {
		timedOut();
	}

	private void timedOut() {
		final GameImportRunner build = existing();
		if (build != null) {
			build.flow.log("service time used up");
			build.cancel();
		}
		stopSelf();
	}

	@Override
	public void onDestroy() {
		this.handler.removeCallbacks(this.tick);
		if ((this.wakeLock != null) && this.wakeLock.isHeld()) {
			this.wakeLock.release();
		}
		super.onDestroy();
	}

	@Override
	public IBinder onBind(final Intent intent) {
		return null;
	}

	private void tick() {
		final GameImportRunner build = existing();
		if ((build == null) || !build.flow.busy()) {
			stopForeground(STOP_FOREGROUND_REMOVE);
			stopSelf();
			return;
		}
		final Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
		if (battery != null) {
			final int tenths = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
			final int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
			final int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
			final boolean plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
			build.device(tenths == Integer.MIN_VALUE ? Float.NaN : tenths / 10f, plugged,
					(level >= 0) && (scale > 0) ? (level * 100) / scale : -1);
		}
		build.tick();
		showNotification();
		this.handler.postDelayed(this.tick, TICK_MILLIS);
	}

	private void showNotification() {
		final Context words = getApplicationContext();
		final NotificationManager manager = getSystemService(NotificationManager.class);
		if (this.notification == null) {
			manager.createNotificationChannel(new NotificationChannel(CHANNEL,
					words.getString(R.string.import_channel_name), NotificationManager.IMPORTANCE_LOW));
			final Intent open = new Intent(this, DataFolderActivity.class).putExtra(DataFolderActivity.EXTRA_OPEN, true)
					.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
			final PendingIntent tap = PendingIntent.getActivity(this, 0, open,
					PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
			this.notification = new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_folder)
					.setContentTitle(words.getString(R.string.import_notification_title)).setContentIntent(tap)
					.setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS);
		}
		final GameImportRunner build = existing();
		final GameImport.Progress progress = build == null ? null : build.flow.progress();
		final int permille = progress == null ? 0 : (int) Math.round(progress.fraction * 1000);
		final boolean paused = (build != null) && (build.flow.phase() == GameImport.Phase.PAUSED);
		this.notification.setProgress(1000, permille, progress == null)
				.setContentText(paused ? words.getString(build.flow.pause() == GameImport.Pause.HOT
						? R.string.import_paused_hot : R.string.import_paused_battery)
						: String.format(Locale.ROOT, "%d%%", permille / 10));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			startForeground(NOTIFICATION_ID, this.notification.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
		}
		else {
			startForeground(NOTIFICATION_ID, this.notification.build());
		}
	}
}
