package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.gameval.SoundEffectID;

@Singleton
public final class RubyBoltProc implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onEffect(SoundEffectID.BLOOD_SACRIFICE, this::onProc);
	}

	private void onProc(SoundEffectPlayed event)
	{
		// Non-positional procs have no source. Still require a logged-in player.
		Player local = client.getLocalPlayer();
		if (config.rubyBoltProc() && local != null
			&& (!config.ownPlayerOnly() || event.getSource() == null || event.getSource() == local))
		{
			event.consume();
			engine.play(Sound.RUBY_PROC);
		}
	}
}
