package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Varbits;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.util.Text;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class PetAndCollectionLog
{
	private static final String COLLECTION_LOG_PREFIX = "New item added to your collection log:";
	private static final Set<String> PET_MESSAGES = Set.of(
		"you have a funny feeling like you're being followed.",
		"you feel something weird sneaking into your backpack.",
		"you have a funny feeling like you would have been followed..."
	);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;
	@Inject private ChatMessageManager chatMessageManager;
	@Inject private ClientThread clientThread;

	private int lastWarning = -1;
	private boolean loggedIn;
	private boolean pendingPet;
	private String pendingItem;

	boolean onPetMessage(ChatMessage event, String standardized)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE || !PET_MESSAGES.contains(standardized)
			|| !config.receivedPet())
		{
			return false;
		}
		pendingPet = true;
		return true;
	}

	boolean onCollectionMessage(ChatMessage event)
	{
		if (!event.getMessage().startsWith(COLLECTION_LOG_PREFIX))
		{
			return false;
		}
		pendingItem = Text.removeTags(event.getMessage()).substring(COLLECTION_LOG_PREFIX.length()).trim();
		return true;
	}

	// Either message can arrive first. Resolve the pair once, after all chat events for the tick.
	public void onGameTick(GameTick event)
	{
		if (pendingPet)
		{
			boolean heron = "Heron".equals(pendingItem) && config.receivedPet();
			soundEngine.play(heron ? Sound.THE_CRANE : Sound.NEW_PET);
		}
		else if (pendingItem != null && config.announceCollectionLog())
		{
			if (config.showChatMessages())
			{
				client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "Collection log slot: completed.", null);
			}
			soundEngine.play(Sound.COLLECTION_LOG_SLOT);
		}
		pendingPet = false;
		pendingItem = null;
	}

	public void onConfigChanged(ConfigChanged event)
	{
		if ("announceCollectionLog".equals(event.getKey()))
		{
			clientThread.invokeLater(() -> checkNotifications(client.getVarbitValue(Varbits.COLLECTION_LOG_NOTIFICATION)));
		}
	}

	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		loggedIn = state == GameState.LOGGED_IN;
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.LOGGING_IN)
		{
			pendingItem = null;
		}
		if (state != GameState.LOGGED_IN && state != GameState.LOADING)
		{
			pendingPet = false;
			lastWarning = client.getTickCount();
		}
	}

	public void reset()
	{
		loggedIn = false;
		pendingItem = null;
		pendingPet = false;
		lastWarning = -1;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == Varbits.COLLECTION_LOG_NOTIFICATION)
		{
			checkNotifications(event.getValue());
		}
	}

	private void checkNotifications(int value)
	{
		if (!loggedIn || (value != 0 && value != 2) || !config.announceCollectionLog())
		{
			return;
		}
		int tick = client.getTickCount();
		if (lastWarning == -1 || tick - lastWarning > 16)
		{
			lastWarning = tick;
			sendHighlightedMessage("Please enable \"Collection log - New addition notification\" in your game settings "
				+ "for Odablock to know when to announce it! (The chat message one, pop-up doesn't matter)");
		}
	}

	private void sendHighlightedMessage(String message)
	{
		String highlightedMessage = new ChatMessageBuilder()
			.append(ChatColorType.HIGHLIGHT)
			.append(message)
			.build();

		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage(highlightedMessage)
			.build());
	}
}
