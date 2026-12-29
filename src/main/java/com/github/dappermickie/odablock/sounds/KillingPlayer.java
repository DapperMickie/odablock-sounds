package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.PlayerKillLineManager;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public class KillingPlayer implements SoundAction
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private final String message = "Good shit ma brotha don't forget your key!";

	private int lmsKills = 0;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onGameMessage(this::onChatMessage);
	}

	public boolean onChatMessage(ChatMessage chatMessage, String standardized)
	{
		Player local = client.getLocalPlayer();
		// Player Kill message checks
		if (config.playerKilling() &&
			"".equals(chatMessage.getName()))
		{
			if (standardized.contains("%"))
			{
				return false;
			}
			Pattern[] patterns = PlayerKillLineManager.getPatterns();
			if (isPlayerKillMessage(standardized, patterns))
			{
				playSound(true);
				return true;
			}

			if (local != null && standardized.equalsIgnoreCase(local.getName() + " has won!"))
			{
				playSound(false);
				return true;
			}
		}
		return false;
	}

	static boolean isPlayerKillMessage(String message, Pattern[] patterns)
	{
		// Loot broadcasts can start with a player's name, including names such as "Rip Arthur"
		// that match the intentionally broad "rip.*" PvP kill pattern.
		if (message.contains(" received a drop:"))
		{
			return false;
		}

		for (Pattern pattern : patterns == null ? new Pattern[0] : patterns)
		{
			if (pattern != null && pattern.matcher(message).matches())
			{
				return true;
			}
		}

		return false;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		final int id = event.getVarbitId();
		final int val = event.getValue();
		final int varpId = event.getVarpId();

		if (id == 5315 && varpId == 1377 && val != lmsKills)
		{
			lmsKills = val;

			if (lmsKills > 0 && config.playerKilling())
			{
				playSound(true);
			}
		}
	}

	private void playSound(boolean sendMessage)
	{
		if (config.showChatMessages() && sendMessage)
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, message, null);
		}
		soundEngine.play(Sound.KILLING_SOMEONE);
	}
}
