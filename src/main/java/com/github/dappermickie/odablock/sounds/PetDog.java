package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

@Singleton
public class PetDog implements SoundAction
{
	private static final Pattern GIVE_BONE = Pattern.compile("You give the dog some nice.*bones.*");

	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private int lastPetDogTick = -1;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onChat(this::onChatMessage);
		triggers.onGameMessage(this::onGameMessage);
		triggers.onTick(event -> cleanupTicks(client.getTickCount()));
	}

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

	private boolean onGameMessage(ChatMessage event, String text)
	{
		if (!GIVE_BONE.matcher(event.getMessage()).matches() || !config.giveBone())
		{
			return false;
		}
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, "Stella", "Who's a good doggy?", null);
		}
		soundEngine.play(Sound.EASTER_EGG_STRAYDOG_BONE);
		return true;
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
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
