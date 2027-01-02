package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.audio.AudioPlayer;

/** Event handlers submit actions. All file selection and audio work runs on RuneLite's executor. */
@Singleton
@Slf4j
public class SoundEngine
{
	private final ScheduledExecutorService executor;
	private final OdablockConfig config;
	private final SoundOverrideService overrides;
	private final AudioPlayer audioPlayer;
	private final ManagedTrack track;
	private volatile Object session;

	@Inject
	public SoundEngine(ScheduledExecutorService executor, OdablockConfig config,
		SoundOverrideService overrides, AudioPlayer audioPlayer, ManagedTrack track)
	{
		this.executor = executor;
		this.config = config;
		this.overrides = overrides;
		this.audioPlayer = audioPlayer;
		this.track = track;
	}

	public void startUp()
	{
		session = new Object();
	}

	public void close()
	{
		session = null;
		stopManagedClip();
	}

	public void play(Sound action)
	{
		executor.execute(playback(() -> select(action)));
	}

	public Future<?> play(Sound action, Duration delay)
	{
		return executor.schedule(playback(() -> select(action)), delay.toMillis(), TimeUnit.MILLISECONDS);
	}

	public void preview(File file)
	{
		if (file != null)
		{
			executor.execute(playback(() -> file));
		}
	}

	private Runnable playback(Supplier<File> source)
	{
		Object request = session;
		return () -> {
			if (!isActive(request) || config.announcementVolume() <= 0)
			{
				return;
			}
			File file = source.get();
			int volume = config.announcementVolume();
			if (file == null || volume <= 0 || !isActive(request))
			{
				return;
			}
			try
			{
				audioPlayer.play(file, gain(volume));
			}
			catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException e)
			{
				log.warn("Failed to play Odablock sound {}", file.getName(), e);
			}
		};
	}

	public void playManagedClip(Sound action)
	{
		Object active = session;
		long request = track.request();
		executor.execute(() -> {
			if (!isActive(active) || !track.isCurrent(request) || config.announcementVolume() <= 0)
			{
				return;
			}
			File file = select(action);
			if (file != null)
			{
				track.play(file, request);
			}
		});
	}

	public void stopManagedClip()
	{
		track.stop();
	}

	private boolean isActive(Object request)
	{
		return request != null && request == session && !SoundFileManager.getIsUpdating();
	}

	private File select(Sound action)
	{
		File file = overrides.choose(action).orElse(null);
		if (file == null)
		{
			log.warn("No audio file available for {}", action.getDisplayName());
		}
		return file;
	}

	static float gain(int volume)
	{
		return 20f * (float) Math.log10(volume / 100f);
	}
}
