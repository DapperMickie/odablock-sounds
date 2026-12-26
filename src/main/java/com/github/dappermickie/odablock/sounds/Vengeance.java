package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public final class Vengeance implements SoundAction
{
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.VENGEANCE_REBOUND && event.getVarpId() == VarPlayerID.ALTERNATE_SPELLS
			&& event.getValue() == 1 && config.vengeance())
		{
			engine.play(Sound.VENGEANCE);
		}
	}
}
