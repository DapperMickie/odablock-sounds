package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.util.Text;

/** Shared game rules. Ordinary events go straight to the action through RuneLite. */
@Singleton
public final class SoundTriggers
{
	@Inject private Client client;
	@Inject private ClientThread clientThread;

	private final List<Consumer<GameState>> starts = new ArrayList<>();
	private final List<Runnable> stops = new ArrayList<>();
	private final List<IntConsumer> logins = new ArrayList<>();
	private final List<Runnable> logouts = new ArrayList<>();
	private final List<Runnable> resets = new ArrayList<>();
	private final List<Consumer<String>> settings = new ArrayList<>();
	private final List<Consumer<GameTick>> ticks = new ArrayList<>();
	private final List<BiPredicate<ChatMessage, String>> chat = new ArrayList<>();
	private final List<BiPredicate<ChatMessage, String>> gameMessages = new ArrayList<>();
	private final Map<Integer, Consumer<SoundEffectPlayed>> effects = new HashMap<>();
	private final EventBus scene = new EventBus();

	public void onStart(Consumer<GameState> start)
	{
		starts.add(start);
	}

	public void onStop(Runnable stop)
	{
		stops.add(stop);
	}

	public void onLogin(IntConsumer login)
	{
		logins.add(login);
	}

	/** A logout, hop or lost connection. */
	public void onLogout(Runnable logout)
	{
		logouts.add(logout);
	}

	/** Clear session state on logout, hop or disable, preserving it during a reconnect. */
	public void onReset(Runnable reset)
	{
		resets.add(reset);
		stops.add(reset);
	}

	public void onSetting(Consumer<String> setting)
	{
		settings.add(setting);
	}

	public void onTick(Consumer<GameTick> tick)
	{
		ticks.add(tick);
	}

	public void onChat(BiPredicate<ChatMessage, String> match)
	{
		chat.add(match);
	}

	public void onGameMessage(BiPredicate<ChatMessage, String> match)
	{
		gameMessages.add(match);
	}

	public void onEffect(int id, Consumer<SoundEffectPlayed> effect)
	{
		if (effects.putIfAbsent(id, effect) != null)
		{
			throw new IllegalArgumentException("Two actions replace sound effect " + id);
		}
	}

	@Subscribe
	public void onSoundEffectPlayed(SoundEffectPlayed event)
	{
		Consumer<SoundEffectPlayed> effect = effects.get(event.getSoundId());
		if (effect != null)
		{
			effect.accept(event);
		}
	}

	// Scene replay is delivered only to the plugin, even when enabled mid-session.
	public <T> void onSpawn(Class<T> type, Consumer<T> handler)
	{
		scene.register(type, handler, 0);
	}

	public void spawn(Object event)
	{
		scene.post(event);
	}

	void startUp()
	{
		GameState state = client.getGameState();
		starts.forEach(start -> start.accept(state));
		if (state == GameState.LOGGED_IN)
		{
			loggedIn();
		}
	}

	void shutDown()
	{
		stops.forEach(Runnable::run);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		switch (state)
		{
			case LOGGED_IN:
				loggedIn();
				break;
			case LOGIN_SCREEN:
			case HOPPING:
			case LOGGING_IN:
			case LOGIN_SCREEN_AUTHENTICATOR:
				resets.forEach(Runnable::run);
				// Fall through. Reconnection preserves progress but resets login timers.
			case CONNECTION_LOST:
				logouts.forEach(Runnable::run);
				break;
		}
	}

	private void loggedIn()
	{
		int tick = client.getTickCount();
		logins.forEach(login -> login.accept(tick));
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (OdablockConfig.CONFIG_GROUP.equals(event.getGroup()))
		{
			String key = event.getKey();
			clientThread.invoke(() -> settings.forEach(setting -> setting.accept(key)));
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() == GameState.LOGGED_IN && client.getLocalPlayer() != null)
		{
			for (Consumer<GameTick> tick : ticks)
			{
				tick.accept(event);
			}
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		String text = Text.standardize(event.getMessage());
		if (matches(chat, event, text))
		{
			return;
		}
		if (event.getType() == ChatMessageType.GAMEMESSAGE || event.getType() == ChatMessageType.SPAM)
		{
			matches(gameMessages, event, text);
		}
	}

	private static boolean matches(List<BiPredicate<ChatMessage, String>> rules, ChatMessage event, String text)
	{
		for (BiPredicate<ChatMessage, String> rule : rules)
		{
			if (rule.test(event, text))
			{
				return true;
			}
		}
		return false;
	}
}
