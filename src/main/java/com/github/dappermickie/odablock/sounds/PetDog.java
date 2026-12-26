package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.util.Text;

@Singleton
public class PetDog
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private int lastPetDogTick = -1;

	boolean onChatMessage(ChatMessage event, String message)
	{
		if (!"who's a good doggy!".equals(message) || !config.petDog())
		{
			return false;
		}
		Player local = client.getLocalPlayer();
		if (local != null && Text.standardize(event.getName()).equals(Text.standardize(local.getName()))
			&& (lastPetDogTick == -1 || client.getTickCount() - lastPetDogTick < 15))
		{
			soundEngine.play(Sound.PETTING_DOG);
			return true;
		}
		return false;
	}

	void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (event.getId() == 23766 && "Pet".equals(event.getMenuOption()) && config.petDog())
		{
			lastPetDogTick = client.getTickCount();
		}
	}

	public void cleanupTicks(int tick)
	{
		if (lastPetDogTick != -1 && tick - lastPetDogTick > 15)
		{
			lastPetDogTick = -1;
		}
	}
}
