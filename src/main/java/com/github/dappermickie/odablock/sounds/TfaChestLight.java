package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public class TfaChestLight implements SoundAction
{
	// Loot room template region, also used by the TFA Plugin Hub plugin's RaidRoom.
	private static final int LOOT_REGION = 16474;
	private static final int OWN_CHEST_VARBIT = VarbitID.TFA_VAULT_OWN_CHEST;

	private final Client client;
	private final OdablockConfig config;
	private final SoundEngine soundEngine;
	private final ClientThread clientThread;

	private boolean chestsHandled;
	private boolean uniqueChestOpeningHandled;
	private boolean purpleCheckPending;
	private int roomGeneration;

	@Inject
	public TfaChestLight(Client client, OdablockConfig config, SoundEngine soundEngine,
		ClientThread clientThread)
	{
		this.client = client;
		this.config = config;
		this.soundEngine = soundEngine;
		this.clientThread = clientThread;
	}

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onSpawn(NpcSpawned.class, this::onNpcSpawned);
		triggers.onTick(this::onGameTick);
		triggers.onStop(this::reset);
	}

	public void onGameTick(GameTick event)
	{
		updateChestState(true);
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		int id = event.getVarbitId();
		if (id == OWN_CHEST_VARBIT || (id >= VarbitID.TFA_VAULT_CHEST_0_STATE
			&& id <= VarbitID.TFA_VAULT_CHEST_7_STATE))
		{
			updateChestState(false);
		}
	}

	public void onNpcSpawned(NpcSpawned event)
	{
		NPC npc = event.getNpc();
		if (npc == null || (chestsHandled && uniqueChestOpeningHandled))
		{
			return;
		}
		int id = chestId(npc);
		if (isUniqueChest(id) || isStandardChest(id))
		{
			updateChestState(false);
		}
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		if (uniqueChestOpeningHandled || !(event.getActor() instanceof NPC)
			|| !isOpeningAnimation(event.getActor().getAnimation()) || !isInLootRoom())
		{
			return;
		}
		NPC npc = (NPC) event.getActor();
		if (isUniqueChest(chestId(npc)))
		{
			playOpeningSound();
		}
	}

	private boolean isInLootRoom()
	{
		Player player = client.getLocalPlayer();
		return client.getGameState() == GameState.LOGGED_IN && player != null
			&& player.getLocalLocation() != null
			&& WorldPoint.fromLocalInstance(client, player.getLocalLocation()).getRegionID() == LOOT_REGION;
	}

	private void updateChestState(boolean allowPurple)
	{
		if (!isInLootRoom())
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				reset();
			}
			return;
		}

		if (chestsHandled && uniqueChestOpeningHandled)
		{
			return;
		}

		boolean ownChest = client.getVarbitValue(OWN_CHEST_VARBIT) > 0;
		boolean uniqueRewardAvailable = false;
		for (NPC npc : client.getNpcs())
		{
			// The eight standard chests transform according to ownership and opened state.
			NPCComposition composition = npc.getTransformedComposition();
			if (composition == null)
			{
				continue;
			}
			int id = composition.getId();
			if (isStandardChest(id))
			{
				ownChest |= npc.hasSpotAnim(SpotanimID.VFX_TFA_SMALL_CHEST_SPARKLES);
			}
			switch (id)
			{
				case NpcID.TFA_UNIQUE_CHEST_VAULT_CLOSED:
					uniqueRewardAvailable = true;
					if (isOpeningAnimation(npc.getAnimation()))
					{
						playOpeningSound();
					}
					break;
				case NpcID.TFA_UNIQUE_CHEST_VAULT_OPEN:
					uniqueRewardAvailable = true;
					break;
				case NpcID.TFA_REWARDS_CHEST_VAULT_CLOSED_MINE:
				case NpcID.TFA_REWARDS_CHEST_VAULT_OPEN_MINE:
					ownChest = true;
					break;
			}
		}

		if (chestsHandled)
		{
			return;
		}

		// Eight ordinary chests with no sparkles is also the initial room state.
		// Only an allocated unique chest makes the absence of our own chest a purple.
		if (!ownChest)
		{
			if (!uniqueRewardAvailable)
			{
				return;
			}
			if (!allowPurple)
			{
				checkPurpleAtTickEnd();
				return;
			}
		}

		chestsHandled = true;
		if (!ownChest)
		{
			if (config.tfaPurpleChest())
			{
				soundEngine.play(Sound.GETTING_PURPLE);
			}
		}
		else if (config.tfaWhiteChest())
		{
			soundEngine.play(Sound.WHITE_LIGHT_AFTER_RAID);
		}
	}

	private void checkPurpleAtTickEnd()
	{
		if (purpleCheckPending)
		{
			return;
		}
		purpleCheckPending = true;
		final int generation = roomGeneration;
		clientThread.invokeAtTickEnd(() -> {
			if (generation != roomGeneration)
			{
				return;
			}
			purpleCheckPending = false;
			// Ownership and NPC updates may arrive in either order within one tick.
			updateChestState(true);
		});
	}

	private static int chestId(NPC npc)
	{
		NPCComposition composition = npc.getTransformedComposition();
		return composition == null ? npc.getId() : composition.getId();
	}

	private static boolean isUniqueChest(int id)
	{
		return id == NpcID.TFA_UNIQUE_CHEST_VAULT_CLOSED || id == NpcID.TFA_UNIQUE_CHEST_VAULT_OPEN;
	}

	private static boolean isStandardChest(int id)
	{
		return id >= NpcID.TFA_REWARDS_CHEST_VAULT_CLOSED_NOTMINE
			&& id <= NpcID.TFA_REWARDS_CHEST_VAULT_OPEN_MINE;
	}

	private static boolean isOpeningAnimation(int animation)
	{
		return animation == AnimationID.CHEST_GUTHIXIAN01_OPEN
			|| animation == AnimationID.CHEST_GUTHIXIAN02_OPEN01;
	}

	private void playOpeningSound()
	{
		if (!uniqueChestOpeningHandled)
		{
			uniqueChestOpeningHandled = true;
			if (config.tfaPurpleChestOpens())
			{
				soundEngine.play(Sound.TOA_CHEST_OPENS);
			}
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOGIN_SCREEN:
			case LOGGING_IN:
			case HOPPING:
				reset();
				break;
		}
	}

	public void reset()
	{
		roomGeneration++;
		purpleCheckPending = false;
		chestsHandled = false;
		uniqueChestOpeningHandled = false;
	}
}
