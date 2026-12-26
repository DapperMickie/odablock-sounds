package com.github.dappermickie.odablock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.RuneLite;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Slf4j
public abstract class SoundFileManager
{

	private static final File DOWNLOAD_DIR = new File(RuneLite.RUNELITE_DIR.getPath() + File.separator + "odablock-sounds");
	public static final String CUSTOM_DIRECTORY = "custom";
	private static final File CUSTOM_DIR = new File(DOWNLOAD_DIR, CUSTOM_DIRECTORY);
	private static final String DELETE_WARNING_FILENAME = "EXTRA_FILES_WILL_BE_DELETED_BUT_FOLDERS_WILL_REMAIN";
	private static final String SOUNDVERSION_FILENAME = "SOUNDVERSION";
	private static final File DELETE_WARNING_FILE = new File(DOWNLOAD_DIR, DELETE_WARNING_FILENAME);
	private static final HttpUrl RAW_GITHUB = HttpUrl.parse("https://raw.githubusercontent.com/dappermickie/odablock-sounds/sounds-v3");

	static final List<String> BARROWS_FACE_FILES = List.of(
		"oda_face_1.png", "oda_face_2.png", "oda_face_3.png", "oda_face_5.png",
		"oda_face_6.png", "oda_face_7.png", "torvesta_face.png");

	private static volatile boolean isUpdating = false;

	public static File getDownloadDirectory()
	{
		return DOWNLOAD_DIR;
	}

	@SuppressWarnings("ResultOfMethodCallIgnored")
	public static void ensureDownloadDirectoryExists()
	{
		if (!DOWNLOAD_DIR.exists())
		{
			DOWNLOAD_DIR.mkdirs();
		}
		if (!CUSTOM_DIR.exists())
		{
			CUSTOM_DIR.mkdirs();
		}
		try
		{
			DELETE_WARNING_FILE.createNewFile();
		}
		catch (IOException ignored)
		{
		}
	}

	public static synchronized void downloadAllMissingSounds(final OkHttpClient okHttpClient)
	{
		ensureDownloadDirectoryExists();
		downloadAllMissingSounds(okHttpClient, DOWNLOAD_DIR.toPath());
	}

	static void downloadAllMissingSounds(OkHttpClient okHttpClient, Path directory)
	{
		int latestVersion = getLatestVersion(okHttpClient, RAW_GITHUB.newBuilder()
			.addPathSegment(SOUNDVERSION_FILENAME).build());
		if (latestVersion < 0)
		{
			return;
		}

		boolean refresh = latestVersion != getCurrentVersion(directory);
		isUpdating = true;
		try
		{
			boolean complete = true;
			for (Sound sound : Sound.values())
			{
				for (String fileName : sound.getFileNames())
				{
					Path destination = directory.resolve(sound.getDirectory()).resolve(fileName);
					if (refresh || !isValidWav(destination))
					{
						// Continue the catalog even if an individual file is unavailable.
						complete &= downloadAsset(sound.getDirectory(), fileName, destination, okHttpClient, false);
					}
				}
			}
			if (complete)
			{
				writeLatestVersion(directory, latestVersion);
			}
		}
		finally
		{
			isUpdating = false;
		}
	}

	private static int getCurrentVersion(Path directory)
	{
		try
		{
			return Integer.parseInt(Files.readString(directory.resolve(SOUNDVERSION_FILENAME)).trim());
		}
		catch (IOException | NumberFormatException e)
		{
			return -1;
		}
	}

	private static int getLatestVersion(OkHttpClient okHttpClient, HttpUrl versionUrl)
	{
		try (Response res = okHttpClient.newCall(new Request.Builder().url(versionUrl).build()).execute())
		{
			if (res.isSuccessful() && res.body() != null)
			{
				return Integer.parseInt(res.body().string().trim());
			}
		}
		catch (IOException | NumberFormatException e)
		{
			log.warn("Odablock Plugin could not download sound version", e);
		}
		return -1;
	}

	public static void downloadMissingBarrowsFaces(OkHttpClient okHttpClient)
	{
		downloadMissingBarrowsFaces(okHttpClient, DOWNLOAD_DIR.toPath());
	}

	static void downloadMissingBarrowsFaces(OkHttpClient okHttpClient, Path directory)
	{
		for (String name : BARROWS_FACE_FILES)
		{
			Path destination = directory.resolve("odafaces").resolve(name);
			if (!isValidImage(destination))
			{
				downloadAsset("odafaces", name, destination, okHttpClient, true);
			}
		}
	}

	private static boolean isValidImage(Path path)
	{
		try
		{
			return javax.imageio.ImageIO.read(path.toFile()) != null;
		}
		catch (IOException e)
		{
			return false;
		}
	}

	private static boolean downloadAsset(String directory, String name, Path destination,
		OkHttpClient okHttpClient, boolean image)
	{
		HttpUrl soundUrl = RAW_GITHUB.newBuilder().addPathSegment(directory).addPathSegment(name).build();
		Path temporary = null;
		try (Response res = okHttpClient.newCall(new Request.Builder().url(soundUrl).build()).execute())
		{
			if (!res.isSuccessful() || res.body() == null)
			{
				log.warn("Could not download {} (HTTP {})", name, res.code());
				return false;
			}
			Files.createDirectories(destination.getParent());
			temporary = Files.createTempFile(destination.getParent(), "download-", ".tmp");
			Files.copy(res.body().byteStream(), temporary, StandardCopyOption.REPLACE_EXISTING);
			if (image ? !isValidImage(temporary) : !isValidWav(temporary))
			{
				log.warn("Downloaded file is not a valid {}: {}", image ? "image" : "WAV", name);
				return false;
			}
			// Keep working audio intact until its replacement has downloaded successfully.
			Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
			return true;
		}
		catch (IOException e)
		{
			log.warn("Odablock Plugin could not download {}", name, e);
			return false;
		}
		finally
		{
			if (temporary != null)
			{
				try
				{
					Files.deleteIfExists(temporary);
				}
				catch (IOException e)
				{
					log.debug("Could not remove temporary sound download", e);
				}
			}
		}
	}

	private static boolean isValidWav(Path path)
	{
		try
		{
			return javax.sound.sampled.AudioFileFormat.Type.WAVE.equals(
				javax.sound.sampled.AudioSystem.getAudioFileFormat(path.toFile()).getType());
		}
		catch (IOException | javax.sound.sampled.UnsupportedAudioFileException e)
		{
			return false;
		}
	}

	public static int getSoundVersion() throws IOException
	{
		File soundVersionFile = new File(DOWNLOAD_DIR, SOUNDVERSION_FILENAME);
		String soundVersionContent = Files.readString(soundVersionFile.toPath());
		return Integer.parseInt(soundVersionContent.trim());
	}

	public static boolean getIsUpdating()
	{
		return isUpdating;
	}

	private static void writeLatestVersion(Path directory, int version)
	{
		try
		{
			Files.writeString(directory.resolve(SOUNDVERSION_FILENAME), Integer.toString(version));
		}
		catch (IOException e)
		{
			log.warn("Couldn't write latest sound version", e);
		}
	}
}
