package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public class NightmareParasite implements SoundAction
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private Projectile lastProjectile;

	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		Projectile projectile = event.getProjectile();
		if (projectile.getId() != SpotanimID.NIGHTMARE_PARASITE_TRAVEL
			|| projectile == lastProjectile || !config.nightmareParasite())
		{
			return;
		}

		Player localPlayer = client.getLocalPlayer();
		if (localPlayer != null && localPlayer == projectile.getTargetActor())
		{
			// ProjectileMoved fires repeatedly throughout the flight.
			lastProjectile = projectile;
			soundEngine.play(Sound.NIGHTMARE_PARASITE);
		}
	}
}
