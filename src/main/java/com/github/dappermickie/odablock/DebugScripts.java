package com.github.dappermickie.odablock;

import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.client.eventbus.Subscribe;

@Singleton
@Slf4j
public class DebugScripts
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked menuOptionClicked)
	{
		if (!config.developerLogging())
		{
			return;
		}
		int currentTick = client.getTickCount();

		// Thank you RuneWatch for groupId
		int groupId = menuOptionClicked.getParam1() >>> 16;
		String option = menuOptionClicked.getMenuOption();
		MenuAction action = menuOptionClicked.getMenuAction();

		StringBuilder builder = new StringBuilder();
		builder.append("MENU GID: ");
		builder.append(groupId);
		builder.append(" ; OPTION: ");
		builder.append(option);
		builder.append(" ; ACTIONID: ");
		builder.append(action.getId());
		builder.append(" ; TICK: ");
		builder.append(currentTick);

		log.info(builder.toString());
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged varbitChanged)
	{
		if (!config.developerLogging())
		{
			return;
		}
		StringBuilder builder = new StringBuilder();
		builder.append("BIT: ");
		builder.append(varbitChanged.getVarbitId());
		builder.append(" ; VALUE: ");
		builder.append(varbitChanged.getValue());
		builder.append(" ; VARPID: ");
		builder.append(varbitChanged.getVarpId());

		log.info(builder.toString());
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (!config.developerLogging())
		{
			return;
		}
		StringBuilder builder = new StringBuilder();
		builder.append("WIDGET GROUP ID: ");
		builder.append(event.getGroupId());
		log.info(builder.toString());

		var widget = client.getWidget(event.getGroupId());
	}

	@Subscribe
	public void onScriptCallbackEvent(ScriptCallbackEvent scriptCallbackEvent)
	{
		if (!config.developerLogging())
		{
			return;
		}
		String ename = scriptCallbackEvent.getEventName();
		if (ename.equals("outerZoomLimit") ||
			ename.equals("innerZoomLimit") ||
			ename.equals("friendsChatSetPosition") ||
			ename.equals("friendsChatSetText") ||
			ename.equals("zoomExpToLin") ||
			ename.equals("scrollWheelZoom") ||
			ename.equals("scrollWheelZoomIncrement"))
		{
			return;
		}
		StringBuilder builder = new StringBuilder();
		builder.append("EID: ");
		builder.append(scriptCallbackEvent.hashCode());
		builder.append("; ENAME: ");
		builder.append(ename);
		log.info(builder.toString());
	}
}
