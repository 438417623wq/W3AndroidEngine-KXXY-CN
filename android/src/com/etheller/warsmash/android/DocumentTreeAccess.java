package com.etheller.warsmash.android;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.etheller.warsmash.launcher.NameListing;
import com.nikoltu.w3prep.FolderAccess;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.util.Log;

/**
 * A game folder picked through the system's document tree, read without a file path: the children come from the
 * provider, and a file is opened through its file descriptor for random-access reading. The descriptor stays open until
 * the channel is closed, and several threads may open files of the same folder (each worker of the build does).
 */
final class DocumentTreeAccess implements FolderAccess {
	private static final String[] COLUMNS = { DocumentsContract.Document.COLUMN_DOCUMENT_ID,
			DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE,
			DocumentsContract.Document.COLUMN_SIZE };

	private final ContentResolver resolver;
	private final Uri tree;
	private final String documentId;
	private final String label;

	private DocumentTreeAccess(final ContentResolver resolver, final Uri tree, final String documentId,
			final String label) {
		this.resolver = resolver;
		this.tree = tree;
		this.documentId = documentId;
		this.label = label;
		this.listing = new NameListing<>(this::list, entry -> entry.child.getName(),
				line -> Log.w("DocumentTree", label + ": " + line));
	}

	/** The picked tree's own folder. */
	static DocumentTreeAccess of(final Context context, final Uri tree) {
		return new DocumentTreeAccess(context.getContentResolver(), tree, DocumentsContract.getTreeDocumentId(tree),
				tree.toString());
	}

	/** A child with the provider's id, found by its name in any letter case. */
	private static final class Entry {
		final Child child;
		final String id;

		Entry(final Child child, final String id) {
			this.child = child;
			this.id = id;
		}
	}

	/**
	 * The folder's children as the provider listed them once; the provider is a query across processes for every
	 * listing, and a check or a build looks up many names in the same folder. The listing is read again after
	 * {@link #invalidate}, and when a listed document turns out to be gone.
	 */
	private final NameListing<Entry> listing;

	/** Drops what was listed: for a caller that changed the folder, or knows it was changed. */
	void invalidate() {
		this.listing.invalidate();
	}

	private List<Entry> list() throws IOException {
		final Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(this.tree, this.documentId);
		final List<Entry> found = new ArrayList<>();
		try (Cursor cursor = this.resolver.query(children, COLUMNS, null, null, null)) {
			if (cursor == null) {
				throw new IOException("The provider cannot list " + this.label);
			}
			while (cursor.moveToNext()) {
				final String id = cursor.getString(0);
				final String name = cursor.getString(1);
				if ((id == null) || (name == null)) {
					// A document without a name cannot be asked for by name, and the game never names one.
					continue;
				}
				final boolean folder = DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2));
				found.add(new Entry(new Child(name, folder, folder || cursor.isNull(3) ? 0 : cursor.getLong(3)), id));
			}
		}
		catch (final SecurityException e) {
			throw new IOException("No access to " + this.label, e);
		}
		return found;
	}

	@Override
	public List<Child> children() throws IOException {
		final List<Entry> entries = this.listing.entries();
		final List<Child> found = new ArrayList<>(entries.size());
		for (final Entry entry : entries) {
			found.add(entry.child);
		}
		return found;
	}

	@Override
	public Child child(final String name) throws IOException {
		final Entry entry = this.listing.find(name, any -> true);
		return entry == null ? null : entry.child;
	}

	@Override
	public FolderAccess folder(final String name) throws IOException {
		final Entry entry = this.listing.find(name, found -> found.child.isFolder());
		if (entry == null) {
			throw new IOException("No folder " + name + " in " + this.label);
		}
		return new DocumentTreeAccess(this.resolver, this.tree, entry.id, this.label + "/" + entry.child.getName());
	}

	@Override
	public SeekableByteChannel open(final String name) throws IOException {
		Entry entry = this.listing.find(name, found -> !found.child.isFolder());
		ParcelFileDescriptor descriptor = entry == null ? null : openDescriptor(entry);
		if (descriptor == null) {
			// The listing may be older than the folder: it is read again once before the file is given up.
			this.listing.invalidate();
			entry = this.listing.find(name, found -> !found.child.isFolder());
			if (entry == null) {
				throw new IOException("No file " + name + " in " + this.label);
			}
			descriptor = openDescriptor(entry);
			if (descriptor == null) {
				throw new IOException("The provider cannot open " + name);
			}
		}
		try {
			return new Channel(descriptor, new FileInputStream(descriptor.getFileDescriptor()).getChannel());
		}
		catch (final RuntimeException e) {
			descriptor.close();
			throw e;
		}
	}

	/** The document opened for reading, or null when the provider no longer has it. */
	private ParcelFileDescriptor openDescriptor(final Entry entry) {
		try {
			return this.resolver.openFileDescriptor(DocumentsContract.buildDocumentUriUsingTree(this.tree, entry.id), "r");
		}
		catch (final FileNotFoundException | IllegalArgumentException e) {
			return null;
		}
	}

	/** Reads through the descriptor's channel and closes the descriptor with it. */
	private static final class Channel implements SeekableByteChannel {
		private final ParcelFileDescriptor descriptor;
		private final FileChannel channel;

		Channel(final ParcelFileDescriptor descriptor, final FileChannel channel) {
			this.descriptor = descriptor;
			this.channel = channel;
		}

		@Override
		public int read(final ByteBuffer destination) throws IOException {
			return this.channel.read(destination);
		}

		@Override
		public int write(final ByteBuffer source) throws IOException {
			throw new java.nio.channels.NonWritableChannelException();
		}

		@Override
		public long position() throws IOException {
			return this.channel.position();
		}

		@Override
		public SeekableByteChannel position(final long position) throws IOException {
			this.channel.position(position);
			return this;
		}

		@Override
		public long size() throws IOException {
			return this.channel.size();
		}

		@Override
		public SeekableByteChannel truncate(final long size) throws IOException {
			throw new java.nio.channels.NonWritableChannelException();
		}

		@Override
		public boolean isOpen() {
			return this.channel.isOpen();
		}

		@Override
		public void close() throws IOException {
			try {
				this.channel.close();
			}
			finally {
				this.descriptor.close();
			}
		}
	}

	@Override
	public Path toPath() {
		return null;
	}

	@Override
	public String describe() {
		return this.label;
	}

	/** Whether the folder holds an old game's war3.mpq in any letter case. */
	boolean holdsOldGame() {
		try {
			final Child archive = child("war3.mpq");
			return (archive != null) && !archive.isFolder();
		}
		catch (final IOException e) {
			return false;
		}
	}
}
