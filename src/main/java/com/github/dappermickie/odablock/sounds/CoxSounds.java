package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public final class CoxSounds implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;

	private boolean waitingForLight;
	private boolean handled;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onSpawn(GameObjectSpawned.class, this::onGameObjectSpawned);
		triggers.onTick(this::onGameTick);
		triggers.onReset(this::reset);
	}

	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (event.getGameObject().getId() == ObjectID.RAIDS_REWARD_LOOTBEAM && !handled
			&& (config.coxWhiteChest() || config.coxPurpleChest()))
		{
			waitingForLight = true;
			checkLight();
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		if (event.getGameObject().getId() == ObjectID.RAIDS_REWARD_LOOTBEAM)
		{
			reset();
		}
	}

	public void reset()
	{
		waitingForLight = false;
		handled = false;
	}

	public void onGameTick(GameTick event)
	{
		if (waitingForLight)
		{
			checkLight();
		}
	}

	private void checkLight()
	{
		// The light can spawn a tick before its colour is known.
		int colour = client.getVarbitValue(VarbitID.RAIDS_CLIENT_REWARDINDICATOR);
		if (colour == 0)
		{
			return;
		}
		waitingForLight = false;
		handled = true;
		if (colour == 2)
		{
			if (config.coxPurpleChest())
			{
				soundEngine.play(Sound.GETTING_PURPLE);
			}
		}
		else if (config.coxWhiteChest())
		{
			soundEngine.play(Sound.WHITE_LIGHT_AFTER_RAID);
		}
	}
}
