package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class Freeze implements SoundAction
{
	private static final String FROZEN = "<col=ef1020>You have been frozen!</col>";

	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onGameMessage((event, text) -> {
			if (FROZEN.equals(event.getMessage()) && config.freezeSound())
			{
				engine.play(Sound.FREEZE);
				return true;
			}
			return false;
		});
	}
}
