package com.github.dappermickie.odablock.overrides;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundFileManager;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;

@Singleton
@Slf4j
public class SoundOverrideService
{
	private static final Type POOLS_TYPE = new TypeToken<Map<String, List<String>>>() {}.getType();

	private final ConfigManager configManager;
	private final Gson gson;
	private final File root;
	private final Object scanLock = new Object();
	private volatile SoundLibrary library = SoundLibrary.EMPTY;
	private volatile Snapshot cached;

	@Inject
	public SoundOverrideService(ConfigManager configManager, Gson gson)
	{
		this(configManager, gson, SoundFileManager.getDownloadDirectory());
	}

	SoundOverrideService(ConfigManager configManager, Gson gson, File root)
	{
		this.configManager = configManager;
		this.gson = gson;
		this.root = root;
	}

	public boolean hasIndex()
	{
		return library != SoundLibrary.EMPTY;
	}

	/** Called on a worker. Playback can keep using the previous complete index during a scan. */
	public void refreshFiles()
	{
		synchronized (scanLock)
		{
			SoundLibrary next = new SoundLibrary(root);
			synchronized (this)
			{
				library = next;
				cached = null;
			}
		}
	}

	public Optional<File> choose(Sound action)
	{
		// A cue can arrive before the first startup download finishes (including offline).
		if (!hasIndex())
		{
			refreshFiles();
		}
		Snapshot snapshot = current();
		// The old cache retried empty directories. Only probe those, and only on a worker.
		for (String directory : snapshot.missing.getOrDefault(action, Set.of()))
		{
			if (!SoundLibrary.readFiles(root, directory).isEmpty())
			{
				refreshFiles();
				snapshot = current();
				break;
			}
		}
		List<File> choices = snapshot.choices.get(action);
		if (choices.isEmpty())
		{
			return Optional.empty();
		}
		return Optional.of(choices.get(ThreadLocalRandom.current().nextInt(choices.size())));
	}

	public Map<String, Set<String>> getOverrides()
	{
		return current().keys;
	}

	public Set<String> getDefaultStorageKeys(String directory)
	{
		return defaults(current().files, directory);
	}

	private static Set<String> defaults(SoundLibrary files, String directory)
	{
		Set<String> keys = new LinkedHashSet<>();
		for (File file : files.files(directory))
		{
			keys.add(directory + "/" + file.getName());
		}
		return keys;
	}

	public List<SoundOverrideOption> getAllSoundOptions(String directory)
	{
		return current().files.optionsFor(directory);
	}

	public synchronized void setOverrideFileNames(String directory, Collection<String> keys)
	{
		if (!SoundPools.isKnown(directory))
		{
			return;
		}
		long target = profileId();
		Set<String> selected = sanitize(library, directory, keys);
		if (selected.equals(defaults(library, directory)))
		{
			selected.clear();
		}
		save(target, Map.of(directory, selected), false);
	}

	public void clearOverrideFileNames(String directory)
	{
		setOverrideFileNames(directory, List.of());
	}

	public String exportOverridesAsJson()
	{
		return gson.toJson(getOverrides());
	}

	/** Bind the import to the profile active at the click, before the asynchronous file scan. */
	public Supplier<ImportResult> prepareImport(String json, boolean replaceAll)
	{
		long target = profileId();
		return () -> importOverrides(target, json, replaceAll);
	}

	private synchronized ImportResult importOverrides(long target, String json, boolean replaceAll)
	{
		Map<String, List<String>> incoming = gson.fromJson(json, POOLS_TYPE);
		if (incoming == null)
		{
			throw new JsonSyntaxException("Expected an object containing sound overrides.");
		}

		Map<String, Set<String>> changes = new LinkedHashMap<>();
		int imported = 0;
		int skipped = 0;
		int skippedEntries = 0;
		for (Map.Entry<String, List<String>> entry : incoming.entrySet())
		{
			String directory = SoundPools.normalizePoolKey(entry.getKey());
			if (!SoundPools.isKnown(directory))
			{
				skipped++;
				continue;
			}
			List<String> values = entry.getValue();
			Set<String> keys = sanitize(library, directory, values);
			if (values != null)
			{
				skippedEntries += values.size() - keys.size();
			}
			changes.put(directory, keys);
			imported++;
		}
		save(target, changes, replaceAll);
		return new ImportResult(imported, skipped, skippedEntries);
	}

	private long profileId()
	{
		synchronized (configManager)
		{
			return configManager.getProfile().getId();
		}
	}

