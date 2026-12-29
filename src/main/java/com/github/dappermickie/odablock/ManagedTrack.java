package com.github.dappermickie.odablock;

import java.io.File;
import java.io.IOException;
import javax.inject.Inject;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import lombok.extern.slf4j.Slf4j;

/** The in-game music controls own one stoppable track, separate from one-shot cues. */
@Slf4j
class ManagedTrack
{
	private final OdablockConfig config;
	private Clip playing;
	private long latest;

	@Inject
	ManagedTrack(OdablockConfig config)
	{
		this.config = config;
	}

	synchronized long request()
	{
		return ++latest;
	}

	synchronized boolean isCurrent(long request)
	{
		return request == latest;
	}

	void stop()
	{
		Clip previous;
		synchronized (this)
		{
			++latest;
			previous = playing;
			playing = null;
		}
		close(previous);
	}

	void play(File file, long request)
	{
		Clip clip = null;
		boolean started = false;
		try (AudioInputStream stream = AudioSystem.getAudioInputStream(file))
		{
			clip = AudioSystem.getClip();
			clip.open(stream);
			Clip opened = clip;
			clip.addLineListener(event -> {
				if (event.getType() == LineEvent.Type.STOP)
				{
					finished(opened);
				}
			});

			Clip previous;
			synchronized (this)
			{
				// Stop, mute, shutdown or another selection may arrive during decoding.
				int volume = config.announcementVolume();
				if (!isCurrent(request) || volume <= 0 || SoundFileManager.getIsUpdating())
				{
					return;
				}
				setGain(clip, SoundEngine.gain(volume));
				previous = playing;
				playing = clip;
				try
				{
					clip.start();
				}
				catch (RuntimeException e)
				{
					playing = previous;
					throw e;
				}
				started = true;
			}
			close(previous);
		}
		catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException | IllegalStateException e)
		{
			log.warn("Failed to play managed Odablock sound {}", file.getName(), e);
		}
		finally
		{
			if (!started && clip != null)
			{
				clip.close();
			}
		}
	}

	private void finished(Clip clip)
	{
		synchronized (this)
		{
			if (playing != clip)
			{
				return;
			}
			playing = null;
		}
		clip.close();
	}

	private static void close(Clip clip)
	{
		if (clip != null)
		{
			clip.stop();
			clip.close();
		}
	}

	private static void setGain(Clip clip, float gain)
	{
		if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN))
		{
			FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
			control.setValue(Math.max(control.getMinimum(), Math.min(control.getMaximum(), gain)));
		}
	}
}
