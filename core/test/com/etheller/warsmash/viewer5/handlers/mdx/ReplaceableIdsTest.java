package com.etheller.warsmash.viewer5.handlers.mdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.FolderDataSource;

class ReplaceableIdsTest {
	private static final String BASE = "ReplaceableTextures\\TeamColor\\TeamColor";

	@TempDir
	File temp;

	private DataSource dataWithColors(final int count) throws Exception {
		final File dir = new File(this.temp, "ReplaceableTextures/TeamColor");
		assertEquals(true, dir.mkdirs());
		for (int i = 0; i < count; i++) {
			Files.write(new File(dir, "TeamColor" + ReplaceableIds.getIdString(i) + ".blp").toPath(), new byte[] { 1 });
		}
		return new FolderDataSource(this.temp.toPath());
	}

	@Test
	void colorsTheDataLacksWrapToTheOnesItHas() throws Exception {
		final DataSource data = dataWithColors(12);
		assertEquals(BASE + "05.blp", ReplaceableIds.getTeamTexturePath(data, 1, 5));
		assertEquals(BASE + "11.blp", ReplaceableIds.getTeamTexturePath(data, 1, 11));
		assertEquals(BASE + "04.blp", ReplaceableIds.getTeamTexturePath(data, 1, 16));
		assertEquals(BASE + "00.blp", ReplaceableIds.getTeamTexturePath(data, 1, 24));
	}

	@Test
	void colorsTheDataHasStayAsTheyAre() throws Exception {
		final DataSource data = dataWithColors(24);
		assertEquals(BASE + "16.blp", ReplaceableIds.getTeamTexturePath(data, 1, 16));
		assertEquals(BASE + "23.blp", ReplaceableIds.getTeamTexturePath(data, 1, 23));
	}

	private DataSource dataWithKind(final String folder, final String prefix, final int count) throws Exception {
		final File dir = new File(this.temp, "ReplaceableTextures/" + folder);
		assertEquals(true, dir.mkdirs());
		for (int i = 0; i < count; i++) {
			Files.write(new File(dir, prefix + ReplaceableIds.getIdString(i) + ".blp").toPath(), new byte[] { 1 });
		}
		return new FolderDataSource(this.temp.toPath());
	}

	@Test
	void glowTexturesWrapLikeColors() throws Exception {
		final DataSource data = dataWithKind("TeamGlow", "TeamGlow", 12);
		final String base = "ReplaceableTextures\\TeamGlow\\TeamGlow";
		assertEquals(base + "03.blp", ReplaceableIds.getTeamTexturePath(data, 2, 3));
		assertEquals(base + "05.blp", ReplaceableIds.getTeamTexturePath(data, 2, 17));
	}

	@Test
	void numbersOfThreeDigitsWrapToo() throws Exception {
		final DataSource data = dataWithColors(12);
		assertEquals(BASE + "04.blp", ReplaceableIds.getTeamTexturePath(data, 1, 100));
		assertEquals(BASE + "07.blp", ReplaceableIds.getTeamTexturePath(data, 1, 211));
	}

	@Test
	void theDataIsProbedOncePerKind() throws Exception {
		dataWithColors(12);
		final int[] probes = new int[1];
		final DataSource counting = new FolderDataSource(this.temp.toPath()) {
			@Override
			public boolean has(final String filepath) {
				probes[0]++;
				return super.has(filepath);
			}
		};
		assertEquals(BASE + "00.blp", ReplaceableIds.getTeamTexturePath(counting, 1, 24));
		final int afterFirst = probes[0];
		assertEquals(true, afterFirst > 0);
		for (int id = 12; id < 60; id++) {
			ReplaceableIds.getTeamTexturePath(counting, 1, id);
		}
		assertEquals(afterFirst, probes[0]);
		for (int id = 0; id < 12; id++) {
			ReplaceableIds.getTeamTexturePath(counting, 1, id);
		}
		assertEquals(afterFirst, probes[0]);
	}
}