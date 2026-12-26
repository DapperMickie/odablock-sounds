package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Varbits;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

// Special thanks to https://github.com/Maurits825/tob-light-colors

@Singleton
public final class TobChestLight implements SoundAction
{
	private static final int MY_PURPLE = 32993;
	private static final int OTHER_PURPLE = 32991;
	private static final int FIRST_CHEST = 33086;
	private static final int LAST_CHEST = 33090;
	private static final int FIRST_RAIDER = 330;
	private static final int MAX_RAIDERS = 5;
	private static final int IN_PARTY = 1;

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;

	private final Map<Integer, Boolean> purpleByChest = new HashMap<>();
	private int raidState;
	private int playerCount;
	private boolean countPlayers;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onStart(this::startUp);
		triggers.onSpawn(GameObjectSpawned.class, this::onGameObjectSpawned);
		triggers.onTick(this::onGameTick);
	}

	public void startUp(GameState state)
	{
		// During client startup the varbit definitions are not available yet.
		raidState = state == GameState.LOGGED_IN ? client.getVarbitValue(Varbits.THEATRE_OF_BLOOD) : 0;
		countPlayers = false;
		playerCount = 0;
		purpleByChest.clear();
	}

	// Adapted from Adam-'s tob-drop-chance plugin. Only party members entering the
	// theatre are raiders. A spectator can see the same room and chests.
	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() != Varbits.THEATRE_OF_BLOOD || event.getValue() == raidState)
		{
			return;
		}
		int next = event.getValue();
		if (next <= IN_PARTY || raidState == IN_PARTY)
		{
			countPlayers = next > IN_PARTY;
			playerCount = 0;
			purpleByChest.clear();
		}
		raidState = next;
	}

	public void onGameTick(GameTick event)
	{
		if (!countPlayers)
		{
			return;
		}
		Map<Integer, Object> players = client.getVarcMap();
		for (int i = 0; i < MAX_RAIDERS; i++)
		{
			Object name = players.get(FIRST_RAIDER + i);
			if (name != null && !"".equals(name))
			{
				playerCount++;
			}
		}
		countPlayers = false;
		checkReward();
	}

	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		int id = event.getGameObject().getId();
		if (id < FIRST_CHEST || id > LAST_CHEST || purpleByChest.containsKey(id)
			|| (!config.tobPurpleChest() && !config.tobWhiteChest()))
		{
			return;
		}
		ObjectComposition definition = client.getObjectDefinition(id);
		ObjectComposition chest = definition == null ? null : definition.getImpostor();
		if (chest != null)
		{
			int type = chest.getId();
			purpleByChest.put(id, type == MY_PURPLE || type == OTHER_PURPLE);
			checkReward();
		}
	}

	private void checkReward()
	{
		if (playerCount == 0 || purpleByChest.size() != playerCount)
		{
			return;
		}
		if (purpleByChest.containsValue(true))
		{
			if (config.tobPurpleChest())
			{
				soundEngine.play(Sound.GETTING_PURPLE);
			}
		}
		else if (config.tobWhiteChest())
		{
			soundEngine.play(Sound.WHITE_LIGHT_AFTER_RAID);
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		int id = event.getGameObject().getId();
		if (id >= FIRST_CHEST && id <= LAST_CHEST)
		{
			purpleByChest.remove(id);
		}
	}
}
