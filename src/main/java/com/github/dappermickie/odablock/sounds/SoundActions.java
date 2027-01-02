package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.livestreams.LivestreamManager;
import com.github.dappermickie.odablock.notifications.NotificationManager;
import com.google.inject.Inject;
import com.google.inject.Injector;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Singleton;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;

/** Register each action once. The first matching chat rule in each channel wins. */
@Singleton
public final class SoundActions
{
	private static final List<Class<? extends SoundAction>> TYPES = List.of(
		Trade.class, PetDog.class, KillingRat.class, PetAndCollectionLog.class,
		AchievementMessages.class, KillingPlayer.class, Freeze.class, CryptSound.class, PhoenixNecklace.class,
		BankPin.class, ZebakRoar.class, RubyBoltProc.class, WeaponSpecials.class, PrayerSounds.class,
		Death.class, Vengeance.class, DhAxe.class, NightmareParasite.class,
		AchievementDiaries.class, LevelUp.class, ItemDrop.class, RandomEventSpawned.class,
		TobChestLight.class, CoxSounds.class, TfaChestLight.class, ToaChestLight.class,
		PkChest.class, EmptyChestSound.class, GauntletChest.class, CustomBarrowsFaces.class, SnowBalled.class,
		TurnOnRun.class, ReportPlayer.class, Hairdresser.class, WelcomeScreenSound.class,
		ClientDisconnectSound.class, LivestreamManager.class, NotificationManager.class, OdablockWarriors.class
	);

	private final List<SoundAction> actions = new ArrayList<>();
	private final SoundTriggers triggers;
	private final EventBus eventBus;
	private final ClientThread clientThread;

	@Inject
	public SoundActions(Injector injector, SoundTriggers triggers, EventBus eventBus, ClientThread clientThread)
	{
		this.triggers = triggers;
		this.eventBus = eventBus;
		this.clientThread = clientThread;
		for (Class<? extends SoundAction> type : TYPES)
		{
			SoundAction action = injector.getInstance(type);
			action.bind(triggers);
			actions.add(action);
		}
	}

	public void startUp()
	{
		clientThread.invoke(triggers::startUp);
		eventBus.register(triggers);
		actions.forEach(eventBus::register);
	}

	public void shutDown()
	{
		actions.forEach(eventBus::unregister);
		eventBus.unregister(triggers);
		clientThread.invoke(triggers::shutDown);
	}
}
