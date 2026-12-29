package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class WeaponSpecials implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	private final TickCooldown dds = new TickCooldown(2);
	private final TickCooldown ags = new TickCooldown(5);

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onEffect(SoundEffectID.GODWARS_ARMADYL_AVATAR_ATTACK, this::onCrossbow);
		triggers.onEffect(SoundEffectID.GODWARS_GODSWORD_SPECIAL_ATTACK, this::onGodsword);
		triggers.onEffect(SoundEffectID.PUNCTURE, this::onDagger);
		triggers.onTick(event -> checkAnimations());
		triggers.onLogout(this::reset);
		triggers.onStop(this::reset);
	}

	private void reset()
	{
		dds.reset();
		ags.reset();
	}

	private void onCrossbow(SoundEffectPlayed event)
	{
		if (config.acbSpec() && matchesPlayer(event.getSource()))
		{
			event.consume();
			announce(Sound.ACB_SPEC, "ACB SPECCLE!");
		}
	}

	@Subscribe
	public void onAreaSoundEffectPlayed(AreaSoundEffectPlayed event)
	{
		if (event.getSoundId() == SoundEffectID.GODWARS_ARMADYL_AVATAR_ATTACK && config.acbSpec() && matchesPlayer(event.getSource()))
		{
			event.consume();
			announce(Sound.ACB_SPEC, "ACB SPECCLE!");
		}
	}

	private void onGodsword(SoundEffectPlayed event)
	{
		if (config.agsSpec() && matchesPlayer(event.getSource()))
		{
			event.consume();
		}
	}

	private void onDagger(SoundEffectPlayed event)
	{
		if (config.ddsSpec() && matchesPlayer(event.getSource()))
		{
			event.consume();
			if (!config.ownPlayerOnly() && dds.ready(client.getTickCount()))
			{
				engine.play(Sound.DDS_SPEC);
			}
		}
	}

	private boolean matchesPlayer(Actor source)
	{
		return !config.ownPlayerOnly() || (source != null && source == client.getLocalPlayer());
	}

	private void checkAnimations()
	{
		int tick = client.getTickCount();
		Player local = client.getLocalPlayer();
		if (config.ddsSpec() && local.hasSpotAnim(SpotanimID.SP_ATTACK_PUNCTURE_SPOTANIM) && dds.tryAcquire(tick))
		{
			announce(Sound.DDS_SPEC, "ZEW ZEW.");
		}
		if (config.agsSpec() && local.hasSpotAnim(SpotanimID.DH_SWORD_UPDATE_ARMADYL_SPECIAL_SPOTANIM) && ags.tryAcquire(tick))
		{
			announce(Sound.AGS_SPEC, "OGS!");
		}
	}

	private void announce(Sound sound, String message)
	{
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, message, null);
		}
		engine.play(sound);
	}
}
