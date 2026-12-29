package com.github.dappermickie.odablock.overrides;

import com.github.dappermickie.odablock.Sound;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static com.github.dappermickie.odablock.OdablockConfig.CONFIG_GROUP;
import static com.github.dappermickie.odablock.OdablockConfig.SOUND_OVERRIDE_POOLS_KEY;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SoundOverrideServiceTest
{
	@Rule public final TemporaryFolder folder = new TemporaryFolder();

	private final EventBus bus = new EventBus();
	private final ConfigManager config = mock(ConfigManager.class);
	private final ConfigProfile profile = mock(ConfigProfile.class);
	private SoundOverrideService service;
	private File defaultDeath;
	private File custom;
	private String json;

	@Before
	public void setUp() throws IOException
	{
		defaultDeath = new File(folder.newFolder("death"), "death.wav");
		custom = new File(folder.newFolder("custom"), "custom.WAV");
		assertTrue(defaultDeath.createNewFile());
		assertTrue(custom.createNewFile());
		when(profile.getId()).thenReturn(7L);
		when(config.getProfile()).thenReturn(profile);
		when(config.getConfiguration(CONFIG_GROUP, SOUND_OVERRIDE_POOLS_KEY)).thenAnswer(call -> json);
		doAnswer(call -> {
			json = call.getArgument(2);
			return null;
		}).when(config).setConfiguration(eq(CONFIG_GROUP), eq(SOUND_OVERRIDE_POOLS_KEY), anyString());
		service = new SoundOverrideService(config, new Gson(), folder.getRoot());
		bus.register(service);
		service.refreshFiles();
	}

	@Test
	public void catalogHasOneActionPerDirectoryAndUniqueOptions()
	{
		Set<String> directories = new HashSet<>();
		for (Sound sound : Sound.values())
		{
			assertTrue(directories.add(sound.getDirectory()));
			assertFalse(sound.getDisplayName().isBlank());
			assertEquals(sound.getDisplayName(), SoundPools.getDisplayName(sound.getDirectory()));
			assertTrue(sound.getDirectory().matches("[a-z0-9_-]+"));
			assertNotEquals("custom", sound.getDirectory());
			assertFalse(sound.getFileNames().isEmpty());
			assertEquals(sound.getFileNames().size(), new HashSet<>(sound.getFileNames()).size());
			for (String file : sound.getFileNames())
			{
				assertTrue(file, file.endsWith(".wav") && !file.contains("/") && !file.contains("\\"));
			}
		}
		assertEquals(directories, new HashSet<>(SoundPools.allDirectories()));
	}

	@Test
	public void reusesSelectionsUntilJsonOrFilesChange() throws IOException
	{
		json = "{\"death\":[\"custom/custom.WAV\"]}";
		Map<String, Set<String>> first = service.getOverrides();
		assertEquals(custom, service.choose(Sound.DEATH).get());
		assertSame(first, service.getOverrides());
		verify(config, times(1)).getConfiguration(CONFIG_GROUP, SOUND_OVERRIDE_POOLS_KEY);
		assertThrows(UnsupportedOperationException.class, () -> first.get("death").clear());

		json = "{}";
		bus.post(new ProfileChanged());
		assertEquals(defaultDeath, service.choose(Sound.DEATH).get());
		json = "{\"death\":[\"custom/custom.WAV\"]}";
		ConfigChanged change = new ConfigChanged();
		change.setGroup(CONFIG_GROUP);
		change.setKey(SOUND_OVERRIDE_POOLS_KEY);
		bus.post(change);
		assertEquals(custom, service.choose(Sound.DEATH).get());

		assertTrue(custom.delete());
		service.refreshFiles();
		assertEquals(defaultDeath, service.choose(Sound.DEATH).get());
		assertTrue(custom.createNewFile());
		service.refreshFiles();
		assertEquals(custom, service.choose(Sound.DEATH).get());
		verify(config, never()).setConfiguration(anyString(), anyString(), anyString());
	}

	@Test
	public void legacyCustomFolderReplacesDefaultsButAnExplicitCrossPoolChoiceWins() throws IOException
	{
		File legacy = new File(folder.newFolder("death", "custom"), "old.wav");
		assertTrue(legacy.createNewFile());
		service.refreshFiles();
		assertEquals(legacy, service.choose(Sound.DEATH).get());
		assertEquals(Set.of("death/old.wav"), service.getDefaultStorageKeys("death"));
		service.setOverrideFileNames("death", List.of("custom/custom.WAV"));
		assertEquals(custom, service.choose(Sound.DEATH).get());
		service.setOverrideFileNames("death", List.of("old.wav"));
		assertEquals("{}", json);
		assertEquals(legacy, service.choose(Sound.DEATH).get());
	}

	@Test
	public void normalizesLegacyActionsAndBareFileNamesWithoutLosingSharedRaidChoices()
	{
		json = "{\"toaPurpleChest\":[\"custom/custom.WAV\"],\"tobPurpleChest\":[\"death/death.wav\"],"
			+ "\"levelUp\":[\"LevelUpCompleted_r1.wav\"],\"unknown\":[\"x.wav\"]}";
		assertEquals(Set.of("custom/custom.WAV", "death/death.wav"), service.getOverrides().get("gettingpurple"));
		assertEquals(Set.of("levelup/LevelUpCompleted_r1.wav"), service.getOverrides().get("levelup"));
		assertFalse(service.choose(Sound.LEVEL_UP).isPresent());
		assertEquals(2, service.getOverrides().size());
	}

	@Test
	public void emptyDirectoriesAreRetriedIncludingCrossPoolOverrides() throws IOException
	{
		json = "{\"death\":[\"quest/later.wav\"]}";
		assertEquals(defaultDeath, service.choose(Sound.DEATH).get());
		assertTrue(service.choose(Sound.QUEST).isEmpty());
		File added = new File(folder.newFolder("quest"), "later.wav");
		assertTrue(added.createNewFile());
		assertEquals(added, service.choose(Sound.DEATH).get());
		assertEquals(added, service.choose(Sound.QUEST).get());
	}

	@Test
	public void switchingProfilesDuringAFileScanCancelsReplaceAll()
	{
		ConfigProfile other = mock(ConfigProfile.class);
		var apply = service.prepareImport("{}", true);
		when(config.getProfile()).thenReturn(other);
		json = "{\"quest\":[\"death/death.wav\"]}";
		bus.post(new ProfileChanged());
		service.refreshFiles();

		assertThrows(IllegalStateException.class, apply::get);
		assertEquals(Set.of("quest"), service.getOverrides().keySet());
		verify(config, never()).setConfiguration(anyString(), anyString(), anyString());
	}

	@Test
	public void switchingWhileTheImportIsSerializedCannotOverwriteAnotherProfile()
	{
		ConfigProfile other = mock(ConfigProfile.class);
		Gson gson = spy(new Gson());
		doAnswer(call -> {
			when(config.getProfile()).thenReturn(other);
			return "{}";
		}).when(gson).toJson(anyMap());
		var importing = new SoundOverrideService(config, gson, folder.getRoot());
		var apply = importing.prepareImport("{}", true);
		assertThrows(IllegalStateException.class, apply::get);
		verify(config, never()).setConfiguration(anyString(), anyString(), anyString());
	}

	@Test
	public void reloadingTheSameProfileDuringImportIsSafe()
	{
		var apply = service.prepareImport("{}", true);
		ConfigProfile reloaded = mock(ConfigProfile.class);
		when(reloaded.getId()).thenReturn(7L);
		when(config.getProfile()).thenReturn(reloaded);
		apply.get();
		assertEquals("{}", json);
	}

	@Test
	public void mergingDuringAPartialDownloadKeepsUnchangedAndPendingChoices() throws IOException
	{
		File pool = folder.newFolder("gettingpurple");
		File first = new File(pool, "GettingPurple_r1.wav");
		File second = new File(pool, "GettingPurple_r2.wav");
		assertTrue(first.createNewFile());
		service.refreshFiles();
		json = "{\"toaPurpleChest\":[\"GettingPurple_r2.wav\"],\"death\":[\"custom/away.wav\"]}";
		String pending = "gettingpurple/" + second.getName();
		var result = service.prepareImport("{\"quest\":[\"" + pending + "\"]}", false).get();
		assertEquals(0, result.getSkippedEntries());
		assertTrue(json.contains("custom/away.wav"));
		assertEquals(Set.of(pending), service.getOverrides().get("gettingpurple"));
		assertEquals(first, service.choose(Sound.GETTING_PURPLE).get());

		assertTrue(second.createNewFile());
		assertTrue(new File(custom.getParentFile(), "away.wav").createNewFile());
		service.refreshFiles();
		assertEquals(second, service.choose(Sound.GETTING_PURPLE).get());
		assertEquals(second, service.choose(Sound.QUEST).get());
		assertEquals("away.wav", service.choose(Sound.DEATH).get().getName());
	}

	@Test
	public void importMergesOrReplacesAndOnlyResolvesKnownIndexedFiles()
	{
		json = "{\"quest\":[\"death/death.wav\"]}";
		SoundOverrideService.ImportResult result = service.prepareImport(
			"{\"levelUp\":[\"custom/custom.WAV\",\"custom/custom.WAV\",\"custom/other.wav\",\"../bad.wav\","
			+ "\"custom/folder/test.wav\",\"death/bad\\\\name.wav\",null,\"\",\"custom/other.mp3\"],\"bogus\":[\"x.wav\"]}", false).get();
		assertEquals(1, result.getImportedActions());
		assertEquals(1, result.getSkippedActions());
		assertEquals(Set.of("custom/custom.WAV"), service.getOverrides().get("levelup"));
		assertEquals(defaultDeath, service.choose(Sound.QUEST).get());
		String exported = service.exportOverridesAsJson();
		assertThrows(JsonSyntaxException.class, () -> service.prepareImport("{", true).get());
		assertEquals(exported, service.exportOverridesAsJson());
		service.prepareImport("{\"death\":[\"custom/custom.WAV\"]}", true).get();
		assertEquals(Set.of("death"), service.getOverrides().keySet());
		service.clearOverrideFileNames("death");
		assertTrue(service.getOverrides().isEmpty());
		service.prepareImport(exported, true).get();
		assertEquals(exported, service.exportOverridesAsJson());
	}

	@Test
	public void pickerPutsDefaultsFirstAndDistinguishesDuplicateLabels() throws IOException
	{
		File dir = custom.getParentFile();
		assertTrue(new File(dir, "big_hit.wav").createNewFile());
		assertTrue(new File(dir, "big-hit.wav").createNewFile());
		assertTrue(new File(dir, "ignore.mp3").createNewFile());
		assertTrue(new File(dir, "folder.wav").mkdir());
		service.refreshFiles();
		List<SoundOverrideOption> options = service.getAllSoundOptions("death");
		assertTrue(options.get(0).isDefaultForAction());
		assertEquals(defaultDeath, options.get(0).getFile());
		assertEquals(Set.of("Death", "Custom", "Big Hit (big_hit.wav)", "Big Hit (big-hit.wav)"),
			options.stream().map(SoundOverrideOption::getDisplayLabel).collect(Collectors.toSet()));
	}
}
