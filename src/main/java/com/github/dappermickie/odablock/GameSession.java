package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.livestreams.LivestreamManager;
import com.github.dappermickie.odablock.notifications.NotificationManager;
import com.github.dappermickie.odablock.sounds.*;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;

/** Shared login baselines and order-sensitive work, confined to the client thread. */
@Singleton
public final class GameSession
{
	@Inject private Client client;
	@Inject private SoundEngine soundEngine;
	@Inject private SoundEffects effects;
	@Inject private ClientDisconnectSound disconnect;
	@Inject private LevelUp levelUp;
	@Inject private AchievementDiaries diaries;
	@Inject private PetDog dog;
	@Inject private PetAndCollectionLog rewards;
	@Inject private RandomEventSpawned randomEvents;
	@Inject private TfaChestLight tfa;
	@Inject private ToaChestLight toa;
	@Inject private TobChestLight tob;
	@Inject private CoxSounds cox;
	@Inject private OdablockWarriors music;
	@Inject private CustomBarrowsFaces faces;
	@Inject private LivestreamManager streams;
	@Inject private NotificationManager notifications;
	@Inject private ChatRightClickManager chatMenu;

	void startUp()
	{
		GameState state = client.getGameState();
		disconnect.reset(state);
		tob.startUp(state);
		if (state == GameState.LOGGED_IN)
		{
			diaries.setOldAchievementDiaries();
			loggedIn();
		}
		else
		{
			clearProgress();
			diaries.setLastLoginTick(-1);
			effects.setLoginTick(-1);
		}
		streams.startUp();
		notifications.startUp();
	}

	void shutDown()
	{
		effects.setLoginTick(-1);
		rewards.reset();
		tfa.reset();
		toa.reset();
		clearProgress();
		music.shutDown();
		streams.shutDown();
		notifications.shutDown();
		faces.shutDown();
		chatMenu.clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		disconnect.onGameStateChanged(event);
		tfa.onGameStateChanged(event);
		toa.onGameStateChanged(event);
		rewards.onGameStateChanged(event);
		GameState state = event.getGameState();
		if (state != GameState.LOGGED_IN && state != GameState.LOADING)
		{
			soundEngine.stopManagedClip();
			faces.resetAnimation();
		}
		switch (state)
		{
			case LOGIN_SCREEN:
			case HOPPING:
			case LOGGING_IN:
			case LOGIN_SCREEN_AUTHENTICATOR:
				clearProgress();
				// Fall through. Reconnection preserves experience but resets login timers.
			case CONNECTION_LOST:
				streams.resetStateForWorldHopOrLogin();
				notifications.resetStateForWorldHopOrLogin();
				diaries.setLastLoginTick(-1);
				effects.setLoginTick(-1);
				break;
			case LOGGED_IN:
				loggedIn();
				break;
		}
	}

	private void loggedIn()
	{
		int tick = client.getTickCount();
		levelUp.setOldExperience();
		levelUp.setLastLoginTick(tick);
		diaries.setLastLoginTick(tick);
		effects.setLoginTick(tick);
	}

	private void clearProgress()
	{
		cox.reset();
		randomEvents.reset();
		levelUp.clear();
		diaries.clearOldAchievementDiaries();
	}

	void onConfigChanged(ConfigChanged event)
	{
		rewards.onConfigChanged(event);
		music.onConfigChanged(event.getKey());
		if ("livestream".equals(event.getKey()))
		{
			streams.resetStateForWorldHopOrLogin();
		}
		if ("notification".equals(event.getKey()))
		{
			notifications.resetStateForWorldHopOrLogin();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}
		int tick = client.getTickCount();
		effects.onTick(tick, local);
		tob.onGameTick(event);
		cox.onGameTick(event);
		tfa.onGameTick(event);
		toa.onGameTick(event);
		randomEvents.onGameTick(event);
		streams.onGameTick(event);
		notifications.onGameTick(event);
		rewards.onGameTick(event);
		faces.onGameTick();
		music.onGameTick(event);
		dog.cleanupTicks(tick);
	}
}
