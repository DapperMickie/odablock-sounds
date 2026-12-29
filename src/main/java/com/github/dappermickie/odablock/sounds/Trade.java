package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public final class Trade implements SoundAction
{
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onChat(this::onChatMessage);
	}

	private boolean onChatMessage(ChatMessage event, String text)
	{
		if (!"".equals(event.getName()) || !"accepted trade.".equals(text) || !config.acceptTrade())
		{
			return false;
		}
		engine.play(Sound.ACCEPTED_TRADE);
		return true;
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		int group = event.getParam1() >>> 16;
		if ("Decline".equals(event.getMenuOption()) && (group == InterfaceID.TRADEMAIN || group == InterfaceID.TRADECONFIRM)
			&& config.declineTrade())
		{
			engine.play(Sound.DECLINE_TRADE);
		}
	}
}
