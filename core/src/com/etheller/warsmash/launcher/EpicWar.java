package com.etheller.warsmash.launcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The map list of EpicWar, read from its public search pages. Only the pages robots.txt allows are fetched, one at a
 * time and not faster than one a second and a half; the download links the pages carry are never used, since the site
 * keeps its download addresses closed to programs: the player opens the map's own page and takes the map there.
 */
public final class EpicWar {
	public static final String HOME = "https://www.epicwar.com/maps/";
	private static final String SEARCH = HOME + "?";
	private static final long MIN_GAP_MILLIS = 1500;
	private static final int MAX_PAGE_BYTES = 3 << 20;
	private static final Object GATE = new Object();
	private static long lastRequest;

	/** The orders of the site's list. */
	public enum Sort {
		RELEVANCE(""), NEWEST("time"), RATING("rating"), DOWNLOADS("downloads");

		final String value;

		Sort(final String value) {
			this.value = value;
		}
	}

	/** One map of a result page. */
	public static final class Result {
		public final int id;
		public final String title;
		public final String author;
		public final int players;
		public final String fileName;
		public final String size;
		public final String category;
		public final String date;
		public final String downloads;

		Result(final int id, final String title, final String author, final int players, final String fileName,
				final String size, final String category, final String date, final String downloads) {
			this.id = id;
			this.title = title;
			this.author = author;
			this.players = players;
			this.fileName = fileName;
			this.size = size;
			this.category = category;
			this.date = date;
			this.downloads = downloads;
		}

		/** The map's own page on the site. */
		public String pageUrl() {
			return HOME + this.id + "/";
		}
	}

	/** A page of results and whether the site has a next one. */
	public static final class Page {
		public final List<Result> results;
		public final boolean hasNext;

		Page(final List<Result> results, final boolean hasNext) {
			this.results = results;
			this.hasNext = hasNext;
		}
	}

	private EpicWar() {
	}

	/** The address of a search: the map name's words, the order, the page counted from 1. */
	public static String searchUrl(final String name, final Sort sort, final int page) {
		final StringBuilder url = new StringBuilder(SEARCH);
		if ((sort != null) && !sort.value.isEmpty()) {
			url.append("sort=").append(sort.value).append("&order=desc&");
		}
		url.append("n=").append(encode(name == null ? "" : name.trim()));
		if (page > 1) {
			url.append("&page=").append(page);
		}
		return url.toString();
	}

