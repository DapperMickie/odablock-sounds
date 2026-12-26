package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import com.google.inject.Guice;
import net.runelite.api.Client;
import net.runelite.api.Varbits;
import net.runelite.api.events.VarbitChanged;
import org.junit.Before;
import org.junit.Test;

import static org.mockito.Mockito.*;

public class AchievementDiariesTest
{
	private final Client client = mock(Client.class);
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final SoundEngine engine = mock(SoundEngine.class);
	private AchievementDiaries diaries;

	@Before
	public void setUp()
	{
		diaries = Guice.createInjector(binder -> {
			binder.bind(Client.class).toInstance(client);
			binder.bind(OdablockConfig.class).toInstance(config);
			binder.bind(SoundEngine.class).toProvider(() -> engine);
		}).getInstance(AchievementDiaries.class);
		when(config.announceAchievementDiary()).thenReturn(true);
		diaries.setLastLoginTick(100);
	}

	@Test
	public void loginSyncAndFirstKnownStateAreSilentThenOnlyNewCompletionsPlay()
	{
		when(client.getTickCount()).thenReturn(107);
		change(Varbits.DIARY_DESERT_MEDIUM, 1);
		when(client.getTickCount()).thenReturn(108);
		change(Varbits.DIARY_DESERT_MEDIUM, 1);
		change(Varbits.DIARY_KARAMJA_HARD, 1);
		verifyNoInteractions(engine);
		change(Varbits.DIARY_KARAMJA_HARD, 2);
		change(Varbits.DIARY_KARAMJA_HARD, 2);
		change(Varbits.DIARY_FALADOR_EASY, 1);
		verify(engine, times(2)).play(Sound.ACHIEVEMENT_DIARY);
	}

	@Test
	public void disabledCompletionsAreTrackedAndDoNotReplayWhenReenabled()
	{
		when(client.getTickCount()).thenReturn(108);
		diaries.setOldAchievementDiaries();
		when(config.announceAchievementDiary()).thenReturn(false);
		change(Varbits.DIARY_FALADOR_EASY, 1);
		when(config.announceAchievementDiary()).thenReturn(true);
		change(Varbits.DIARY_FALADOR_EASY, 1);
		verifyNoInteractions(engine);
	}

	@Test
	public void ordinaryChangesDoNotRereadEveryDiary()
	{
		when(client.getTickCount()).thenReturn(108);
		diaries.setOldAchievementDiaries();
		clearInvocations(client);
		for (int i = 0; i < 100; i++)
		{
			VarbitChanged event = new VarbitChanged();
			event.setVarbitId(2450);
			diaries.onVarbitChanged(event);
		}
		verify(client, never()).getVarbitValue(anyInt());
	}

	@Test
	public void aReloadWithAnExistingBaselineReconcilesOnceAfterTheGracePeriod()
	{
		diaries.setOldAchievementDiaries();
		when(client.getTickCount()).thenReturn(104);
		change(Varbits.DIARY_DESERT_MEDIUM, 1);
		verifyNoInteractions(engine);
		when(client.getTickCount()).thenReturn(108);
		change(2450, 0);
		change(2450, 1);
		verify(engine).play(Sound.ACHIEVEMENT_DIARY);
	}

	private void change(int id, int value)
	{
		when(client.getVarbitValue(id)).thenReturn(value);
		VarbitChanged event = new VarbitChanged();
		event.setVarbitId(id);
		event.setValue(value);
		diaries.onVarbitChanged(event);
	}
}
