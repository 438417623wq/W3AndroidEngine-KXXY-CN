package com.etheller.warsmash.launcher;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.etheller.warsmash.parsers.w3x.War3Campaign;

/**
 * Maps and campaigns the player gets from the map sites. What comes from there is untrusted data: it is only ever read
 * as an archive, never run, is kept under a name made safe, is limited in size and has to open as a map before it is
 * installed in the Downloaded folder of the custom maps.
 */
public final class MapDownloads {
	/** The most a downloaded map or what it unpacks to may be. */
	public static final long MAX_BYTES = 128L << 20;
	/** The most a downloaded campaign, an archive or a file of no known kind may be: campaigns carry their own models and sounds. */
	public static final long MAX_CAMPAIGN_BYTES = 2L << 30;
	private static final int MAX_ARCHIVE_DEPTH = 2;
	/** The User-Agent of the launcher's own requests: the app's name, nothing about the player. */
	public static final String USER_AGENT = "WC3-Android-launcher map browser (+https://github.com/nikoltu/W3AndroidEngine)";
	private static final int MAX_REDIRECTS = 5;
	private static final int CONNECT_MILLIS = 15000;
	private static final int READ_MILLIS = 30000;

	private MapDownloads() {
	}

	/** What an install made. */
	public static final class Installed {
		public final File file;
		public final boolean campaign;

		Installed(final File file, final boolean campaign) {
			this.file = file;
			this.campaign = campaign;
		}

		public String name() {
			return this.file.getName();
		}

		/** The path the custom games list knows a downloaded map by. */
		public String gamePath() {
			return "Maps\\Custom\\Downloaded\\" + this.file.getName();
		}
	}

	/** The player stopped the download. */
	public static final class Cancelled extends IOException {
		private static final long serialVersionUID = 1L;

		public Cancelled() {
			super("cancelled");
		}
	}

	/** Reports how far a download is; total is negative when the site does not say. */
	public interface Progress {
		void bytes(long done, long total);
	}

	/** Whether a file name is one the sites' maps come as: a map, a custom campaign or an archive of them. */
	public static boolean isInstallable(final String name) {
		return (name != null) && (CustomContent.mapFileName(name) != null || CustomCampaigns.isCampaignName(name)
				|| isZipName(name));
	}

	/** The most a download of this name may be: a map is small, anything else may be a campaign or an archive of them. */
	public static long limitFor(final String name) {
		return (name != null) && (CustomContent.mapFileName(name) != null) ? MAX_BYTES : MAX_CAMPAIGN_BYTES;
	}

	/** Whether a name is worth fetching before anything is known of the file: ours, or with no extension to tell. */
	public static boolean isWorthFetching(final String name) {
		if (name == null) {
			return false;
		}
		return isInstallable(name) || name.isEmpty() || name.indexOf('.') < 0;
	}

	/** Whether a name is an archive kind the launcher has no way to open (the player unpacks it and picks the files). */
	public static boolean isUnsupportedArchive(final String name) {
		if (name == null) {
			return false;
		}
		final String lower = name.toLowerCase(Locale.ROOT);
		return lower.endsWith(".rar") || lower.endsWith(".7z");
	}

	static boolean isZipName(final String name) {
		return (name != null) && name.toLowerCase(Locale.ROOT).endsWith(".zip") && name.length() > 4;
	}

	/**
	 * The file name a download goes by: the Content-Disposition's, else the last part of the address. Only the name
	 * is kept, never a folder, and characters a file system dislikes are replaced.
	 */
	public static String fileName(final String url, final String contentDisposition) {
		String name = dispositionName(contentDisposition);
		if ((name == null) || name.isEmpty()) {
			name = pathName(url);
		}
		return clean(name);
	}

