package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.SoundEffectPlayed;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SoundEffectsTest
{
	private final Client client = mock(Client.class);
	private final Player local = mock(Player.class);
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final SoundEngine engine = mock(SoundEngine.class);
	private final SoundEffects effects = new SoundEffects(client, config, engine);

	@Test
	public void unmappedEffectsDoNotReadClientOrSettings()
	{
		assertFalse(consumed(42, local));
		effects.onAreaSoundEffectPlayed(new AreaSoundEffectPlayed(local));
		verifyNoInteractions(config, client, engine);
	}

	@Test
	public void disabledReplacementsLeaveNativeEffectsAlone()
	{
		when(client.getLocalPlayer()).thenReturn(local);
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
		when(client.getLocalPlayer()).thenReturn(local);
		Player other = mock(Player.class);
		assertFalse(consumed(3892, other));
		assertTrue(consumed(3892, local));
		AreaSoundEffectPlayed area = new AreaSoundEffectPlayed(other);
		area.setSoundId(3892);
		effects.onAreaSoundEffectPlayed(area);
		assertFalse(area.isConsumed());
		when(config.ownPlayerOnly()).thenReturn(false);
		effects.onAreaSoundEffectPlayed(area);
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
	public void localSpecsPlayOnAnimationWithSeparateCooldowns()
	{
		when(client.getLocalPlayer()).thenReturn(local);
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
			effects.onTick(tick, local);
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
		when(client.getLocalPlayer()).thenReturn(local);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(10);
		when(config.prayerMessage()).thenReturn(true);
		when(config.redemptionMessage()).thenReturn(true);
		effects.setLoginTick(10);
		when(client.getTickCount()).thenReturn(12);
		assertFalse(consumed(2672, local));
		when(client.getTickCount()).thenReturn(13);
		assertTrue(consumed(2672, local));
		assertFalse(consumed(2681, mock(Player.class)));
		assertTrue(consumed(2681, local));
		when(local.hasSpotAnim(436)).thenReturn(true, false);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		effects.onTick(13, local);
		assertFalse(consumed(2672, local));
		effects.onTick(19, local);
		verify(engine).play(Sound.REDEMPTION_PROC);
		verify(engine, never()).play(Sound.SMITED_NO_PRAYER);

		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(3, 0, 0, 2, 0);
		for (int tick = 20; tick <= 24; tick++)
		{
			effects.onTick(tick, local);
		}
		verify(engine, times(2)).play(Sound.SMITED_NO_PRAYER);
		when(config.prayerMessage()).thenReturn(false);
		assertFalse(consumed(2672, local));
	}

	private boolean consumed(int id, Actor actor)
	{
		SoundEffectPlayed event = new SoundEffectPlayed(actor);
		event.setSoundId(id);
		effects.onSoundEffectPlayed(event);
		return event.isConsumed();
	}
}
