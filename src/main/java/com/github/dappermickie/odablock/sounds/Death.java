package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ActorDeath;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class Death implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() == client.getLocalPlayer() && config.announceDeath())
		{
			if (config.showChatMessages())
			{
				client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "It must be a glitch?!?!", null);
			}
			engine.play(Sound.DEATH);
		}
	}
}