	private void save(long target, Map<String, Set<String>> changes, boolean replaceAll)
	{
		// A partial scan cannot tell us which other saved choices should be deleted.
		Map<String, List<String>> stored = replaceAll ? new LinkedHashMap<>() : readStored();
		stored.keySet().removeIf(key -> changes.containsKey(SoundPools.normalizePoolKey(key)));
		changes.forEach((directory, keys) -> {
			if (!keys.isEmpty())
			{
				stored.put(directory, List.copyOf(keys));
			}
		});
		String json = gson.toJson(stored);
		// ConfigManager.switchProfile swaps the profile and its data under this monitor.
		synchronized (configManager)
		{
			if (configManager.getProfile().getId() != target)
			{
				throw new IllegalStateException("Profile changed. Check the active profile and try again.");
			}
			configManager.setConfiguration(OdablockConfig.CONFIG_GROUP, OdablockConfig.SOUND_OVERRIDE_POOLS_KEY, json);
		}
		invalidate();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (OdablockConfig.CONFIG_GROUP.equals(event.getGroup())
			&& OdablockConfig.SOUND_OVERRIDE_POOLS_KEY.equals(event.getKey()))
		{
			invalidate();
		}
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		invalidate();
	}

	public synchronized void invalidate()
	{
		cached = null;
	}

	private Snapshot current()
	{
		Snapshot snapshot = cached;
		return snapshot != null ? snapshot : load();
	}

	// Do not write to the profile when playing or browsing during a partial download.
	private synchronized Snapshot load()
	{
		if (cached == null)
		{
			cached = new Snapshot(library, activeKeys());
		}
		return cached;
	}

	private Map<String, List<String>> readStored()
	{
		String json = configManager.getConfiguration(OdablockConfig.CONFIG_GROUP, OdablockConfig.SOUND_OVERRIDE_POOLS_KEY);
		if (json != null && !json.isBlank())
		{
			try
			{
				Map<String, List<String>> stored = gson.fromJson(json, POOLS_TYPE);
				if (stored != null)
				{
					return stored;
				}
			}
			catch (JsonSyntaxException e)
			{
				log.warn("Ignoring malformed sound overrides", e);
			}
		}
		return new LinkedHashMap<>();
	}

	private Map<String, Set<String>> activeKeys()
	{
		Map<String, Set<String>> pools = new LinkedHashMap<>();
		readStored().forEach((key, values) -> {
			String directory = SoundPools.normalizePoolKey(key);
			if (SoundPools.isKnown(directory))
			{
				Set<String> keys = sanitize(library, directory, values);
				if (!keys.isEmpty())
				{
					pools.computeIfAbsent(directory, ignored -> new LinkedHashSet<>()).addAll(keys);
				}
			}
		});
		pools.replaceAll((directory, keys) -> Collections.unmodifiableSet(keys));
		return Collections.unmodifiableMap(pools);
	}

	private static Set<String> sanitize(SoundLibrary files, String directory, Collection<String> values)
	{
		Set<String> keys = new LinkedHashSet<>();
		if (values == null)
		{
			return keys;
		}
		for (String value : values)
		{
			if (value == null)
			{
				continue;
			}
			int split = value.indexOf('/');
			// Old exports only stored the filename of a sound from the action's own folder.
			String source = split < 0 ? directory : value.substring(0, split).trim();
			String name = value.substring(split + 1).trim();
			boolean custom = SoundFileManager.CUSTOM_DIRECTORY.equals(source);
			if ((!custom && !SoundPools.isKnown(source)) || name.contains("/") || name.contains("\\")
				|| !name.toLowerCase(Locale.ROOT).endsWith(".wav"))
			{
				continue;
			}
			String key = source + "/" + name;
			// A published recording may still be downloading even when its siblings are present.
			if (files.find(key) != null || SoundPools.isPublished(source, name)
				|| (!custom && files.files(source).isEmpty()))
			{
				keys.add(key);
			}
		}
		return keys;
	}

	private static final class Snapshot
	{
		private final SoundLibrary files;
		private final Map<String, Set<String>> keys;
		private final Map<Sound, List<File>> choices = new EnumMap<>(Sound.class);
		private final Map<Sound, Set<String>> missing = new EnumMap<>(Sound.class);

		private Snapshot(SoundLibrary files, Map<String, Set<String>> keys)
		{
			this.files = files;
			this.keys = keys;
			for (Sound action : Sound.values())
			{
				String directory = action.getDirectory();
				List<File> resolved = new ArrayList<>();
				for (String key : keys.getOrDefault(directory, Set.of()))
				{
					File file = files.find(key);
					if (file != null)
					{
						resolved.add(file);
					}
					else
					{
						String source = key.substring(0, key.indexOf('/'));
						if (files.files(source).isEmpty())
						{
							missing.computeIfAbsent(action, ignored -> new LinkedHashSet<>()).add(source);
						}
					}
				}
				List<File> pool = resolved.isEmpty() ? files.files(directory) : resolved;
				choices.put(action, pool);
				if (pool.isEmpty())
				{
					missing.computeIfAbsent(action, ignored -> new LinkedHashSet<>()).add(directory);
				}
			}
		}
	}

	@Value
	public static class ImportResult
	{
		int importedActions;
		int skippedActions;
		int skippedEntries;
	}
}
