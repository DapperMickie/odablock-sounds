package com.github.dappermickie.odablock;

import com.github.dappermickie.odablock.emotes.EmoteHandler;
import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import com.github.dappermickie.odablock.sounds.CustomBarrowsFaces;
import com.github.dappermickie.odablock.sounds.CustomBarrowsFacesOverlay;
import com.github.dappermickie.odablock.sounds.SnowBalled;
import com.github.dappermickie.odablock.sounds.SoundActions;
import com.github.dappermickie.odablock.ui.OverridesNavigation;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.ui.overlay.OverlayManager;
import okhttp3.OkHttpClient;

/** Plugin-wide services and the existing background asset sequence. */
@Singleton
final class PluginRuntime
{
	@Inject private EventBus eventBus;
	@Inject private ClientThread clientThread;
	@Inject private ScheduledExecutorService executor;
	@Inject private OkHttpClient okHttpClient;
	@Inject private SoundActions actions;
	@Inject private SoundEngine soundEngine;
	@Inject private SoundOverrideService overrides;
	@Inject private EmoteHandler emoteHandler;
	@Inject private ChatRightClickManager chatMenu;
	@Inject private DebugScripts debug;
	@Inject private OverlayManager overlayManager;
	@Inject private CustomBarrowsFacesOverlay overlay;
	@Inject private OverridesNavigation navigation;
	@Inject private SnowBalled snowBalled;
	@Inject private CustomBarrowsFaces customBarrowsFaces;

	void startUp()
	{
		overrides.invalidate();
		soundEngine.startUp();
		actions.startUp();
		eventBus.register(emoteHandler);
		eventBus.register(chatMenu);
		eventBus.register(debug);
		eventBus.register(overrides);
		eventBus.register(navigation);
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

	void shutDown()
	{
		eventBus.unregister(navigation);
		eventBus.unregister(overrides);
		eventBus.unregister(debug);
		eventBus.unregister(chatMenu);
		eventBus.unregister(emoteHandler);
		actions.shutDown();
		soundEngine.close();
		emoteHandler.shutDown();
		clientThread.invoke(chatMenu::clear);
		overlayManager.remove(overlay);
		SwingUtilities.invokeLater(navigation::remove);
	}
}
