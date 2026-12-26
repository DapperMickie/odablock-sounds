package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class InteractionSounds
{
	private static final WorldArea HAIRDRESSER = new WorldArea(new WorldPoint(2942, 3377, 0), 8, 12);
	// Rune pouch, looting bag and chugging barrel have unrelated "Dismiss" options.
	private static final Set<Integer> DISMISS_WIDGETS = Set.of(983062, 983048, 983103);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;
	@Inject private PetDog dog;
	@Inject private TurnOnRun run;
	@Inject private ReportPlayer reports;
	@Inject private OdablockWarriors music;
	@Inject private PkChest pkChest;
	@Inject private EmptyChestSound emptyChest;
	@Inject private WelcomeScreenSound welcome;
	@Inject private DhAxe axe;

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() == client.getLocalPlayer() && config.announceDeath())
		{
			if (config.showChatMessages())
			{
				client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "It must be a glitch?!?!", null);
			}
			engine.play(Sound.DEATH);
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.VENGEANCE_REBOUND && event.getVarpId() == VarPlayerID.ALTERNATE_SPELLS
			&& event.getValue() == 1 && config.vengeance())
		{
			engine.play(Sound.VENGEANCE);
		}
		run.onVarbitChanged(event);
		axe.onVarbitChanged(event);
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		dog.onMenuOptionClicked(event);
		run.onMenuOptionClicked(event);
		reports.onMenuOptionClicked(event);

		int group = event.getParam1() >>> 16;
		if ("Decline".equals(event.getMenuOption()) && (group == InterfaceID.TRADEMAIN || group == InterfaceID.TRADECONFIRM)
			&& config.declineTrade())
		{
			engine.play(Sound.DECLINE_TRADE);
		}
		if ("Dismiss".equals(event.getMenuOption()) && config.dismissRandomEvent())
		{
			Widget widget = event.getWidget();
			if (widget == null || !DISMISS_WIDGETS.contains(widget.getId()))
			{
				engine.play(Sound.DISMISSING_RANDOM_EVENT);
			}
		}
		music.onMenuOptionClicked(event);
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.MAKEOVER && config.hairDresser())
		{
			Player local = client.getLocalPlayer();
			if (local != null && HAIRDRESSER.contains(local.getWorldLocation()))
			{
				engine.play(Sound.HAIRDRESSER);
			}
		}
		pkChest.onWidgetLoaded(event);
		emptyChest.onWidgetLoaded(event);
		music.onWidgetLoaded(event);
		welcome.onWidgetLoaded(event);
	}
}
