package com.github.dappermickie.odablock;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class SoundFileManagerTest
{
	private static final String BASE = "https://raw.githubusercontent.com/dappermickie/odablock-sounds/sounds-v3/";
	private static final String VERSION = "SOUNDVERSION";

	@Rule
	public final TemporaryFolder folder = new TemporaryFolder();
	private final List<String> requests = new ArrayList<>();
	private final List<String> assets = new ArrayList<>();
	private Path root;
	private OkHttpClient http;
	private String broken;
	private String version = "9";

	@Before
	public void setUp() throws IOException
	{
		root = folder.getRoot().toPath();
		for (Sound sound : Sound.values())
		{
			assertFalse(sound.getFileNames().isEmpty());
			for (String fileName : sound.getFileNames())
			{
				assets.add(sound.getDirectory() + "/" + fileName);
			}
		}
		assertEquals("duplicate download path", assets.size(), new HashSet<>(assets).size());

		byte[] wav = silentWav();
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), "png", png);
		http = new OkHttpClient.Builder().addInterceptor(chain -> {
			Request request = chain.request();
			String url = request.url().toString();
			assertEquals("GET", request.method());
			assertTrue(url, url.startsWith(BASE));
			String path = url.substring(BASE.length());
			requests.add(path);
			byte[] body = path.endsWith(".png") ? png.toByteArray() : wav;
			if (VERSION.equals(path))
			{
				body = version.getBytes(StandardCharsets.UTF_8);
			}
			else
			{
				assertTrue(SoundFileManager.getIsUpdating() || path.startsWith("odafaces/"));
			}
			return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
				.code(200).message("OK")
				.body(ResponseBody.create(null, path.equals(broken) ? new byte[0] : body)).build();
		}).build();
	}

	@Test
	public void firstInstallThenRepairOnlyMissingOrInvalidFiles() throws IOException
	{
		download();
		assertEquals(assets, requests.subList(1, requests.size()));
		assertEquals("9", Files.readString(root.resolve(VERSION)));
		download();
		assertEquals(List.of(VERSION), requests);

		Files.delete(root.resolve(assets.get(0)));
		Files.writeString(root.resolve(assets.get(1)), "not a wave");
		download();
		assertEquals(List.of(VERSION, assets.get(0), assets.get(1)), requests);
		download();
		assertEquals(List.of(VERSION), requests);
	}

	@Test
	public void refreshPreservesUserFilesAndRetriesAnIncompleteVersion() throws IOException
	{
		Path custom = Files.createDirectories(root.resolve("custom")).resolve("mine.wav");
		Path legacy = Files.createDirectories(root.resolve("death/custom")).resolve("old.wav");
		Files.writeString(custom, "custom");
		Files.writeString(legacy, "legacy");
		download();

		broken = assets.get(1);
		byte[] original = Files.readAllBytes(root.resolve(broken));
		version = "10";
		download();
		assertEquals(assets, requests.subList(1, requests.size()));
		assertArrayEquals(original, Files.readAllBytes(root.resolve(broken)));
		assertEquals("9", Files.readString(root.resolve(VERSION)));
		try (var files = Files.walk(root))
		{
			assertFalse(files.anyMatch(path -> path.toString().endsWith(".tmp")));
		}
		broken = null;
		download();
		assertEquals("10", Files.readString(root.resolve(VERSION)));
		assertEquals("custom", Files.readString(custom));
		assertEquals("legacy", Files.readString(legacy));

		version = "unavailable";
		download();
		assertEquals(List.of(VERSION), requests);
		assertEquals("10", Files.readString(root.resolve(VERSION)));
	}

	@Test
	public void facesAreRepairedIndependentlyOfSoundVersion() throws IOException
	{
		Path faces = Files.createDirectories(root.resolve("odafaces"));
		Files.writeString(faces.resolve("custom_face_1.png"), "mine");
		SoundFileManager.downloadMissingBarrowsFaces(http, root);
		assertEquals(List.of("odafaces/oda_face_1.png", "odafaces/oda_face_2.png", "odafaces/oda_face_3.png",
			"odafaces/oda_face_5.png", "odafaces/oda_face_6.png", "odafaces/oda_face_7.png",
			"odafaces/torvesta_face.png"), requests);
		requests.clear();
		Files.writeString(faces.resolve("oda_face_3.png"), "broken");
		SoundFileManager.downloadMissingBarrowsFaces(http, root);
		assertEquals(List.of("odafaces/oda_face_3.png"), requests);
		assertEquals("mine", Files.readString(faces.resolve("custom_face_1.png")));
	}

	private void download()
	{
		requests.clear();
		SoundFileManager.downloadAllMissingSounds(http, root);
		assertEquals(VERSION, requests.get(0));
		assertFalse(SoundFileManager.getIsUpdating());
	}

	private static byte[] silentWav() throws IOException
	{
		AudioFormat format = new AudioFormat(8000, 8, 1, false, false);
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		try (AudioInputStream input = new AudioInputStream(new ByteArrayInputStream(new byte[8]), format, 8))
		{
			AudioSystem.write(input, AudioFileFormat.Type.WAVE, buffer);
		}
		return buffer.toByteArray();
	}
}
