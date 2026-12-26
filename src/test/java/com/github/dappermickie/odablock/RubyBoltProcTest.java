package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.sounds.SoundEffects;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.events.SoundEffectPlayed;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class RubyBoltProcTest
{
	private final Client client = mock(Client.class);
	private final Player local = mock(Player.class);
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final SoundEngine engine = mock(SoundEngine.class);
	private final SoundEffects effects = new SoundEffects(client, config, engine);

	@Before
	public void setUp()
	{
		when(client.getLocalPlayer()).thenReturn(local);
		when(config.ownPlayerOnly()).thenReturn(true);
		when(config.rubyBoltProc()).thenReturn(true);
		when(config.agsSpec()).thenReturn(true);
	}

	@Test
	public void recordedNullSourceProcPlaysWithOwnPlayerOnlyEnabled()
	{
		SoundEffectPlayed event = soundEvent(null, 2911, 2);
		effects.onSoundEffectPlayed(event);
		assertTrue(event.isConsumed());
		verify(engine).play(Sound.RUBY_PROC);
		verifyNoMoreInteractions(engine);
	}

	@Test
	public void explicitLocalPlayerProcPlays()
	{
		SoundEffectPlayed event = soundEvent(local, 2911, 0);
		effects.onSoundEffectPlayed(event);
		assertTrue(event.isConsumed());
		verify(engine).play(Sound.RUBY_PROC);
	}

	@Test
	public void explicitOtherPlayerProcIsFiltered()
	{
		SoundEffectPlayed event = soundEvent(mock(Player.class), 2911, 0);
		effects.onSoundEffectPlayed(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void disabledRubyReplacementLeavesOriginalSound()
	{
		when(config.rubyBoltProc()).thenReturn(false);
		SoundEffectPlayed event = soundEvent(null, 2911, 2);
		effects.onSoundEffectPlayed(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void nullSourceWithoutLoggedInPlayerIsIgnored()
	{
		when(client.getLocalPlayer()).thenReturn(null);
		SoundEffectPlayed event = soundEvent(null, 2911, 2);
		effects.onSoundEffectPlayed(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void unrelatedNullSourceSoundRemainsFiltered()
	{
		SoundEffectPlayed event = soundEvent(null, 3869, 0);
		effects.onSoundEffectPlayed(event);
		assertFalse(event.isConsumed());
		verifyNoInteractions(engine);
	}

	@Test
	public void otherPlayerAllowedWhenOwnPlayerOnlyDisabled()
	{
		when(config.ownPlayerOnly()).thenReturn(false);
		SoundEffectPlayed event = soundEvent(mock(Player.class), 2911, 0);
		effects.onSoundEffectPlayed(event);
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
