package com.etheller.warsmash.viewer5.handlers.w3x.save;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Makes the save of an older game from the save of a current one: the fields the older class did not have are cut out
 * of the class table and of the body of the object that is saved first, the way a class that gained fields reads.
 */
final class InPlaceOldSave {
	private final byte[] table;
	private final byte[] bodies;

	private InPlaceOldSave(final byte[] table, final byte[] bodies) {
		this.table = table;
		this.bodies = bodies;
	}

	/** Names the one object that is read in place, and says what it is read into. */
	static final class Rules implements SavedObjectGraph.Rules {
		private final Object target;
		private final String name;

		Rules(final Object target, final String name) {
			this.target = target;
			this.name = name;
		}

		@Override
		public String externalName(final Object object) {
			return object.getClass() == this.target.getClass() ? this.name : null;
		}

		@Override
		public boolean isInPlace(final Object object) {
			return object.getClass() == this.target.getClass();
		}

		@Override
		public boolean isDropped(final Object object) {
			return false;
		}

		@Override
		public Object replace(final Object object) {
			return object;
		}

		@Override
		public Object resolveExternal(final String externalName) {
			return this.name.equals(externalName) ? this.target : null;
		}

		@Override
		public void reportDropped(final Class<?> holder, final String field, final Object object) {
		}
	}

	static InPlaceOldSave of(final Object saved, final String name) throws IOException {
		final ByteArrayOutputStream bodyBytes = new ByteArrayOutputStream();
		final SavedObjectGraph.Writer writer;
		try (DataOutputStream bodies = new DataOutputStream(bodyBytes)) {
			writer = new SavedObjectGraph.Writer(new Rules(saved, name), bodies);
			writer.writeRoot(saved);
		}
		return new InPlaceOldSave(writer.finishTable(), bodyBytes.toByteArray());
	}

	/** The same save as an older class would have made it, without the named fields. */
	InPlaceOldSave without(final Class<?> type, final String... names) throws IOException {
		final Set<String> removed = new HashSet<>(java.util.Arrays.asList(names));
		final List<Field> fields = SavedObjectGraph.fieldsOf(type);
		// Root id, then the in place flag, then the fields in order.
		final ByteArrayOutputStream body = new ByteArrayOutputStream();
		int at = 5;
		body.write(this.bodies, 0, at);
		int cut = 0;
		for (final Field field : fields) {
			final Class<?> fieldType = field.getType();
			final int size = (fieldType == boolean.class) || (fieldType == byte.class) ? 1
					: ((fieldType == short.class) || (fieldType == char.class) ? 2
							: ((fieldType == long.class) || (fieldType == double.class) ? 8 : 4));
			if (removed.contains(field.getName())) {
				cut++;
			}
			else {
				body.write(this.bodies, at, size);
			}
			at += size;
		}
		if (cut != removed.size()) {
			throw new IllegalArgumentException("A field to cut is not saved: " + removed);
		}
		body.write(this.bodies, at, this.bodies.length - at);

		final DataInputStream in = new DataInputStream(new ByteArrayInputStream(this.table));
		final ByteArrayOutputStream newTable = new ByteArrayOutputStream();
		final DataOutputStream out = new DataOutputStream(newTable);
		out.writeInt(in.readInt());
		final int classCount = in.readInt();
		out.writeInt(classCount);
		for (int i = 0; i < classCount; i++) {
			final String className = in.readUTF();
			final int count = in.readInt();
			final List<String> keys = new ArrayList<>();
			for (int j = 0; j < count; j++) {
				final String key = in.readUTF();
				if (!className.equals(type.getName()) || !removed.contains(key.split("#")[1])) {
					keys.add(key);
				}
			}
			out.writeUTF(className);
			out.writeInt(keys.size());
			for (final String key : keys) {
				out.writeUTF(key);
			}
		}
		in.transferTo(out);
		out.flush();
		return new InPlaceOldSave(newTable.toByteArray(), body.toByteArray());
	}

	/** Reads the save into the object the rules name. */
	Object loadInto(final Object target, final String name) throws IOException {
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(this.bodies))) {
			return new SavedObjectGraph.Reader(new Rules(target, name), this.table, in).readRoot();
		}
	}
}
