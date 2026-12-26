package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class TurnOnRun implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;

	private final TickCooldown cooldown = new TickCooldown(10);
	private boolean running;

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == -1 && event.getVarpId() == VarPlayerID.OPTION_RUN)
		{
			running = event.getValue() == 1;
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!running && "Toggle Run".equals(event.getMenuOption()) && config.turnOnRun()
			&& cooldown.tryAcquire(client.getTickCount()))
		{
			if (config.showChatMessages())
			{
				client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "FAST! I said FAST!", null);
			}
			soundEngine.play(Sound.TURNING_ON_RUN);
		}
	}
}
