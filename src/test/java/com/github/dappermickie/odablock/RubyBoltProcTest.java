package com.github.dappermickie.odablock;

import net.runelite.api.Actor;
import net.runelite.api.Player;
import net.runelite.api.events.SoundEffectPlayed;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class RubyBoltProcTest extends PluginTestFixture
{
	@Before
	public void setUp()
	{
		when(config.ownPlayerOnly()).thenReturn(true);
		when(config.rubyBoltProc()).thenReturn(true);
		when(config.agsSpec()).thenReturn(true);
	}

	@Test
	public void recordedNullSourceProcPlaysWithOwnPlayerOnlyEnabled()
	{
		SoundEffectPlayed event = soundEvent(null, 2911, 2);
		bus.post(event);
		assertTrue(event.isConsumed());
		verify(engine).play(Sound.RUBY_PROC);
		verifyNoMoreInteractions(engine);
	}

	@Test
	public void explicitLocalPlayerProcPlays()
	{
		SoundEffectPlayed event = soundEvent(local, 2911, 0);
		bus.post(event);
		assertTrue(event.isConsumed());
		verify(engine).play(Sound.RUBY_PROC);
	}

	@Test
	public void explicitOtherPlayerProcIsFiltered()
	{
		SoundEffectPlayed event = soundEvent(mock(Player.class), 2911, 0);
		bus.post(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void disabledRubyReplacementLeavesOriginalSound()
	{
		when(config.rubyBoltProc()).thenReturn(false);
		SoundEffectPlayed event = soundEvent(null, 2911, 2);
		bus.post(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void nullSourceWithoutLoggedInPlayerIsIgnored()
	{
		when(client.getLocalPlayer()).thenReturn(null);
		SoundEffectPlayed event = soundEvent(null, 2911, 2);
		bus.post(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void unrelatedNullSourceSoundRemainsFiltered()
	{
		SoundEffectPlayed event = soundEvent(null, 3869, 0);
		bus.post(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void otherPlayerAllowedWhenOwnPlayerOnlyDisabled()
	{
		when(config.ownPlayerOnly()).thenReturn(false);
		SoundEffectPlayed event = soundEvent(mock(Player.class), 2911, 0);
		bus.post(event);
		assertTrue(event.isConsumed());
		verify(engine).play(Sound.RUBY_PROC);
	}

	private static SoundEffectPlayed soundEvent(Actor source, int id, int delay)
	{
		SoundEffectPlayed event = new SoundEffectPlayed(source);
		event.setSoundId(id);
		event.setDelay(delay);
		return event;
	}
}
