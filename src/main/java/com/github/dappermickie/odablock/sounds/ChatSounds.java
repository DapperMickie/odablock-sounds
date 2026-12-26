package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import com.github.dappermickie.odablock.emotes.EmoteHandler;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

/** Chat is ordered. After the observers, only the first matching cue should play. */
@Singleton
public final class ChatSounds
{
	private static final Pattern QUEST = Pattern.compile("Congratulations, you've completed a quest:.*");
	private static final Pattern COMBAT_TASK = Pattern.compile("CA_ID:\\d+\\|Congratulations, you've completed an? \\w+ combat task:.*");
	private static final Pattern GIVE_BONE = Pattern.compile("You give the dog some nice.*bones.*");
	private static final String FROZEN = "<col=ef1020>You have been frozen!</col>";
	private static final String PHOENIX = "Your phoenix necklace heals you, but is destroyed in the process.";

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;
	@Inject private EmoteHandler emotes;
	@Inject private ReportPlayer reports;
	@Inject private PetDog dog;
	@Inject private KillingRat rats;
	@Inject private PetAndCollectionLog rewards;
	@Inject private KillingPlayer kills;
	@Inject private CryptSound crypt;

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		emotes.onChatMessage(event);
		reports.onChatMessage(event);

		String message = event.getMessage();
		String standardized = Text.standardize(message);
		if ("".equals(event.getName()) && "accepted trade.".equals(standardized) && config.acceptTrade())
		{
			engine.play(Sound.ACCEPTED_TRADE);
			return;
		}
		if (dog.onChatMessage(event, standardized) || rewards.onPetMessage(event, standardized) || rats.onChatMessage(event))
		{
			return;
		}
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		if (rewards.onCollectionMessage(event))
		{
			return;
		}

		if (QUEST.matcher(message).matches() && config.announceQuestCompletion())
		{
			announce(Sound.QUEST, ODABLOCK, "Quest: completed.");
		}
		else if (COMBAT_TASK.matcher(message).matches() && config.announceCombatAchievement())
		{
			announce(Sound.COMBAT_TASK, ODABLOCK, "Combat task: completed.");
		}
		else if (GIVE_BONE.matcher(message).matches() && config.giveBone())
		{
			announce(Sound.EASTER_EGG_STRAYDOG_BONE, "Stella", "Who's a good doggy?");
		}
		else if (kills.onChatMessage(event, standardized))
		{
			return;
		}
		else if (FROZEN.equals(message) && config.freezeSound())
		{
			engine.play(Sound.FREEZE);
		}
		else if (crypt.onChatMessage(event))
		{
			return;
		}
		else if (message.contains(PHOENIX) && config.phoenixNecklace())
		{
			engine.play(Sound.PHOENIX_NECKLACE);
		}
	}

	private void announce(Sound sound, String sender, String message)
	{
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, sender, message, null);
		}
		engine.play(sound);
	}
}
