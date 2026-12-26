package com.github.dappermickie.odablock;

import com.google.gson.Gson;
import com.google.inject.Guice;
import com.google.inject.Injector;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import javax.swing.SwingUtilities;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.Skill;
import net.runelite.api.Varbits;
import net.runelite.api.WallObject;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.events.PlayerLootReceived;
import net.runelite.client.game.ChatIconManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.game.NpcUtil;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.overlay.OverlayManager;
import okhttp3.OkHttpClient;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static net.runelite.api.ChatMessageType.GAMEMESSAGE;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Start the real plugin with RuneLite's event bus, without an account, network or audio device. */
public class PluginEventsTest
{
	private final EventBus bus = new EventBus(error -> { throw new AssertionError(error); });
	private final Client client = mock(Client.class);
	private final Player local = mock(Player.class);
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final SoundEngine engine = mock(SoundEngine.class);
	private final ItemManager items = mock(ItemManager.class);
	private final ClientThread clientThread = mock(ClientThread.class);
	private final TestPlugin plugin = new TestPlugin();

	private static class TestPlugin extends OdablockPlugin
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
		plugin.install(Guice.createInjector(binder -> {
			binder.bind(Client.class).toInstance(client);
			binder.bind(EventBus.class).toInstance(bus);
			binder.bind(OdablockConfig.class).toInstance(config);
			binder.bind(ClientThread.class).toProvider(() -> clientThread);
			binder.bind(SoundEngine.class).toProvider(() -> engine);
			binder.bind(ConfigManager.class).toProvider(() -> mock(ConfigManager.class));
			binder.bind(OverlayManager.class).toProvider(() -> mock(OverlayManager.class));
			binder.bind(ClientToolbar.class).toProvider(() -> mock(ClientToolbar.class));
			binder.bind(ChatMessageManager.class).toProvider(() -> mock(ChatMessageManager.class));
			binder.bind(ChatIconManager.class).toProvider(() -> mock(ChatIconManager.class));
			binder.bind(ItemManager.class).toProvider(() -> items);
			binder.bind(NpcUtil.class).toProvider(() -> mock(NpcUtil.class));
			binder.bind(ScheduledExecutorService.class).toInstance(mock(ScheduledExecutorService.class));
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(Gson.class).toInstance(new Gson());
		}));
		plugin.startUp();
		bus.register(plugin);
		// Finish the queued sidebar read before the test starts stubbing more config values.
		SwingUtilities.invokeAndWait(() -> {});
	}

	@After
	public void stop()
	{
		bus.unregister(plugin);
		plugin.shutDown();
	}

	@Test
	public void clientCanStartBeforeVarbitsAreAvailable()
	{
		plugin.shutDown();
		when(client.getGameState()).thenReturn(GameState.STARTING);
		doThrow(new AssertionError("Varbits unavailable before login")).when(client).getVarbitValue(anyInt());
		plugin.startUp();
	}

	@Test
	public void enablingInAnExistingSceneReplaysSpawnsToThePluginAlone()
	{
		// RuneLite's GameEventManager registers only the plugin on its temporary event bus.
		EventBus replay = new EventBus(error -> { throw new AssertionError(error); });
		replay.register(plugin);
		when(config.coxPurpleChest()).thenReturn(true);
		when(client.getVarbitValue(5456)).thenReturn(2);
		spawn(replay, 28848);
		verify(engine).play(Sound.GETTING_PURPLE);

		when(config.toaWhiteChest()).thenReturn(true);
		WallObject wall = mock(WallObject.class);
		when(wall.getId()).thenReturn(46221);
		WallObjectSpawned sarcophagus = new WallObjectSpawned();
		sarcophagus.setWallObject(wall);
		replay.post(sarcophagus);
		verify(engine).play(Sound.WHITE_LIGHT_AFTER_RAID);

		when(config.randomEventSpawned()).thenReturn(true);
		NPC npc = mock(NPC.class);
		when(npc.getId()).thenReturn(NpcID.MACRO_BEEKEEPER_INVITATION);
		when(npc.getInteracting()).thenReturn(local);
		replay.post(new NpcSpawned(npc));
		when(client.getTickCount()).thenReturn(13);
		bus.post(new GameTick());
		verify(engine).play(Sound.GETTING_RAGGED);
	}

	@Test
	public void stoppingDetachesListenersAndRestartDoesNotDuplicateThem()
	{
		when(config.bankPin()).thenReturn(true);
		SoundEffectPlayed pin = new SoundEffectPlayed(null);
		pin.setSoundId(1041);
		bus.post(pin);
		assertTrue(pin.isConsumed());
		plugin.shutDown();
		pin.setConsumed(false);
		bus.post(pin);
		assertFalse(pin.isConsumed());
		plugin.startUp();
		bus.post(pin);
		assertTrue(pin.isConsumed());
		verify(engine, times(2)).play(Sound.TYPING_IN_BANKPIN);
	}

	@Test
	public void messagesKeepTypeAndSenderGuardsAndChatAttribution()
	{
		when(config.announceQuestCompletion()).thenReturn(true);
		when(config.announceCombatAchievement()).thenReturn(true);
		when(config.giveBone()).thenReturn(true);
		when(config.showChatMessages()).thenReturn(true);
		when(config.acceptTrade()).thenReturn(true);
		when(config.freezeSound()).thenReturn(true);
		when(config.phoenixNecklace()).thenReturn(true);

		String quest = "Congratulations, you've completed a quest: Dragon Slayer";
		chat(ChatMessageType.PUBLICCHAT, "another player", quest);
		chat(ChatMessageType.PUBLICCHAT, "another player", "Accepted trade.");
		chat(GAMEMESSAGE, "", "Accepted trade.");
		chat(GAMEMESSAGE, "", quest);
		chat(ChatMessageType.SPAM, "", "CA_ID:1|Congratulations, you've completed an elite combat task: Test");
		chat(GAMEMESSAGE, "", "You give the dog some nice big bones.");
		chat(GAMEMESSAGE, "", "<col=ef1020>You have been frozen!</col>");
		chat(GAMEMESSAGE, "", "Your phoenix necklace heals you, but is destroyed in the process.");
		verify(engine).play(Sound.ACCEPTED_TRADE);
		verify(engine).play(Sound.QUEST);
		verify(engine).play(Sound.COMBAT_TASK);
		verify(engine).play(Sound.EASTER_EGG_STRAYDOG_BONE);
		verify(engine).play(Sound.FREEZE);
		verify(engine).play(Sound.PHOENIX_NECKLACE);
		verify(client).addChatMessage(ChatMessageType.PUBLICCHAT, "Stella", "Who's a good doggy?", null);
	}

	@Test
	public void heronSupersedesBothTheCollectionLogAndTheOrdinaryPet()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		chat(GAMEMESSAGE, "", "New item added to your collection log: <col=ff0000>Heron</col>");
		bus.post(new GameTick());
		bus.post(new GameTick());
		verify(engine).play(Sound.THE_CRANE);
		verify(engine, never()).play(Sound.NEW_PET);
		verify(engine, never()).play(Sound.COLLECTION_LOG_SLOT);

		chat(GAMEMESSAGE, "", "New item added to your collection log: Bones");
		bus.post(new GameTick());
		verify(engine).play(Sound.COLLECTION_LOG_SLOT);
		chat(GAMEMESSAGE, "", "You feel something weird sneaking into your backpack.");
		bus.post(new GameTick());
		verify(engine).play(Sound.NEW_PET);
	}

	@Test
	public void deathMenusWidgetsAndVarbitsRouteOnlyMatchingActions()
	{
		when(config.announceDeath()).thenReturn(true);
		when(config.declineTrade()).thenReturn(true);
		when(config.dismissRandomEvent()).thenReturn(true);
		when(config.welcomeScreen()).thenReturn(true);
		when(config.vengeance()).thenReturn(true);
		bus.post(new ActorDeath(mock(Player.class)));
		bus.post(new ActorDeath(local));
		verify(engine).play(Sound.DEATH);

		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getOption()).thenReturn("Decline");
		for (int group : List.of(123, 335, 334))
		{
			when(entry.getParam1()).thenReturn(group << 16);
			bus.post(new MenuOptionClicked(entry));
		}
		verify(engine, times(2)).play(Sound.DECLINE_TRADE);
		Widget widget = mock(Widget.class);
		when(entry.getOption()).thenReturn("Dismiss");
		when(entry.getWidget()).thenReturn(widget);
		for (int id : List.of(983062, 983048, 983103, 1))
		{
			when(widget.getId()).thenReturn(id);
			bus.post(new MenuOptionClicked(entry));
		}
		verify(engine).play(Sound.DISMISSING_RANDOM_EVENT);

		WidgetLoaded welcome = new WidgetLoaded();
		welcome.setGroupId(InterfaceID.WelcomeScreen.TITLE >>> 16);
		when(client.getWidget(InterfaceID.WelcomeScreen.TITLE)).thenReturn(widget);
		bus.post(welcome);
		verify(engine).play(Sound.WELCOME_SCREEN);
		VarbitChanged change = new VarbitChanged();
		change.setVarbitId(2450);
		change.setVarpId(439);
		change.setValue(1);
		bus.post(change);
		verify(engine).play(Sound.VENGEANCE);
	}

	@Test
	public void disconnectPlaysOncePerOutageAndNotOnHops()
	{
		when(config.clientDisconnect()).thenReturn(true);
		for (GameState state : List.of(GameState.HOPPING, GameState.LOGGED_IN, GameState.CONNECTION_LOST,
			GameState.CONNECTION_LOST, GameState.LOGGED_IN, GameState.CONNECTION_LOST))
		{
			changeState(state);
		}
		verify(engine, times(2)).play(Sound.CLIENT_DISCONNECTS);
	}

	@Test
	public void tombsChestIsDeduplicatedAcrossLoadingAndOpeningIsIndependent()
	{
		when(config.toaPurpleChest()).thenReturn(true);
		when(config.toaWhiteChest()).thenReturn(true);
		when(config.toaPurpleChestOpens()).thenReturn(true);
		WallObject wall = mock(WallObject.class);
		when(wall.getId()).thenReturn(46221);
		WallObjectSpawned reward = new WallObjectSpawned();
		reward.setWallObject(wall);
		when(client.getVarbitValue(14373)).thenReturn(1);
		bus.post(reward);
		changeState(GameState.LOADING);
		bus.post(reward);
		verify(engine).play(Sound.GETTING_PURPLE);
		changeState(GameState.HOPPING);
		when(client.getVarbitValue(14373)).thenReturn(0);
		bus.post(reward);
		verify(engine).play(Sound.WHITE_LIGHT_AFTER_RAID);
		spawn(44934);
		verify(engine).play(Sound.TOA_CHEST_OPENS);
	}

	@Test
	public void parasiteOnlyTriggersOnceForALocalTarget()
	{
		when(config.nightmareParasite()).thenReturn(true);
		Projectile projectile = mock(Projectile.class);
		when(projectile.getId()).thenReturn(SpotanimID.NIGHTMARE_PARASITE_TRAVEL);
		when(projectile.getTargetActor()).thenReturn(mock(NPC.class), local);
		ProjectileMoved event = new ProjectileMoved();
		event.setProjectile(projectile);
		bus.post(event);
		verify(engine, never()).play(Sound.NIGHTMARE_PARASITE);
		bus.post(event);
		bus.post(event);
		verify(engine).play(Sound.NIGHTMARE_PARASITE);
	}

	@Test
	public void unrelatedObjectSpawnsDoNotReadConfigOrResolveDefinitions()
	{
		clearInvocations(config, client);
		spawn(1234);
		verifyNoInteractions(config);
		verify(client, never()).getObjectDefinition(anyInt());
	}

	@Test
	public void chambersWaitsForALightAndRearmsOnDespawn()
	{
		when(config.coxWhiteChest()).thenReturn(true);
		when(config.coxPurpleChest()).thenReturn(true);
		when(client.getVarbitValue(5456)).thenReturn(0, 2, 1);
		GameObject light = spawn(28848);
		verify(engine, never()).play(any());
		bus.post(new GameTick());
		spawn(28848);
		bus.post(new GameTick());
		verify(engine).play(Sound.GETTING_PURPLE);
		verify(engine, never()).play(Sound.WHITE_LIGHT_AFTER_RAID);
		GameObjectDespawned despawn = new GameObjectDespawned();
		despawn.setGameObject(light);
		bus.post(despawn);
		spawn(28848);
		verify(engine).play(Sound.WHITE_LIGHT_AFTER_RAID);
	}

	@Test
	public void theatreCountsUniqueChestsAndRecognizesAnotherRaidersPurple()
	{
		when(config.tobWhiteChest()).thenReturn(true);
		when(config.tobPurpleChest()).thenReturn(true);
		when(client.getVarcMap()).thenReturn(Map.of(330, "One", 331, "Two"));
		theatreState(1);
		theatreState(2);
		bus.post(new GameTick());
		theatreChest(33086, 32992);
		spawn(33086);
		verify(engine, never()).play(any());
		theatreChest(33087, 32991);
		verify(engine).play(Sound.GETTING_PURPLE);
		theatreState(1);
		theatreState(2);
		bus.post(new GameTick());
		theatreChest(33086, 32992);
		theatreChest(33087, 32992);
		verify(engine).play(Sound.WHITE_LIGHT_AFTER_RAID);
	}

	@Test
	public void theatreSpectatorsDoNotAnnounceRewards()
	{
		when(config.tobPurpleChest()).thenReturn(true);
		when(client.getVarcMap()).thenReturn(Map.of(330, "Spectating"));
		theatreState(2);
		bus.post(new GameTick());
		theatreChest(33086, 32991);
		verify(engine, never()).play(any());
	}

	@Test
	public void petAndCollectionLogCanArriveInEitherOrderAndDoNotSurviveRestart()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		chat(GAMEMESSAGE, "", "New item added to your collection log: Heron");
		chat(GAMEMESSAGE, "", "You have a funny feeling like you would have been followed...");
		bus.post(new GameTick());
		verify(engine).play(Sound.THE_CRANE);
		chat(GAMEMESSAGE, "", "New item added to your collection log: Bones");
		plugin.shutDown();
		plugin.startUp();
		bus.post(new GameTick());
		verify(engine, never()).play(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void levelMilestonesTakePrecedenceAndLoginSyncIsSilent()
	{
		when(config.announceLevelUp()).thenReturn(true);
		when(config.announceLevel99()).thenReturn(true);
		when(config.announceMaxTotalLevel()).thenReturn(true);
		stat(Skill.ATTACK, 83, 2372);
		verify(engine, never()).play(any());
		when(client.getTickCount()).thenReturn(12);
		stat(Skill.ATTACK, 174, 2373);
		stat(Skill.ATTACK, 13034431, 2374);
		stat(Skill.DEFENCE, 13034431, 2376);
		verify(engine).play(Sound.LEVEL_UP);
		verify(engine).play(Sound.REGULAR_GAMON);
		verify(engine).play(Sound.BIG_GAMON);
		when(client.getWorld()).thenReturn(558);
		stat(Skill.MINING, 83, 2377);
		verify(engine, times(3)).play(any());
	}

	@Test
	public void lootThresholdAppliesPerStackToNpcAndPlayerDrops()
	{
		when(config.itemDrop()).thenReturn(true);
		when(config.itemDropMinGeValue()).thenReturn(1000);
		ItemComposition coins = mock(ItemComposition.class);
		when(coins.getNote()).thenReturn(-1);
		when(items.getItemComposition(ItemID.COINS_995)).thenReturn(coins);
		ItemComposition note = mock(ItemComposition.class);
		when(note.getLinkedNoteId()).thenReturn(124);
		when(items.getItemComposition(123)).thenReturn(note);
		when(items.getItemPrice(124)).thenReturn(500L);
		NPC npc = mock(NPC.class);
		bus.post(new NpcLootReceived(npc, List.of(new ItemStack(ItemID.COINS_995, 999), new ItemStack(123, 1))));
		verify(engine, never()).play(Sound.ITEM_DROP);
		bus.post(new NpcLootReceived(npc, List.of(new ItemStack(123, 2), new ItemStack(ItemID.COINS_995, 1500))));
		bus.post(new PlayerLootReceived(local, List.of(new ItemStack(ItemID.COINS_995, 1000))));
		verify(engine, times(2)).play(Sound.ITEM_DROP);
	}

	@Test
	public void axeUsesTheEquippedItemAndAllFourStances()
	{
		when(config.dhAxe()).thenReturn(true);
		ItemContainer equipment = mock(ItemContainer.class);
		when(client.getItemContainer(InventoryID.EQUIPMENT)).thenReturn(equipment);
		when(equipment.getItem(anyInt())).thenReturn(new Item(ItemID.DHAROKS_GREATAXE, 1));
		varp(843, 1);
		varp(43, 0);
		varp(46, 1);
		verify(engine).play(Sound.DH_AXE_CHOP);
		when(client.getTickCount()).thenReturn(16);
		varp(43, 1);
		varp(46, 2);
		verify(engine).play(Sound.DH_AXE_HACK);
		when(client.getTickCount()).thenReturn(22);
		varp(43, 2);
		verify(engine).play(Sound.DH_AXE_SMASH);
		when(client.getTickCount()).thenReturn(28);
		varp(43, 3);
		varp(46, 3);
		verify(engine).play(Sound.DH_AXE_BLOCK);
	}

	@Test
	public void runRequiresTheToggleAndAnInactiveRunVarp()
	{
		when(config.turnOnRun()).thenReturn(true);
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getOption()).thenReturn("Toggle Run");
		varp(173, 1);
		bus.post(new MenuOptionClicked(entry));
		verify(engine, never()).play(Sound.TURNING_ON_RUN);
		varp(173, 0);
		bus.post(new MenuOptionClicked(entry));
		bus.post(new MenuOptionClicked(entry));
		verify(engine).play(Sound.TURNING_ON_RUN);
	}

	@Test
	public void randomEventWaitsForInteractionAndDropsPendingChecksOnHop()
	{
		when(config.randomEventSpawned()).thenReturn(true);
		NPC npc = mock(NPC.class);
		when(npc.getId()).thenReturn(NpcID.MACRO_BEEKEEPER_INVITATION);
		when(npc.getInteracting()).thenReturn(local);
		bus.post(new NpcSpawned(npc));
		when(client.getTickCount()).thenReturn(12);
		bus.post(new GameTick());
		verify(engine, never()).play(Sound.GETTING_RAGGED);
		when(client.getTickCount()).thenReturn(13);
		bus.post(new GameTick());
		bus.post(new NpcSpawned(npc));
		changeState(GameState.HOPPING);
		changeState(GameState.LOGGED_IN);
		when(client.getTickCount()).thenReturn(17);
		bus.post(new GameTick());
		verify(engine).play(Sound.GETTING_RAGGED);
	}

	@Test
	public void onlyOurVolumeSettingCanStopMusic()
	{
		ConfigChanged change = new ConfigChanged();
		change.setKey("announcementVolume");
		change.setGroup("anotherPlugin");
		bus.post(change);
		verify(engine, never()).stopManagedClip();
		change.setGroup(OdablockConfig.CONFIG_GROUP);
		bus.post(change);
		verify(engine).stopManagedClip();
	}

	private void stat(Skill skill, int xp, int total)
	{
		when(client.getSkillExperience(skill)).thenReturn(xp);
		when(client.getTotalLevel()).thenReturn(total);
		bus.post(new StatChanged(skill, xp, 0, 0));
	}

	private void varp(int id, int value)
	{
		VarbitChanged change = new VarbitChanged();
		change.setVarbitId(-1);
		change.setVarpId(id);
		change.setValue(value);
		bus.post(change);
	}

	private void theatreState(int state)
	{
		VarbitChanged change = new VarbitChanged();
		change.setVarbitId(Varbits.THEATRE_OF_BLOOD);
		change.setValue(state);
		bus.post(change);
	}

	private void theatreChest(int id, int type)
	{
		ObjectComposition definition = mock(ObjectComposition.class);
		ObjectComposition chest = mock(ObjectComposition.class);
		when(client.getObjectDefinition(id)).thenReturn(definition);
		when(definition.getImpostor()).thenReturn(chest);
		when(chest.getId()).thenReturn(type);
		spawn(id);
	}

	private GameObject spawn(int id)
	{
		return spawn(bus, id);
	}

	private GameObject spawn(EventBus target, int id)
	{
		GameObject object = mock(GameObject.class);
		when(object.getId()).thenReturn(id);
		GameObjectSpawned event = new GameObjectSpawned();
		event.setGameObject(object);
		target.post(event);
		return object;
	}

	private void chat(ChatMessageType type, String sender, String message)
	{
		bus.post(new ChatMessage(null, type, sender, message, "", 0));
	}

	private void changeState(GameState state)
	{
		when(client.getGameState()).thenReturn(state);
		GameStateChanged change = new GameStateChanged();
		change.setGameState(state);
		bus.post(change);
	}
}