	static String dispositionName(final String disposition) {
		if (disposition == null) {
			return null;
		}
		final String lower = disposition.toLowerCase(Locale.ROOT);
		int at = lower.indexOf("filename*=");
		if (at >= 0) {
			String value = disposition.substring(at + "filename*=".length());
			final int end = value.indexOf(';');
			value = (end >= 0 ? value.substring(0, end) : value).trim();
			final int quote = value.indexOf("''");
			if (quote >= 0) {
				final String charset = value.substring(0, quote);
				value = value.substring(quote + 2);
				try {
					return URLDecoder.decode(value.replace("+", "%2B"), charset.isEmpty() ? "UTF-8" : charset);
				}
				catch (final IOException | RuntimeException e) {
					// Falls through to the plain name.
				}
			}
		}
		at = lower.indexOf("filename=");
		if (at < 0) {
			return null;
		}
		String value = disposition.substring(at + "filename=".length()).trim();
		if (value.startsWith("\"")) {
			final int end = value.indexOf('"', 1);
			return end > 0 ? value.substring(1, end) : value.substring(1);
		}
		final int end = value.indexOf(';');
		return (end >= 0 ? value.substring(0, end) : value).trim();
	}

	private static String pathName(final String url) {
		if (url == null) {
			return null;
		}
		try {
			final String path = new URI(url).getPath();
			if (path == null) {
				return null;
			}
			return path.substring(path.lastIndexOf('/') + 1);
		}
		catch (final URISyntaxException e) {
			return null;
		}
	}

	/** A name with no folder in it and none of the characters Windows and Android refuse in a file name. */
	public static String clean(final String name) {
		if (name == null) {
			return "";
		}
		String kept = name.replace('\\', '/');
		kept = kept.substring(kept.lastIndexOf('/') + 1);
		final StringBuilder safe = new StringBuilder();
		for (int i = 0; i < kept.length(); i++) {
			final char c = kept.charAt(i);
			safe.append((c < ' ') || (c == 0x7F) || ("<>:\"|?*".indexOf(c) >= 0) ? '_' : c);
		}
		String result = safe.toString().trim();
		while (result.startsWith(".")) {
			result = result.substring(1);
		}
		return result;
	}

