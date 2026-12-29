package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.callback.ClientThread;

@Singleton
public class CryptSound implements SoundAction
{
	private static final String CRYPT_MESSAGE = "You've broken into a crypt!";

	private static final int BARROWS_REGION_ID = 14131;

	/** Center of Dharok's mound (matches RuneLite BarrowsBrothers plugin). */
	private static final WorldPoint DHAROK_MOUND = new WorldPoint(3575, 3298, 0);
	private static final int MOUND_MAX_DISTANCE = 6;

	private static final WorldPoint[] OTHER_BROTHER_MOUNDS = {
		new WorldPoint(3566, 3289, 0),
		new WorldPoint(3577, 3283, 0),
		new WorldPoint(3566, 3275, 0),
		new WorldPoint(3553, 3283, 0),
		new WorldPoint(3557, 3298, 0),
	};

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private SoundEngine soundEngine;

	@Inject
	private OdablockConfig config;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onGameMessage((event, text) -> onChatMessage(event));
	}

	public boolean onChatMessage(ChatMessage chatMessage)
	{
		if (!CRYPT_MESSAGE.equals(chatMessage.getMessage()) || !config.cryptSound())
		{
			return false;
		}

		clientThread.invokeLater(() ->
		{
			if (isEnteringDharokCrypt())
			{
				soundEngine.play(Sound.CRYPT);
			}
		});

		return true;
	}

	private boolean isEnteringDharokCrypt()
	{
		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null)
		{
			return false;
		}

		WorldPoint location = localPlayer.getWorldLocation();
		int regionId = location.getRegionID();

		if (regionId == BarrowsRoom.CRYPT_REGION)
		{
			return BarrowsRoom.nearby(client, localPlayer).contains(BarrowsRoom.DHAROK);
		}

		if (regionId == BARROWS_REGION_ID)
		{
			return isAtDharokMound(location);
		}

		return false;
	}

	private boolean isAtDharokMound(WorldPoint location)
	{
		if (location.getPlane() != 0)
		{
			return false;
		}

		int dharokDistance = location.distanceTo(DHAROK_MOUND);
		if (dharokDistance > MOUND_MAX_DISTANCE)
		{
			return false;
		}

		for (WorldPoint otherMound : OTHER_BROTHER_MOUNDS)
		{
			if (location.distanceTo(otherMound) < dharokDistance)
			{
				return false;
			}
		}

		return true;
	}
}
