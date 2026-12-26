package com.github.dappermickie.odablock.overrides;

import com.github.dappermickie.odablock.SoundFileManager;
import java.io.File;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** A single scan, shared by playback and the picker. Never resolve imported strings as paths. */
final class SoundLibrary
{
	static final SoundLibrary EMPTY = new SoundLibrary();
	private final Map<String, List<File>> byDirectory = new TreeMap<>();
	private final Map<String, File> byKey = new HashMap<>();

	private SoundLibrary()
	{
	}

	SoundLibrary(File root)
	{
		for (String directory : SoundPools.allDirectories())
		{
			index(root, directory);
		}
		index(root, SoundFileManager.CUSTOM_DIRECTORY);
	}

	static List<File> readFiles(File root, String directory)
	{
		File folder = new File(root, directory);
		// Per-action custom folders have always replaced the entire default pool.
		File[] files = new File(folder, SoundFileManager.CUSTOM_DIRECTORY).listFiles(SoundLibrary::isSoundFile);
		if (files == null || files.length == 0)
		{
			files = folder.listFiles(SoundLibrary::isSoundFile);
		}
		return files == null ? List.of() : List.of(files);
	}

	private void index(File root, String directory)
	{
		List<File> files = readFiles(root, directory);
		if (files.isEmpty())
		{
			return;
		}
		byDirectory.put(directory, files);
		for (File file : files)
		{
			byKey.put(directory + "/" + file.getName(), file);
		}
	}

	private static boolean isSoundFile(File file)
	{
		return file.getName().toLowerCase(Locale.ROOT).endsWith(".wav") && file.isFile();
	}

	List<File> files(String directory)
	{
		return byDirectory.getOrDefault(directory, List.of());
	}

	File find(String key)
	{
		return byKey.get(key);
	}

	List<SoundOverrideOption> optionsFor(String poolDirectory)
	{
		List<SoundOverrideOption> options = new ArrayList<>();

		for (String directory : byDirectory.keySet())
		{
			List<File> filesInDir = byDirectory.get(directory);
			Map<String, List<File>> filesByLabel = new LinkedHashMap<>();
			for (File file : filesInDir)
			{
				String normalized = SoundLabelNormalizer.normalize(file.getName());
				filesByLabel.computeIfAbsent(normalized, ignored -> new ArrayList<>()).add(file);
			}

			boolean isDefaultDir = directory.equals(poolDirectory);

			for (Map.Entry<String, List<File>> entry : filesByLabel.entrySet())
			{
				String normalizedLabel = entry.getKey();
				List<File> files = entry.getValue();
				boolean hasDuplicates = files.size() > 1;
				files.sort((left, right) -> left.getName().toLowerCase(Locale.ENGLISH)
					.compareTo(right.getName().toLowerCase(Locale.ENGLISH)));

				for (File file : files)
				{
					String displayLabel = hasDuplicates
						? normalizedLabel + " (" + file.getName() + ")"
						: normalizedLabel;
					options.add(new SoundOverrideOption(
						directory,
						file.getName(),
						displayLabel,
						file,
						isDefaultDir
					));
				}
			}
		}

		Collator collator = SoundPools.displayOrder();
		options.sort((left, right) -> {
			if (left.isDefaultForAction() != right.isDefaultForAction())
			{
				return left.isDefaultForAction() ? -1 : 1;
			}
			return collator.compare(left.getDisplayLabel(), right.getDisplayLabel());
		});
		return options;
	}
}
