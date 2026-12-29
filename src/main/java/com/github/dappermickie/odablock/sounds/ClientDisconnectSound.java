package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public class ClientDisconnectSound implements SoundAction
{
	private final OdablockConfig config;
	private final SoundEngine soundEngine;
	private boolean disconnectHandled;

	@Inject
	public ClientDisconnectSound(OdablockConfig config, SoundEngine soundEngine)
	{
		this.config = config;
		this.soundEngine = soundEngine;
	}

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onStart(this::reset);
	}

	public void reset(GameState initialState)
	{
		// Enabling the plugin during an existing outage must not replay it.
		disconnectHandled = initialState == GameState.CONNECTION_LOST;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			disconnectHandled = false;
		}
		else if (event.getGameState() == GameState.CONNECTION_LOST && !disconnectHandled)
		{
			// Reconnect attempts can repeat this state. Rearm only after a successful login.
			disconnectHandled = true;
			if (config.clientDisconnect())
			{
				soundEngine.play(Sound.CLIENT_DISCONNECTS);
			}
		}
	}
}
