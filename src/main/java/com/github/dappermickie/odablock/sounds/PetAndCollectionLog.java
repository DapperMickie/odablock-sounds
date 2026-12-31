package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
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
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.Text;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class PetAndCollectionLog implements SoundAction
{
	private static final String COLLECTION_LOG_PREFIX = "new item added to your collection log:";
	private static final String DUPLICATE_PET = "you have a funny feeling like you would have been followed...";
	private static final Set<String> PET_MESSAGES = Set.of(
		"you have a funny feeling like you're being followed.",
		"you feel something weird sneaking into your backpack.",
		DUPLICATE_PET
	);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;
	@Inject private ItemManager items;
	@Inject private ChatMessageManager chatMessageManager;
	@Inject private ClientThread clientThread;
	@Inject private GauntletChest gauntlet;

	private int lastWarning = -1;
	private boolean loggedIn;
	private Set<String> petNames;
	private boolean petMessage;
	private Sound loggedPet;
	private boolean ordinarySlot;
	private Unpaired previous = Unpaired.NONE;

	private enum Unpaired
	{
		NONE, PET_MESSAGE, PET_LOG
	}

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onGameMessage(this::onGameMessage);
		triggers.onSetting(this::onConfigChanged);
		triggers.onStop(this::reset);
	}

	boolean onGameMessage(ChatMessage event, String text)
	{
		if (PET_MESSAGES.contains(text))
		{
			if (!DUPLICATE_PET.equals(text))
			{
				gauntlet.recordPet();
			}
			petMessage = config.receivedPet();
			return petMessage;
		}
		if (!text.startsWith(COLLECTION_LOG_PREFIX))
		{
			return false;
		}

		String item = text.substring(COLLECTION_LOG_PREFIX.length()).trim();
		if (!gauntlet.deferSlot(item))
		{
			recordSlot(item);
		}
		return true;
	}

	private void recordSlot(String item)
	{
		if (config.receivedPet() && ("heron".equals(item) || isPet(item)))
		{
			loggedPet = "heron".equals(item) ? Sound.THE_CRANE : Sound.NEW_PET;
		}
		else
		{
			ordinarySlot = true;
		}
	}

	// RuneLite's pet enum uses item IDs. Resolve it only on the first relevant unlock.
	private boolean isPet(String item)
	{
		if (petNames == null)
		{
			EnumComposition pets = client.getEnum(EnumID.PETS);
			if (pets == null || pets.getIntVals() == null)
			{
				return false;
			}
			petNames = new HashSet<>();
			for (int id : pets.getIntVals())
			{
				petNames.add(Text.standardize(items.getItemComposition(id).getName()));
			}
		}
		return petNames.contains(item);
	}

	// RuneLite's LootManager posts ServerNpcLoot during its own GameTick handler.
	@Subscribe(priority = -1)
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
		{
			return;
		}
		checkGauntletChest();

		// A named pet is conclusive. An unnamed message waits one extra tick for its item.
		boolean newMessage = petMessage && previous != Unpaired.PET_LOG;
		boolean waiting = previous == Unpaired.PET_MESSAGE;
		previous = Unpaired.NONE;
		if (loggedPet != null)
		{
			soundEngine.play(loggedPet);
			if (!petMessage && !waiting)
			{
				previous = Unpaired.PET_LOG;
			}
		}
		else if (waiting)
		{
			soundEngine.play(Sound.NEW_PET);
		}
		else if (newMessage)
		{
			previous = Unpaired.PET_MESSAGE;
		}

		// If item metadata is unavailable, the accompanying pet message still takes priority.
		if (ordinarySlot && (petNames != null || (!newMessage && !waiting)) && config.announceCollectionLog())
		{
			announceSlot();
			soundEngine.play(Sound.COLLECTION_LOG_SLOT);
		}
		petMessage = false;
		loggedPet = null;
		ordinarySlot = false;
	}

	private void checkGauntletChest()
	{
		boolean chest = gauntlet.hasLoot();
		if (chest)
		{
			petMessage = false;
			previous = Unpaired.NONE;
		}
		if (!gauntlet.finishTick(ordinarySlot || loggedPet != null))
		{
			return;
		}
		if (chest)
		{
			if (gauntlet.slot() != null && config.announceCollectionLog())
			{
				announceSlot();
			}
			soundEngine.play(gauntlet.sound());
		}
		else if (gauntlet.slot() != null)
		{
			recordSlot(gauntlet.slot());
		}
		gauntlet.reset();
	}

	private void announceSlot()
	{
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "Collection log slot: completed.", null);
		}
	}

	private void onConfigChanged(String key)
	{
		if ("announceCollectionLog".equals(key))
		{
			clientThread.invokeLater(() -> checkNotifications(client.getVarbitValue(Varbits.COLLECTION_LOG_NOTIFICATION)));
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		loggedIn = state == GameState.LOGGED_IN;
		if (state != GameState.LOGGED_IN && state != GameState.LOADING)
		{
			clearReward();
			lastWarning = client.getTickCount();
		}
	}

	private void clearReward()
	{
		gauntlet.reset();
		petMessage = false;
		loggedPet = null;
		ordinarySlot = false;
		previous = Unpaired.NONE;
	}

	public void reset()
	{
		loggedIn = false;
		clearReward();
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
