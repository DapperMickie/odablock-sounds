package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public final class Hairdresser implements SoundAction
{
	private static final WorldArea HAIRDRESSER = new WorldArea(new WorldPoint(2942, 3377, 0), 8, 12);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.MAKEOVER && config.hairDresser())
		{
			Player local = client.getLocalPlayer();
			if (local != null && HAIRDRESSER.contains(local.getWorldLocation()))
			{
				engine.play(Sound.HAIRDRESSER);
			}
		}
	}
}
