package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.PluginTestFixture;
import com.github.dappermickie.odablock.Sound;
import java.time.Duration;
import java.util.concurrent.Future;
import net.runelite.api.Actor;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.client.events.ConfigChanged;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SoundEffectsTest extends PluginTestFixture
{
	@Test
	public void unmappedEffectsDoNotReadClientOrSettings()
	{
		assertFalse(consumed(42, local));
		bus.post(new AreaSoundEffectPlayed(local));
		verifyNoInteractions(config, client, engine);
	}

	@Test
	public void disabledReplacementsLeaveNativeEffectsAlone()
	{
		for (int id : new int[]{1041, 5829, 2911, 3892, 3869, 2537, 2681, 2672})
		{
			assertFalse("id " + id, consumed(id, local));
		}
		verifyNoInteractions(engine);
	}

	@Test
	public void bothAcbRoutesRespectOwnershipWhileRoarsAndPinHaveNoPlayerGate()
	{
		when(config.ownPlayerOnly()).thenReturn(true);
		when(config.acbSpec()).thenReturn(true);
		when(config.zebakRoar()).thenReturn(true);
		when(config.bankPin()).thenReturn(true);
		Player other = mock(Player.class);
		assertFalse(consumed(3892, other));
		assertTrue(consumed(3892, local));
		AreaSoundEffectPlayed area = new AreaSoundEffectPlayed(other);
		area.setSoundId(3892);
		bus.post(area);
		assertFalse(area.isConsumed());
		when(config.ownPlayerOnly()).thenReturn(false);
		bus.post(area);
		assertTrue(area.isConsumed());
		verify(engine, times(2)).play(Sound.ACB_SPEC);

		when(config.ownPlayerOnly()).thenReturn(true);
		assertTrue(consumed(1041, null));
		verify(engine).play(Sound.TYPING_IN_BANKPIN);
		when(client.getTickCount()).thenReturn(10, 20, 21, 1);
		for (int i = 0; i < 4; i++)
		{
			assertTrue(consumed(5829, null));
		}
		verify(engine, times(3)).play(Sound.ZEBAK_ROAR);
	}

	@Test
	public void bankPinDefaultsToOneSoundPerPress()
	{
		OdablockConfig defaults = new OdablockConfig() {};
		assertTrue(defaults.bankPin());
		assertFalse(defaults.bankPinSequence());
		when(config.bankPin()).thenReturn(true);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		verify(engine, times(2)).play(Sound.TYPING_IN_BANKPIN);
		verifyNoMoreInteractions(engine);
	}

	@Test
	public void firstPinBeepSchedulesFourSoundsRegardlessOfEntrySpeed()
	{
		when(config.bankPinSequence()).thenReturn(true);
		assertFalse(consumed(SoundEffectID.PIN_BEEP, null));
		when(config.bankPin()).thenReturn(true);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		verify(engine).play(Sound.TYPING_IN_BANKPIN);
		for (int delay : new int[]{300, 600, 900})
		{
			verify(engine).play(Sound.TYPING_IN_BANKPIN, Duration.ofMillis(delay));
		}
		for (int tick : new int[]{10, 11, 12, 12})
		{
			when(client.getTickCount()).thenReturn(tick);
			assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		}
		verifyNoMoreInteractions(engine);

		when(client.getTickCount()).thenReturn(13);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		when(client.getTickCount()).thenReturn(30);
		for (int i = 0; i < 3; i++)
		{
			assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		}
		verify(engine, times(2)).play(Sound.TYPING_IN_BANKPIN);
		verify(engine, times(6)).play(eq(Sound.TYPING_IN_BANKPIN), any(Duration.class));
	}

	@Test
	public void reopeningTheKeypadOrHoppingResetsAnUnfinishedPinEntry()
	{
		when(config.bankPin()).thenReturn(true);
		when(config.bankPinSequence()).thenReturn(true);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		WidgetLoaded keypad = new WidgetLoaded();
		keypad.setGroupId(InterfaceID.BANKPIN_KEYPAD);
		bus.post(keypad);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		changeState(GameState.HOPPING);
		changeState(GameState.LOGGED_IN);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		verify(engine, times(3)).play(Sound.TYPING_IN_BANKPIN);
		verify(engine, times(9)).play(eq(Sound.TYPING_IN_BANKPIN), any(Duration.class));
	}

	@Test
	public void changingPinModeCancelsPendingRepeatsAndRestoresPerPressPlayback()
	{
		when(config.bankPin()).thenReturn(true);
		when(config.bankPinSequence()).thenReturn(true);
		Future<?> repeat = mock(Future.class);
		doReturn(repeat).when(engine).play(eq(Sound.TYPING_IN_BANKPIN), any(Duration.class));
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		ConfigChanged change = new ConfigChanged();
		change.setGroup(OdablockConfig.CONFIG_GROUP);
		change.setKey("bankPinSequence");
		when(config.bankPinSequence()).thenReturn(false);
		bus.post(change);
		verify(repeat, times(3)).cancel(false);
		assertTrue(consumed(SoundEffectID.PIN_BEEP, null));
		verify(engine, times(2)).play(Sound.TYPING_IN_BANKPIN);
		verify(engine, times(3)).play(eq(Sound.TYPING_IN_BANKPIN), any(Duration.class));
	}

	@Test
	public void localSpecsPlayOnAnimationWithSeparateCooldowns()
	{
		when(config.ownPlayerOnly()).thenReturn(true);
		when(config.agsSpec()).thenReturn(true);
		when(config.ddsSpec()).thenReturn(true);
		when(local.hasSpotAnim(1211)).thenReturn(true);
		when(local.hasSpotAnim(252)).thenReturn(true);
		assertTrue(consumed(3869, local));
		assertTrue(consumed(2537, local));
		verifyNoInteractions(engine);
		for (int tick = 10; tick <= 16; tick++)
		{
			tick(tick);
		}
		verify(engine, times(2)).play(Sound.AGS_SPEC);
		verify(engine, times(3)).play(Sound.DDS_SPEC);
		when(config.ownPlayerOnly()).thenReturn(false);
		when(client.getTickCount()).thenReturn(20);
		assertTrue(consumed(2537, mock(Player.class)));
		verify(engine, times(4)).play(Sound.DDS_SPEC);
	}

	@Test
	public void loginAndRedemptionProtectPrayerSoundAndPrayerCanRearm()
	{
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(10);
		when(config.prayerMessage()).thenReturn(true);
		when(config.redemptionMessage()).thenReturn(true);
		changeState(GameState.LOGGED_IN);
		when(client.getTickCount()).thenReturn(12);
		assertFalse(consumed(2672, local));
		when(client.getTickCount()).thenReturn(13);
		assertTrue(consumed(2672, local));
		assertFalse(consumed(2681, mock(Player.class)));
		assertTrue(consumed(2681, local));
		when(local.hasSpotAnim(436)).thenReturn(true, false);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		tick(13);
		assertFalse(consumed(2672, local));
		tick(19);
		verify(engine).play(Sound.REDEMPTION_PROC);
		verify(engine, never()).play(Sound.SMITED_NO_PRAYER);

		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(3, 0, 0, 2, 0);
		for (int tick = 20; tick <= 24; tick++)
		{
			tick(tick);
		}
		verify(engine, times(2)).play(Sound.SMITED_NO_PRAYER);
		when(config.prayerMessage()).thenReturn(false);
		assertFalse(consumed(2672, local));
	}

	private void tick(int number)
	{
		when(client.getTickCount()).thenReturn(number);
		bus.post(new GameTick());
	}

	private boolean consumed(int id, Actor actor)
	{
		SoundEffectPlayed event = new SoundEffectPlayed(actor);
		event.setSoundId(id);
		bus.post(event);
		return event.isConsumed();
	}
}
