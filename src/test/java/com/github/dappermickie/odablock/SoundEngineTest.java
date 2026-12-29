package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import java.io.File;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.runelite.client.audio.AudioPlayer;
import org.junit.Before;
import org.junit.Test;

import static org.mockito.Mockito.*;

public class SoundEngineTest
{
	private final ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final SoundOverrideService overrides = mock(SoundOverrideService.class);
	private final AudioPlayer player = mock(AudioPlayer.class);
	private final ManagedTrack track = mock(ManagedTrack.class);
	private final SoundEngine engine = new SoundEngine(executor, config, overrides, player, track);
	private final File file = new File("local.wav");
	private final Deque<Runnable> tasks = new ArrayDeque<>();

	@Before
	public void start()
	{
		doAnswer(call -> {
			tasks.add(call.getArgument(0));
			return null;
		}).when(executor).execute(any());
		when(config.announcementVolume()).thenReturn(50);
		when(overrides.choose(any())).thenReturn(Optional.of(file));
		engine.startUp();
	}

	@Test
	public void selectionRunsOnTheWorkerAndPreviewSkipsSelection() throws Exception
	{
		File preview = new File("preview.wav");
		engine.play(Sound.RUBY_PROC);
		engine.preview(preview);
		verifyNoInteractions(overrides, player);
		tasks.remove().run();
		verify(overrides).choose(Sound.RUBY_PROC);
		verify(player).play(eq(file), org.mockito.AdditionalMatchers.eq(-6.0206f, .0001f));
		when(config.announcementVolume()).thenReturn(100);
		tasks.remove().run();
		verify(player).play(preview, 0f);
		verifyNoMoreInteractions(overrides);
	}

	@Test
	public void delayedAndQueuedPlaybackCannotEscapeItsSession()
	{
		engine.play(Sound.RUBY_PROC, Duration.ofMillis(1200));
		engine.preview(file);
		engine.close();
		engine.startUp();
		var delayed = org.mockito.ArgumentCaptor.forClass(Runnable.class);
		verify(executor).schedule(delayed.capture(), eq(1200L), eq(TimeUnit.MILLISECONDS));
		delayed.getValue().run();
		tasks.remove().run();
		verifyNoInteractions(overrides, player);
	}

	@Test
	public void muteAndMissingFilesAreSilent()
	{
		when(config.announcementVolume()).thenReturn(0);
		engine.play(Sound.RUBY_PROC);
		tasks.remove().run();
		verifyNoInteractions(overrides);
		when(config.announcementVolume()).thenReturn(10);
		when(overrides.choose(Sound.RUBY_PROC)).thenReturn(Optional.empty());
		engine.play(Sound.RUBY_PROC);
		tasks.remove().run();
		verifyNoInteractions(player);
	}

	@Test
	public void shutdownWhileSelectingAFileCancelsPlayback()
	{
		when(overrides.choose(Sound.RUBY_PROC)).thenAnswer(call -> {
			engine.close();
			return Optional.of(file);
		});
		engine.play(Sound.RUBY_PROC);
		tasks.remove().run();
		verifyNoInteractions(player);
	}

	@Test
	public void supersededTracksDoNotEvenSelectAFile()
	{
		when(track.request()).thenReturn(1L, 2L);
		when(track.isCurrent(2)).thenReturn(true);
		engine.playManagedClip(Sound.WARRIOR);
		engine.playManagedClip(Sound.WARRIOR);
		tasks.removeLast().run();
		tasks.remove().run();
		verify(overrides).choose(Sound.WARRIOR);
		verify(track).play(file, 2L);
		engine.close();
		verify(track).stop();
	}
}
