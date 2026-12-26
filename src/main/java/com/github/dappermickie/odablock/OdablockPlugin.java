package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.emotes.EmoteHandler;
import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import com.github.dappermickie.odablock.sounds.*;
import com.github.dappermickie.odablock.ui.OverridesNavigation;
import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import okhttp3.OkHttpClient;

@PluginDescriptor(
	name = "Odablock Plugin",
	description = "Replace and add in-game sounds by Odablock",
	tags = {"odablock", "stats", "levels", "quests", "diary", "announce"}
)
public class OdablockPlugin extends Plugin
{
	public static final String ODABLOCK = "Odablock";

	// RuneLite registers the plugin itself. These are the additional, plugin-scoped listeners.
	static final List<Class<?>> LISTENERS = List.of(
		GameSession.class, SoundEffects.class, ChatSounds.class, InteractionSounds.class,
		AchievementDiaries.class, PetAndCollectionLog.class, LevelUp.class, ItemDrop.class,
		KillingPlayer.class, KillingRat.class, NightmareParasite.class, SnowBalled.class,
		CoxSounds.class, TfaChestLight.class, TobChestLight.class,
		EmoteHandler.class, ChatRightClickManager.class, DebugScripts.class, SoundOverrideService.class
	);

	@Inject private EventBus eventBus;
	@Inject private ClientThread clientThread;
	@Inject private ScheduledExecutorService executor;
	@Inject private OkHttpClient okHttpClient;
	@Inject private OdablockConfig config;
	@Inject private GameSession session;
	@Inject private RandomEventSpawned randomEvents;
	@Inject private TfaChestLight tfa;
	@Inject private ToaChestLight toa;
	@Inject private TobChestLight tob;
	@Inject private CoxSounds cox;
	@Inject private SnowBalled snowBalled;
	@Inject private SoundEngine soundEngine;
	@Inject private SoundOverrideService overrides;
	@Inject private EmoteHandler emoteHandler;
	@Inject private OverlayManager overlayManager;
	@Inject private CustomBarrowsFaces customBarrowsFaces;
	@Inject private CustomBarrowsFacesOverlay overlay;
	@Inject private OverridesNavigation navigation;

	private final List<Object> listeners = new ArrayList<>();

	@Provides
	OdablockConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(OdablockConfig.class);
	}

	@Override
	protected void startUp()
	{
		for (Class<?> type : LISTENERS)
		{
			listeners.add(getInjector().getInstance(type));
		}
		overrides.invalidate();
		soundEngine.startUp();
		clientThread.invoke(session::startUp);
		listeners.forEach(eventBus::register);
		emoteHandler.loadEmotes();
		SwingUtilities.invokeLater(navigation::refresh);
		overlayManager.add(overlay);
		executor.submit(this::downloadAssets);
	}

	private void downloadAssets()
	{
		snowBalled.loadUsers();
		PlayerKillLineManager.setup(okHttpClient);
		SoundFileManager.ensureDownloadDirectoryExists();
		SoundFileManager.downloadAllMissingSounds(okHttpClient);
		overrides.refreshFiles();
		SoundFileManager.downloadMissingBarrowsFaces(okHttpClient);
		SnowballUserManager.ensureDownloadDirectoryExists();
		SnowballUserManager.downloadSnowballUsers(okHttpClient);
		snowBalled.loadUsers();
		customBarrowsFaces.reloadImages();
	}

	@Override
	protected void shutDown()
	{
		listeners.forEach(eventBus::unregister);
		listeners.clear();
		soundEngine.close();
		emoteHandler.shutDown();
		clientThread.invoke(session::shutDown);
		overlayManager.remove(overlay);
		SwingUtilities.invokeLater(navigation::remove);
	}

	// RuneLite replays the loaded scene to the plugin alone when enabled in-game.
	// Use this same path for live spawns so each handler sees each event once.
	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		toa.onGameObjectSpawned(event);
		tob.onGameObjectSpawned(event);
		cox.onGameObjectSpawned(event);
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned event)
	{
		toa.onWallObjectSpawned(event);
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		randomEvents.onNpcSpawned(event);
		tfa.onNpcSpawned(event);
	}

	@Subscribe(priority = -1)
	public void onProfileChanged(ProfileChanged event)
	{
		// Run after the override service invalidates the previous profile's selections.
		SwingUtilities.invokeLater(navigation::profileChanged);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!OdablockConfig.CONFIG_GROUP.equals(event.getGroup()))
		{
			return;
		}

		String key = event.getKey();
		if ("announcementVolume".equals(key) && config.announcementVolume() <= 0)
		{
			soundEngine.stopManagedClip();
		}
		if ("showSidebar".equals(key))
		{
			SwingUtilities.invokeLater(navigation::refresh);
		}
		if (key.startsWith("customBarrows"))
		{
			executor.submit(customBarrowsFaces::reloadImages);
		}
		clientThread.invoke(() -> session.onConfigChanged(event));
	}
}
