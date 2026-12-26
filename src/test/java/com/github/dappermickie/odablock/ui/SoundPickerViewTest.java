package com.github.dappermickie.odablock.ui;

import com.github.dappermickie.odablock.SoundEngine;
import com.github.dappermickie.odablock.overrides.SoundOverrideOption;
import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import com.google.inject.Guice;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.components.IconTextField;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SoundPickerViewTest
{
	private final SoundOverrideService overrides = mock(SoundOverrideService.class);
	private final SoundEngine engine = mock(SoundEngine.class);
	private final Deque<Runnable> jobs = new ArrayDeque<>();
	private final SoundOverrideOption clip = new SoundOverrideOption(
		"custom", "chat.wav", "Chat", new File("chat.wav"), false);
	private SoundPickerView picker;

	@Before
	public void setUp() throws Exception
	{
		when(overrides.getAllSoundOptions("death")).thenAnswer(call -> {
			assertFalse(SwingUtilities.isEventDispatchThread());
			return List.of(clip);
		});
		SwingUtilities.invokeAndWait(() -> picker = new SoundPickerView(overrides, engine, jobs::add, null));
	}

	@Test
	public void localFilesLoadWhileRuneLitesDownloadQueueIsBlocked() throws Exception
	{
		CountDownLatch scanned = new CountDownLatch(1);
		doAnswer(call -> {
			assertFalse(SwingUtilities.isEventDispatchThread());
			scanned.countDown();
			return null;
		}).when(overrides).refreshFiles();
		// The scheduled executor is busy downloading and never runs queued jobs.
		var injector = Guice.createInjector(binder -> {
			binder.bind(SoundOverrideService.class).toProvider(() -> overrides);
			binder.bind(SoundEngine.class).toProvider(() -> engine);
			binder.bind(ScheduledExecutorService.class).toInstance(mock(ScheduledExecutorService.class));
		});
		SwingUtilities.invokeAndWait(() -> injector.getInstance(SoundOverridesPanel.class).onActivate());
		assertTrue("Local scan blocked by startup downloads", scanned.await(5, TimeUnit.SECONDS));
	}

	@Test
	public void previousPoolFinishingLastCannotReplaceCurrentOptions() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			picker.loadPool("quest");
			picker.loadPool("death");
		});
		jobs.removeLast().run();
		jobs.removeFirst().run();
		SwingUtilities.invokeAndWait(() -> {
			assertNotNull(find(picker, OptionRow.class));
			verify(overrides, never()).getDefaultStorageKeys("quest");
		});
	}

	@Test
	public void cancellingDuringTheScanDoesNotDisplayOptionsFromAnOldProfile() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			picker.loadPool("death");
			picker.cancelLoad();
		});
		jobs.removeFirst().run();
		SwingUtilities.invokeAndWait(() -> assertNull(find(picker, OptionRow.class)));
	}

	@Test
	public void searchKeepsRowsAndSelectionAndPreviewDoesNotToggle() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> picker.loadPool("death"));
		jobs.removeFirst().run();
		SwingUtilities.invokeAndWait(() -> {
			OptionRow row = find(picker, OptionRow.class);
			assertNotNull(row);
			find(row, JButton.class).doClick(0);
			verify(engine).preview(clip.getFile());
			verify(overrides, never()).setOverrideFileNames(any(), any());

			click(row);
			verify(overrides).setOverrideFileNames("death", Set.of("custom/chat.wav"));
			IconTextField search = find(picker, IconTextField.class);
			search.setText("missing");
			assertFalse(row.getParent().isVisible());
			search.setText("  CHAT.WAV ");
			assertTrue(row.getParent().isVisible());
			assertSame(row, find(picker, OptionRow.class));
			click(row);
			verify(overrides).setOverrideFileNames("death", Set.of());
			verify(overrides, times(1)).refreshFiles();
		});
	}

	private static void click(OptionRow row)
	{
		row.dispatchEvent(new MouseEvent(row, MouseEvent.MOUSE_RELEASED, 0, 0, 10, 10, 1, false, MouseEvent.BUTTON1));
	}

	private static <T> T find(Component root, Class<T> type)
	{
		if (type.isInstance(root))
		{
			return type.cast(root);
		}
		if (root instanceof Container)
		{
			for (Component child : ((Container) root).getComponents())
			{
				T result = find(child, type);
				if (result != null)
				{
					return result;
				}
			}
		}
		return null;
	}
}
