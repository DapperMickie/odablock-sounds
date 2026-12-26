package com.github.dappermickie.odablock;

import java.io.File;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.*;

public class ManagedTrackTest
{
	private final File file = new File("track.wav");
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final ManagedTrack track = new ManagedTrack(config);
	private final Clip clip = mock(Clip.class);
	private final AudioInputStream stream = mock(AudioInputStream.class);
	private MockedStatic<AudioSystem> audio;

	@Before
	public void open()
	{
		when(config.announcementVolume()).thenReturn(50);
		audio = mockStatic(AudioSystem.class);
		audio.when(() -> AudioSystem.getAudioInputStream(file)).thenReturn(stream);
		audio.when(AudioSystem::getClip).thenReturn(clip);
	}

	@After
	public void close()
	{
		audio.close();
	}

	@Test
	public void stopWhileDecodingClosesWithoutStarting() throws Exception
	{
		doAnswer(call -> {
			track.stop();
			return null;
		}).when(clip).open(stream);
		track.play(file, track.request());
		verify(clip, never()).start();
		verify(clip).close();
		verify(stream).close();
	}

	@Test
	public void muteWhileDecodingIsRespected() throws Exception
	{
		doAnswer(call -> {
			when(config.announcementVolume()).thenReturn(0);
			return null;
		}).when(clip).open(stream);
		track.play(file, track.request());
		verify(clip, never()).start();
		verify(clip).close();
	}

	@Test
	public void replacingAndFinishingCloseOnlyTheCorrectClip()
	{
		Clip next = mock(Clip.class);
		audio.when(AudioSystem::getClip).thenReturn(clip, next);
		track.play(file, track.request());
		track.play(file, track.request());
		verify(clip).start();
		verify(clip).stop();
		verify(next).start();

		// A mixer can deliver the previous track's STOP after the replacement has started.
		finish(clip);
		verify(clip).close();
		verify(next, never()).close();
		finish(next);
		track.stop();
		verify(next).close();
		verify(next, never()).stop();
	}

	@Test
	public void gainIsClampedToTheMixerRange()
	{
		FloatControl gain = mock(FloatControl.class);
		when(clip.isControlSupported(FloatControl.Type.MASTER_GAIN)).thenReturn(true);
		when(clip.getControl(FloatControl.Type.MASTER_GAIN)).thenReturn(gain);
		when(gain.getMinimum()).thenReturn(-4f);
		when(gain.getMaximum()).thenReturn(4f);
		track.play(file, track.request());
		verify(gain).setValue(-4f);
		track.stop();
		verify(clip).stop();
		verify(clip).close();
	}

	private void finish(Clip target)
	{
		ArgumentCaptor<LineListener> listener = ArgumentCaptor.forClass(LineListener.class);
		verify(target).addLineListener(listener.capture());
		listener.getValue().update(new LineEvent(target, LineEvent.Type.STOP, 0));
	}
}
