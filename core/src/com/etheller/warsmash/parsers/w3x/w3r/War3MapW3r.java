package com.etheller.warsmash.parsers.w3x.w3r;

import java.io.EOFException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.common.io.LittleEndianDataInputStream;
import com.google.common.io.LittleEndianDataOutputStream;

public class War3MapW3r {
	private int version;
	private final List<Region> regions = new ArrayList<>();

	public War3MapW3r(final LittleEndianDataInputStream stream) throws IOException {
		if (stream != null) {
			this.load(stream);
		}
	}

	private boolean load(final LittleEndianDataInputStream stream) throws IOException {
		this.version = stream.readInt();

		final int count = stream.readInt();
		if (count < 0) {
			throw new IOException("The region file claims " + count + " regions (version " + this.version
					+ "); map protectors write junk into the count");
		}
		for (int i = 0; i < count; i++) {
			final Region region = new Region();

			try {
				region.load(stream, this.version);
			}
			catch (final EOFException e) {
				throw new IOException("The region file ends inside region " + i + " of " + count + " (version "
						+ this.version + "); map protectors write junk into the count", e);
			}

			this.regions.add(region);
		}

		return true;
	}

	public void save(final LittleEndianDataOutputStream stream) throws IOException {
		stream.writeInt(this.version);
		stream.writeInt(this.regions.size());
		for (final Region unit : this.regions) {
			unit.save(stream, this.version);
		}
	}

	public int getVersion() {
		return this.version;
	}

	public void setVersion(final int version) {
		this.version = version;
	}

	public List<Region> getRegions() {
		return this.regions;
	}

}