	private static String encode(final String value) {
		try {
			return URLEncoder.encode(value, "UTF-8");
		}
		catch (final IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final Pattern RESULT = Pattern.compile("<a href=\"/maps/(\\d+)/\"><img ");
	private static final Pattern TITLE = Pattern.compile("<img [^>]*?alt=\"([^\"]*)\"");
	private static final Pattern PLAYERS = Pattern.compile("title=\"(\\d+) player slots?\"");
	private static final Pattern AUTHOR = Pattern.compile("by <span[^>]*>(.*?)</span>", Pattern.DOTALL);
	private static final Pattern FILE = Pattern
			.compile("/download/\\?[^\"]*\"[^>]*>([^<]*)</a>(?:\\s|<!-- -->)*\\((?:<!-- -->)?([^<)]*)");
	private static final Pattern CATEGORY = Pattern.compile("Category: </span>([^<]*)");
	private static final Pattern DATE = Pattern.compile("Date: </span>([^<]*)");
	private static final Pattern DOWNLOADS = Pattern.compile("Downloads: </span>([0-9.,]+)");

	/** Reads the maps of a result page; what a block lacks is left empty, and a page with no maps gives none. */
	public static Page parse(final String html, final int page) {
		final List<Result> results = new ArrayList<>();
		final Matcher start = RESULT.matcher(html);
		final List<int[]> blocks = new ArrayList<>();
		int lastId = -1;
		while (start.find()) {
			final int id = Integer.parseInt(start.group(1));
			// The same map is linked more than once in a page (picture, name); its first picture opens its block.
			if (id != lastId) {
				blocks.add(new int[] { start.start(), id });
			}
			lastId = id;
		}
		for (int i = 0; i < blocks.size(); i++) {
			final int from = blocks.get(i)[0];
			final int to = i + 1 < blocks.size() ? blocks.get(i + 1)[0] : html.length();
			final String block = html.substring(from, to);
			final String title = unescape(first(TITLE, block, 1));
			if (title.isEmpty()) {
				continue;
			}
			final Matcher file = FILE.matcher(block);
			final boolean listed = file.find();
			final String fileName = listed ? unescape(file.group(1)).trim() : "";
			final String size = listed ? unescape(file.group(2)).trim() : "";
			int players = 0;
			try {
				players = Integer.parseInt(first(PLAYERS, block, 1));
			}
			catch (final NumberFormatException e) {
				// Unknown number of players.
			}
			results.add(new Result(blocks.get(i)[1], title, unescape(first(AUTHOR, block, 1)), players,
					MapDownloads.clean(fileName), size, unescape(first(CATEGORY, block, 1)).trim(),
					unescape(first(DATE, block, 1)).trim(), first(DOWNLOADS, block, 1)));
		}
		final boolean next = html.contains("page=" + (page + 1));
		return new Page(results, next);
	}

	private static String first(final Pattern pattern, final String text, final int group) {
		final Matcher matcher = pattern.matcher(text);
		return matcher.find() ? matcher.group(group) : "";
	}

	/** The text of an HTML attribute or element with its character references turned back into characters. */
	static String unescape(final String value) {
		return value.replaceAll("<[^>]*>", "").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
				.replace("&quot;", "\"").replace("&#x27;", "'").replace("&#39;", "'").replace("&apos;", "'");
	}

	private static boolean robotsChecked;

	/**
	 * Asks the site for a result page. Blocks until the polite gap since the last request is over; call it away from
	 * the interface's thread. The site's robots.txt is read once per run and the search is refused when it no longer
	 * allows programs the search pages.
	 *
	 * @throws MapSources.Unavailable when the site cannot be used: no network, a refusal, a changed page
	 */
	public static Page search(final String name, final Sort sort, final int page) throws IOException {
		final String address = searchUrl(name, sort, page);
		synchronized (GATE) {
			try {
				if (!robotsChecked) {
					pause();
					final String robots = read("https://www.epicwar.com/robots.txt");
					if (!MapSources.robotsAllow(robots, "/maps/?n=")) {
						throw new MapSources.Unavailable(MapSources.Why.ROBOTS, null, null);
					}
					robotsChecked = true;
				}
				pause();
				final String html = read(address);
				final Page found = parse(html, page);
				// A page that is neither a list nor the site's own "nothing found" has changed shape.
				if (found.results.isEmpty() && !html.contains("Browse Maps")) {
					throw new MapSources.Unavailable(MapSources.Why.CHANGED, null, null);
				}
				return found;
			}
			catch (final MapSources.Unavailable e) {
				throw e;
			}
			catch (final IOException e) {
				throw new MapSources.Unavailable(MapSources.Why.NETWORK, e.getMessage(), e);
			}
		}
	}

	private static void pause() throws IOException {
		final long wait = (lastRequest + MIN_GAP_MILLIS) - System.currentTimeMillis();
		if (wait > 0) {
			try {
				Thread.sleep(wait);
			}
			catch (final InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IOException("interrupted", e);
			}
		}
		lastRequest = System.currentTimeMillis();
	}

	private static String read(final String address) throws IOException {
		final URL url = new URL(address);
		if (!"https".equals(url.getProtocol()) || !"www.epicwar.com".equals(url.getHost())) {
			throw new IOException("Not EpicWar's address");
		}
		final HttpURLConnection connection = (HttpURLConnection) url.openConnection();
		try {
			connection.setConnectTimeout(15000);
			connection.setReadTimeout(30000);
			connection.setRequestProperty("User-Agent", MapDownloads.USER_AGENT);
			connection.setRequestProperty("Accept", "text/html");
			final int code = connection.getResponseCode();
			if ((code == 403) || (code == 429) || (code >= 500)) {
				throw new MapSources.Unavailable(MapSources.Why.REFUSED, "HTTP " + code, null);
			}
			if (code != 200) {
				throw new IOException("HTTP " + code);
			}
			try (InputStream in = connection.getInputStream()) {
				final ByteArrayOutputStream out = new ByteArrayOutputStream();
				final byte[] buffer = new byte[16384];
				int n;
				while ((n = in.read(buffer)) >= 0) {
					out.write(buffer, 0, n);
					if (out.size() > MAX_PAGE_BYTES) {
						throw new IOException("Page too large");
					}
				}
				return new String(out.toByteArray(), StandardCharsets.UTF_8);
			}
		}
		finally {
			connection.disconnect();
		}
	}
}
