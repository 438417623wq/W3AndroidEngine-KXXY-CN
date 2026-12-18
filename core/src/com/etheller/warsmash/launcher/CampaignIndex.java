package com.etheller.warsmash.launcher;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.etheller.warsmash.parsers.w3x.War3Campaign;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CCampaignProgress;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignCatalog;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignMission;

/** Metadata only. Survives the launcher activity being replaced by a match. Never cache a profile or an open archive. */
final class CampaignIndex {
	private static final Map<File, CampaignIndex> INDEX = new LinkedHashMap<>(32, .75f, true);
	private final String configuration;
	private final long length, modified;
	final CampaignCatalog.Entry entry;
	final boolean[] embedded;

	static CampaignIndex load(File file, String configuration, CampaignCatalog catalog) throws IOException {
		long length = file.length(), modified = file.lastModified();
		synchronized (INDEX) {
			CampaignIndex found = INDEX.get(file);
			if (found != null && found.modified == modified && found.length == length
					&& configuration.equals(found.configuration)) return found;
		}
		CampaignIndex item = new CampaignIndex(file, configuration, catalog, length, modified);
		synchronized (INDEX) {
			INDEX.put(file, item);
			if (INDEX.size() > 256) INDEX.remove(INDEX.keySet().iterator().next());
		}
		return item;
	}

	static void invalidate(File file) {
		synchronized (INDEX) { INDEX.remove(file); }
	}

	private CampaignIndex(File file, String configuration, CampaignCatalog catalog, long length, long modified) throws IOException {
		this.configuration = configuration;
		this.length = length;
		this.modified = modified;
		try (War3Campaign archive = War3Campaign.open(file)) {
			entry = catalog.customEntry(archive, CCampaignProgress.emptySnapshot());
			List<CampaignMission> missions = entry.getMissions(false);
			embedded = new boolean[missions.size()];
			for (int i = 0; i < embedded.length; i++) embedded[i] = archive.hasMap(missions.get(i).getMapFilename());
		}
	}
}
