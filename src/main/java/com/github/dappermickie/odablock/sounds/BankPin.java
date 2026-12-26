package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.gameval.SoundEffectID;

@Singleton
public final class BankPin implements SoundAction
{
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onEffect(SoundEffectID.PIN_BEEP, event -> {
			if (config.bankPin())
			{
				event.consume();
				engine.play(Sound.TYPING_IN_BANKPIN);
			}
		});
	}
}