	/** Whether the bytes begin as a Warcraft III map archive: the map header or the archive itself, then the archive. */
	public static boolean looksLikeMap(final File file) {
		try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
			final byte[] head = new byte[8192];
			int read = 0;
			while (read < head.length) {
				final int n = in.read(head, read, head.length - read);
				if (n < 0) {
					break;
				}
				read += n;
			}
			return looksLikeMap(head, read);
		}
		catch (final IOException e) {
			return false;
		}
	}

	static boolean looksLikeMap(final byte[] head, final int length) {
		if (length < 4) {
			return false;
		}
		final boolean wrapped = head[0] == 'H' && head[1] == 'M' && head[2] == '3' && head[3] == 'W';
		// The archive starts at a multiple of 512 bytes: at the very start, or after the map's header.
		for (int at = wrapped ? 512 : 0; at + 4 <= length; at += 512) {
			if ((head[at] == 'M') && (head[at + 1] == 'P') && (head[at + 2] == 'Q') && (head[at + 3] == 0x1A)) {
				return true;
			}
			if (!wrapped) {
				return false;
			}
		}
		return false;
	}

	/**
	 * Fetches an address into a file: https only (http for this machine's own addresses), redirects followed a few
	 * times, a limit on the size, a stop when the player cancels. The file is not kept when anything fails.
	 *
	 * @return the name the answer gives the file, or null
	 */
	public static String download(final String address, final Map<String, String> headers, final File to,
			final java.util.function.BooleanSupplier cancelled, final Progress progress) throws IOException {
		return download(address, headers, to, cancelled, progress, MAX_BYTES);
	}

	/** Like {@link #download(String, Map, File, java.util.function.BooleanSupplier, Progress)} with the limit on the size given. */
	public static String download(final String address, final Map<String, String> headers, final File to,
			final java.util.function.BooleanSupplier cancelled, final Progress progress, final long limit)
			throws IOException {
		String current = address;
		final File parent = to.getParentFile();
		if ((parent != null) && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
			throw new IOException("No folder " + parent);
		}
		for (int hops = 0; hops <= MAX_REDIRECTS; hops++) {
			final URL url = checked(current);
			final HttpURLConnection connection = (HttpURLConnection) url.openConnection();
			try {
				connection.setInstanceFollowRedirects(false);
				connection.setConnectTimeout(CONNECT_MILLIS);
				connection.setReadTimeout(READ_MILLIS);
				connection.setRequestProperty("User-Agent", USER_AGENT);
				if (headers != null) {
					for (final Map.Entry<String, String> header : headers.entrySet()) {
						if (header.getValue() != null) {
							connection.setRequestProperty(header.getKey(), header.getValue());
						}
					}
				}
				final int code = connection.getResponseCode();
				if ((code >= 300) && (code < 400)) {
					final String next = connection.getHeaderField("Location");
					if (next == null) {
						throw new IOException("Redirect without a place");
					}
					current = new URL(url, next).toString();
					continue;
				}
				if (code != 200) {
					throw new IOException("HTTP " + code);
				}
				final long total = connection.getContentLengthLong();
				if (total > limit) {
					throw new IOException("Too large: " + total);
				}
				if (total > 0) {
					final long free = (parent != null ? parent : to.getAbsoluteFile().getParentFile()).getUsableSpace();
					if (free < total) {
						throw new CustomContent.ImportException(CustomContent.Problem.NO_SPACE, null, total, free);
					}
				}
				final String named = fileName(current, connection.getHeaderField("Content-Disposition"));
				copy(connection.getInputStream(), to, total, cancelled, progress, limit);
				return named.isEmpty() ? null : named;
			}
			finally {
				connection.disconnect();
			}
		}
		throw new IOException("Too many redirects");
	}

	private static void copy(final InputStream source, final File to, final long total,
			final java.util.function.BooleanSupplier cancelled, final Progress progress, final long limit)
			throws IOException {
		boolean done = false;
		try (InputStream in = source; OutputStream out = new FileOutputStream(to)) {
			final byte[] buffer = new byte[32768];
			long count = 0;
			long reported = 0;
			int n;
			while ((n = in.read(buffer)) >= 0) {
				if ((cancelled != null) && cancelled.getAsBoolean()) {
					throw new Cancelled();
				}
				count += n;
				if (count > limit) {
					throw new IOException("Too large");
				}
				out.write(buffer, 0, n);
				if ((progress != null) && ((count - reported) >= 65536)) {
					reported = count;
					progress.bytes(count, total);
				}
			}
			if (progress != null) {
				progress.bytes(count, total >= 0 ? total : count);
			}
			done = true;
		}
		finally {
			if (!done) {
				to.delete();
			}
		}
	}

	static URL checked(final String address) throws IOException {
		final URL url = new URL(address);
		final String protocol = url.getProtocol().toLowerCase(Locale.ROOT);
		final String host = url.getHost().toLowerCase(Locale.ROOT);
		final boolean own = host.equals("localhost") || host.equals("127.0.0.1") || host.equals("[::1]");
		if (!(protocol.equals("https") || (protocol.equals("http") && own)) || host.isEmpty()) {
			throw new IOException("Not a web address the launcher fetches: " + protocol);
		}
		return url;
	}

	/**
	 * Installs a downloaded file: a map goes to the Downloaded folder of the custom maps, a custom campaign to the
	 * Campaigns folder, and an archive gives the maps and campaigns in it by their names only (no folder of the archive
	 * is ever made). Each has to open as what it claims to be.
	 *
	 * @param name the name the file was downloaded under
	 */
	public static List<Installed> install(final File root, final File downloaded, final String name)
			throws CustomContent.ImportException, IOException {
		final List<Installed> made = new ArrayList<>();
		final String typed = typedName(downloaded, name);
		if (isZipName(typed)) {
			made.addAll(unzip(root, downloaded, 0, new long[1]));
			if (made.isEmpty()) {
				throw new CustomContent.ImportException(CustomContent.Problem.NOT_A_MAP_NAME, null);
			}
			return made;
		}
		made.add(installOne(root, downloaded, typed));
		return made;
	}

	/**
	 * The name a file is installed under: its own when that tells what it is, else (a site's download address often
	 * carries no extension) one made from what the bytes are: an archive, a campaign or a map.
	 */
	static String typedName(final File file, final String name) {
		if (isInstallable(name)) {
			return name;
		}
		final String base = (name == null) || name.isEmpty() ? "download" : name;
		if (base.indexOf('.') >= 0) {
			return name;
		}
		try (InputStream in = new FileInputStream(file)) {
			final byte[] head = new byte[4];
			if ((in.read(head) == 4) && (head[0] == 'P') && (head[1] == 'K') && (head[2] == 3) && (head[3] == 4)) {
				return base + ".zip";
			}
		}
		catch (final IOException e) {
			return name;
		}
		if (!looksLikeMap(file)) {
			return name;
		}
		try {
			CustomCampaigns.check(file);
			return base + War3Campaign.EXTENSION;
		}
		catch (final CustomContent.ImportException e) {
			return base + ".w3x";
		}
	}

	private static Installed installOne(final File root, final File file, final String name)
			throws CustomContent.ImportException, IOException {
		final long size = file.length();
		if (size > limitFor(name)) {
			throw new CustomContent.ImportException(CustomContent.Problem.IO, null);
		}
		if (CustomCampaigns.isCampaignName(name)) {
			try (InputStream in = new FileInputStream(file)) {
				return new Installed(CustomCampaigns.importCampaign(root, name, in, size), true);
			}
		}
		if (CustomContent.mapFileName(name) == null) {
			throw new CustomContent.ImportException(CustomContent.Problem.NOT_A_MAP_NAME, null);
		}
		if (!looksLikeMap(file)) {
			throw new CustomContent.ImportException(CustomContent.Problem.UNREADABLE, null);
		}
		try (InputStream in = new FileInputStream(file)) {
			return new Installed(CustomContent.importMap(root, CustomContent.DOWNLOAD_FOLDER, name, in, size), false);
		}
	}

	/** @param total the bytes unpacked so far by this archive and the archives inside it, counted in its first cell */
	private static List<Installed> unzip(final File root, final File zip, final int depth, final long[] total)
			throws CustomContent.ImportException, IOException {
		final List<Installed> made = new ArrayList<>();
		CustomContent.ImportException last = null;
		final File scratch = new File(zip.getParentFile(), zip.getName() + ".entry");
		try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)))) {
			ZipEntry entry;
			while ((entry = in.getNextEntry()) != null) {
				if (entry.isDirectory()) {
					continue;
				}
				// Only the entry's own name is used; no path of the archive reaches the file system.
				final String name = clean(entry.getName());
				final boolean inner = isZipName(name) && (depth < MAX_ARCHIVE_DEPTH);
				if (!(inner || CustomContent.mapFileName(name) != null || CustomCampaigns.isCampaignName(name))) {
					continue;
				}
				try (OutputStream out = new FileOutputStream(scratch)) {
					final byte[] buffer = new byte[32768];
					int n;
					while ((n = in.read(buffer)) >= 0) {
						total[0] += n;
						if (total[0] > MAX_CAMPAIGN_BYTES) {
							throw new IOException("Archive unpacks too large");
						}
						out.write(buffer, 0, n);
					}
				}
				try {
					if (inner) {
						made.addAll(unzip(root, scratch, depth + 1, total));
					}
					else {
						made.add(installOne(root, scratch, name));
					}
				}
				catch (final CustomContent.ImportException e) {
					last = e;
				}
			}
		}
		finally {
			scratch.delete();
		}
		if (made.isEmpty() && (last != null)) {
			throw last;
		}
		return made;
	}

	/** Removes a temporary file that has served its turn. */
	public static void discard(final File file) {
		try {
			Files.deleteIfExists(file.toPath());
		}
		catch (final IOException e) {
			LauncherLog.w("Unable to delete " + file, e);
		}
	}
}
