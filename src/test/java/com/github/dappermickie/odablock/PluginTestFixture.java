package com.github.dappermickie.odablock;

import com.google.gson.Gson;
import com.google.inject.Guice;
import com.google.inject.Injector;
import java.util.concurrent.ScheduledExecutorService;
import javax.swing.SwingUtilities;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.game.ChatIconManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.NpcUtil;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.overlay.OverlayManager;
import okhttp3.OkHttpClient;
import org.junit.After;
import org.junit.Before;

import static org.mockito.Mockito.*;

/** Start the real plugin with RuneLite's event bus, without an account, network or audio device. */
public abstract class PluginTestFixture
{
	protected final EventBus bus = new EventBus(error -> { throw new AssertionError(error); });
	protected final Client client = mock(Client.class);
	protected final Player local = mock(Player.class);
	protected final OdablockConfig config = mock(OdablockConfig.class);
	protected final SoundEngine engine = mock(SoundEngine.class);
	protected final ItemManager items = mock(ItemManager.class);
	protected final ClientThread clientThread = mock(ClientThread.class);
	final TestPlugin plugin = new TestPlugin();

	static class TestPlugin extends OdablockPlugin
	{
		void install(Injector injector)
		{
			this.injector = injector;
			injector.injectMembers(this);
		}
	}

	@Before
	public void start() throws Exception
	{
		when(client.getLocalPlayer()).thenReturn(local);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getTickCount()).thenReturn(10);
		doAnswer(call -> {
			call.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		doAnswer(call -> {
			call.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));
		ConfigManager configs = mock(ConfigManager.class);
		when(configs.getConfig(OdablockConfig.class)).thenReturn(config);
		Injector runeLite = Guice.createInjector(binder -> {
			binder.bind(Client.class).toInstance(client);
			binder.bind(EventBus.class).toInstance(bus);
			binder.bind(ClientThread.class).toProvider(() -> clientThread);
			binder.bind(SoundEngine.class).toProvider(() -> engine);
			binder.bind(ConfigManager.class).toProvider(() -> configs);
			binder.bind(OverlayManager.class).toProvider(() -> mock(OverlayManager.class));
			binder.bind(ClientToolbar.class).toProvider(() -> mock(ClientToolbar.class));
			binder.bind(ChatMessageManager.class).toProvider(() -> mock(ChatMessageManager.class));
			binder.bind(ChatIconManager.class).toProvider(() -> mock(ChatIconManager.class));
			binder.bind(ItemManager.class).toProvider(() -> items);
			binder.bind(NpcUtil.class).toProvider(() -> mock(NpcUtil.class));
			binder.bind(ScheduledExecutorService.class).toInstance(mock(ScheduledExecutorService.class));
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(Gson.class).toInstance(new Gson());
		});
		plugin.install(runeLite.createChildInjector(plugin));
		plugin.startUp();
		bus.register(plugin);
		// Finish the queued sidebar read before the test starts stubbing more config values.
		SwingUtilities.invokeAndWait(() -> {});
		clearInvocations(config, client, engine);
	}

	@After
	public void stop()
	{
		bus.unregister(plugin);
		plugin.shutDown();
	}

	void chat(ChatMessageType type, String sender, String message)
	{
		bus.post(new ChatMessage(null, type, sender, message, "", 0));
	}

	protected void changeState(GameState state)
	{
		when(client.getGameState()).thenReturn(state);
		GameStateChanged change = new GameStateChanged();
		change.setGameState(state);
		bus.post(change);
	}
}
