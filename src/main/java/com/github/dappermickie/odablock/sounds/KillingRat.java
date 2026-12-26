package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.NpcUtil;
import net.runelite.client.util.Text;

@Singleton
public final class KillingRat implements SoundAction
{
	private static final Set<String> RATS = Set.of(
		"rat", "giant rat", "scurrius", "zombie rat", "brine rat", "hell-rat behemoth",
		"dungeon rat", "crypt rat", "giant crypt rat", "giant rat (scurrius)"
	);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;
	@Inject private NpcUtil npcUtil;

	private final TickCooldown cooldown = new TickCooldown(10);
	private NPC target;
	private int lastContact;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onChat((event, text) -> onChatMessage(event));
	}

	boolean onChatMessage(ChatMessage event)
	{
		if ("".equals(event.getName()) && event.getMessage().startsWith("Your Scurrius kill count is:")
			&& config.killingRat() && cooldown.tryAcquire(client.getTickCount()))
		{
			soundEngine.play(Sound.KILLING_RAT_OR_SCURRIUS);
			return true;
		}
		return false;
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		NPC npc = event.getNpc();
		if (target == null || npc != target)
		{
			return;
		}
		target = null;
		int tick = client.getTickCount();
		if (tick - lastContact <= 10 && config.killingRat() && npcUtil.isDying(npc)
			&& isRat(npc) && cooldown.tryAcquire(tick))
		{
			soundEngine.play(Sound.KILLING_RAT_OR_SCURRIUS);
		}
	}

	@Subscribe
	public void onInteractingChanged(InteractingChanged event)
	{
		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}
		Actor other = event.getSource() == local ? event.getTarget()
			: event.getTarget() == local ? event.getSource() : null;
		if (other instanceof NPC && isRat((NPC) other))
		{
			target = (NPC) other;
			lastContact = client.getTickCount();
		}
	}

	private static boolean isRat(NPC npc)
	{
		String name = npc.getName();
		return name != null && RATS.contains(Text.standardize(name));
	}
}
