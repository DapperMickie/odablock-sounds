package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.gameval.SoundEffectID;

@Singleton
public final class ZebakRoar implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	private final TickCooldown roar = new TickCooldown(10);

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onLogout(roar::reset);
		triggers.onStop(roar::reset);
		triggers.onEffect(SoundEffectID.TOA_ZEBAK_ROAR_SINGLE_TREMOR_01, event -> {
			if (config.zebakRoar())
			{
				event.consume();
				if (roar.tryAcquire(client.getTickCount()))
				{
					engine.play(Sound.ZEBAK_ROAR);
				}
			}
		});
	}
}
