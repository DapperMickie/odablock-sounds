package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

@Singleton
public class ReportPlayer implements SoundAction
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private static final String REPORT_FOR = "Report for";
	private static final String REPORT_CONFIRMATION = "Thank you for submitting your abuse report";
	private static final int DUPLICATE_WINDOW_TICKS = 2;

	private final TickCooldown cooldown = new TickCooldown(DUPLICATE_WINDOW_TICKS);

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked menuOptionClicked)
	{
		if (isReportOption(menuOptionClicked.getMenuOption()) && config.sendReport())
		{
			playSoundOnce();
		}
	}

	@Subscribe(priority = 1)
	public void onChatMessage(ChatMessage chatMessage)
	{
		if (chatMessage.getType() == ChatMessageType.GAMEMESSAGE && config.sendReport()
			&& isReportConfirmation(chatMessage.getMessage()))
		{
			playSoundOnce();
		}
	}

	static boolean isReportOption(String option)
	{
		return option != null && REPORT_FOR.equalsIgnoreCase(Text.removeTags(option).trim());
	}

	static boolean isReportConfirmation(String message)
	{
		return message != null && Text.removeTags(message).contains(REPORT_CONFIRMATION);
	}

	private void playSoundOnce()
	{
		if (cooldown.tryAcquire(client.getTickCount()))
		{
			soundEngine.play(Sound.REPORT_PLAYER);
		}
	}
}
