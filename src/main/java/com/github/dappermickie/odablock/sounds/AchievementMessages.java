package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class AchievementMessages implements SoundAction
{
	private static final Pattern QUEST = Pattern.compile("Congratulations, you've completed a quest:.*");
	private static final Pattern COMBAT_TASK = Pattern.compile("CA_ID:\\d+\\|Congratulations, you've completed an? \\w+ combat task:.*");

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onGameMessage(this::onGameMessage);
	}

	private boolean onGameMessage(ChatMessage event, String text)
	{
		String message = event.getMessage();
		if (QUEST.matcher(message).matches() && config.announceQuestCompletion())
		{
			announce(Sound.QUEST, "Quest: completed.");
			return true;
		}
		if (COMBAT_TASK.matcher(message).matches() && config.announceCombatAchievement())
		{
			announce(Sound.COMBAT_TASK, "Combat task: completed.");
			return true;
		}
		return false;
	}

	private void announce(Sound sound, String message)
	{
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, message, null);
		}
		engine.play(sound);
	}
}
