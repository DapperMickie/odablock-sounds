package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.sounds.SoundActions;
import com.github.dappermickie.odablock.sounds.SoundTriggers;
import com.google.inject.Binder;
import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Odablock Plugin",
	description = "Replace and add in-game sounds by Odablock",
	tags = {"odablock", "stats", "levels", "quests", "diary", "announce"}
)
public class OdablockPlugin extends Plugin
{
	public static final String ODABLOCK = "Odablock";

	@Inject private PluginRuntime runtime;
	@Inject private SoundTriggers triggers;

	@Override
	public void configure(Binder binder)
	{
		// Keep action instances and their callbacks in RuneLite's plugin injector.
		binder.bind(SoundActions.class);
		binder.bind(SoundTriggers.class);
	}

	@Provides
	OdablockConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(OdablockConfig.class);
	}

	@Override
	protected void startUp()
	{
		runtime.startUp();
	}

	@Override
	protected void shutDown()
	{
		runtime.shutDown();
	}

	// RuneLite replays the existing scene only to the plugin when enabled in-game.
	// Use the same path for live spawns so each event reaches its actions exactly once.
	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		triggers.spawn(event);
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned event)
	{
		triggers.spawn(event);
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		triggers.spawn(event);
	}
}
