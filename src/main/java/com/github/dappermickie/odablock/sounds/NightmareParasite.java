package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.gameval.SpotanimID;

@Singleton
public class NightmareParasite
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	@Inject
	private ScheduledExecutorService executor;

	private Projectile lastProjectile;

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
			soundEngine.playClip(Sound.NIGHTMARE_PARASITE, executor);
		}
	}
}
