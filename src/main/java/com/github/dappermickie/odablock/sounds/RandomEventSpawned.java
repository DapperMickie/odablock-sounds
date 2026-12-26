package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;

@Singleton
@Slf4j
public class RandomEventSpawned implements SoundAction
{
	// Rune pouch, looting bag and chugging barrel have unrelated "Dismiss" options.
	private static final Set<Integer> DISMISS_WIDGETS = Set.of(983062, 983048, 983103);
	private static final int INTERACTION_CHECK_DELAY_TICKS = 3;

	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private static final Set<Integer> RANDOM_EVENT_NPC_IDS = Set.of(
		NpcID.MACRO_BEEKEEPER_INVITATION,
		NpcID.MACRO_COMBILOCK_PIRATE,
		NpcID.MACRO_JEKYLL,
		NpcID.MACRO_JEKYLL_UNDERWATER,
		NpcID.MACRO_DWARF,
		NpcID.PATTERN_INVITATION,
		NpcID.MACRO_EVIL_BOB_OUTSIDE,
		NpcID.MACRO_EVIL_BOB_PRISON,
		NpcID.PINBALL_INVITATION,
		NpcID.MACRO_FORESTER_INVITATION,
		NpcID.MACRO_FROG_CRIER,
		NpcID.MACRO_GENI,
		NpcID.MACRO_GENI_UNDERWATER,
		NpcID.MACRO_GILES,
		NpcID.MACRO_GILES_UNDERWATER,
		NpcID.MACRO_GRAVEDIGGER_INVITATION,
		NpcID.MACRO_MILES,
		NpcID.MACRO_MILES_UNDERWATER,
		NpcID.MACRO_MYSTERIOUS_OLD_MAN,
		NpcID.MACRO_MYSTERIOUS_OLD_MAN_UNDERWATER,
		NpcID.MACRO_MAZE_INVITATION,
		NpcID.MACRO_MIME_INVITATION,
		NpcID.MACRO_NILES,
		NpcID.MACRO_NILES_UNDERWATER,
		NpcID.MACRO_PILLORY_GUARD,
		NpcID.GRAB_POSTMAN,
		NpcID.MACRO_MAGNESON_INVITATION,
		NpcID.MACRO_HIGHWAYMAN,
		NpcID.MACRO_HIGHWAYMAN_UNDERWATER,
		NpcID.MACRO_SANDWICH_LADY_NPC,
		NpcID.MACRO_DRILLDEMON_INVITATION,
		NpcID.MACRO_COUNTCHECK_SURFACE,
		NpcID.MACRO_COUNTCHECK_UNDERWATER
	);
	private final List<PendingRandomEventCheck> pendingChecks = new ArrayList<>();

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onSpawn(NpcSpawned.class, this::onNpcSpawned);
		triggers.onTick(this::onGameTick);
		triggers.onReset(this::reset);
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if ("Dismiss".equals(event.getMenuOption()) && config.dismissRandomEvent())
		{
			Widget widget = event.getWidget();
			if (widget == null || !DISMISS_WIDGETS.contains(widget.getId()))
			{
				soundEngine.play(Sound.DISMISSING_RANDOM_EVENT);
			}
		}
	}

	public void onNpcSpawned(NpcSpawned npcSpawned)
	{
		if (npcSpawned.getNpc() == null)
		{
			return;
		}

		final NPC npc = npcSpawned.getNpc();
		final int npcId = npc.getId();
		if (!RANDOM_EVENT_NPC_IDS.contains(npcId) || !config.randomEventSpawned())
		{
			return;
		}

		final int dueTick = client.getTickCount() + INTERACTION_CHECK_DELAY_TICKS;
		pendingChecks.add(new PendingRandomEventCheck(npc, npcId, dueTick));
	}

	public void onGameTick(final GameTick gameTick)
	{
		if (pendingChecks.isEmpty())
		{
			return;
		}

		if (!config.randomEventSpawned())
		{
			pendingChecks.clear();
			return;
		}

		final int currentTick = client.getTickCount();
		final Iterator<PendingRandomEventCheck> iterator = pendingChecks.iterator();
		while (iterator.hasNext())
		{
			final PendingRandomEventCheck check = iterator.next();
			if (currentTick >= check.dueTick)
			{
				verifyInteractionAndPlaySound(check.npc, check.npcId);
				iterator.remove();
			}
		}
	}

	public void reset()
	{
		pendingChecks.clear();
	}

	private void verifyInteractionAndPlaySound(final NPC npc, final int npcId)
	{
		final Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null || npc.getInteracting() != localPlayer)
		{
			log.debug("Random event NPC did not target local player after delay: {} (name='{}')",
				npcId, npc.getName());
			return;
		}

		log.debug("Random event NPC spawned for local player: {} (name='{}', interactingLocal={})",
			npcId, npc.getName(), npc.getInteracting() == localPlayer);
		soundEngine.play(Sound.GETTING_RAGGED);
	}

	private static class PendingRandomEventCheck
	{
		private final NPC npc;
		private final int npcId;
		private final int dueTick;

		private PendingRandomEventCheck(final NPC npc, final int npcId, final int dueTick)
		{
			this.npc = npc;
			this.npcId = npcId;
			this.dueTick = dueTick;
		}
	}
}
