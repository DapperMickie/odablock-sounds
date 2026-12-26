package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class PhoenixNecklace implements SoundAction
{
	private static final String PHOENIX = "Your phoenix necklace heals you, but is destroyed in the process.";

	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onGameMessage((event, text) -> {
			if (event.getMessage().contains(PHOENIX) && config.phoenixNecklace())
			{
				engine.play(Sound.PHOENIX_NECKLACE);
				return true;
			}
			return false;
		});
	}
}
