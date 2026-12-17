package com.etheller.warsmash.android;

import android.app.ActivityManager;
import android.content.Context;

import com.etheller.warsmash.WarsmashGdxMultiScreenGame.BackgroundTextures;

/** Choose once per pause on Android. Only the render thread touches textures. */
enum KxResume {
	SMART("智能恢复", "内存充足时保留最近画面，内存紧张时释放纹理"),
	FAST("极速恢复", "尽量保留全部纹理，后台占用内存较多"),
	UPSTREAM("上游原版", "切到后台释放纹理，返回时重新加载");

	final String title, description;

	KxResume(String title, String description) {
		this.title = title;
		this.description = description;
	}

	BackgroundTextures onPause(Context context) {
		if (this == UPSTREAM) return BackgroundTextures.RELEASE;
		ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
		if (manager == null) return BackgroundTextures.RELEASE;
		ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
		manager.getMemoryInfo(memory);
		return policy(memory.lowMemory, manager.isLowRamDevice(), memory.availMem, memory.threshold);
	}

	BackgroundTextures policy(boolean lowMemory, boolean lowRamDevice, long available, long threshold) {
		if (this == UPSTREAM || lowMemory || available <= threshold) return BackgroundTextures.RELEASE;
		if (this == FAST) return BackgroundTextures.KEEP_ALL;
		// Leave at least 256 MiB above the device's own low-memory watermark for the next foreground app.
		return lowRamDevice || available - threshold < (256L << 20)
				? BackgroundTextures.RELEASE : BackgroundTextures.KEEP_RECENT;
	}
}
