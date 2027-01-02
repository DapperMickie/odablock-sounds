package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.game.LootManager;

/** One chest can produce loot, a collection slot and a pet message in any order. */
@Singleton
public final class GauntletChest implements SoundAction
{
	private static final String CAPE = "gauntlet cape";
	private static final Map<String, Integer> SLOTS = Map.of(
		"crystal armour seed", ItemID.PRIF_ARMOUR_SEED,
		"crystal weapon seed", ItemID.CRYSTAL_SEED_OLD,
		"enhanced crystal weapon seed", ItemID.PRIF_WEAPON_SEED_ENHANCED,
		CAPE, ItemID.GAUNTLET_CRYSTALLINE_CAPE,
		"youngllef", ItemID.GAUNTLETPET);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	// Ensure RuneLite's shared ServerNpcLoot source is registered even without Loot Tracker.
	@Inject private LootManager lootManager;

	private final Set<Integer> loot = new HashSet<>();
	private boolean corrupted;
	private boolean countChanged;
	private boolean firstCorrupted;
	private boolean pet;
	private String slot;
	private boolean waiting;

	@Subscribe
	public void onServerNpcLoot(ServerNpcLoot event)
	{
		int id = event.getComposition().getId();
		boolean hard = id >= NpcID.CRYSTAL_HUNLLEF_MELEE_HM && id <= NpcID.CRYSTAL_HUNLLEF_DEATH_HM;
		boolean normal = id >= NpcID.CRYSTAL_HUNLLEF_MELEE && id <= NpcID.CRYSTAL_HUNLLEF_DEATH;
		if ((!hard && !normal) || !enabled())
		{
			return;
		}

		corrupted = hard;
		// Wait one tick after the loot even if a notification arrived a tick early.
		waiting = false;
		// LootManager clears its item list immediately after posting this event.
		event.getItems().forEach(item -> loot.add(item.getId()));
	}

	private boolean enabled()
	{
		return config.gauntletChestSound() || config.corruptedGauntletSeeds();
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		// The collection count also changes when in-game chat notifications are off.
		if (event.getVarpId() == VarPlayerID.COLLECTION_COUNT && event.getValue() > 0 && config.gauntletChestSound())
		{
			countChanged = true;
		}
		if (event.getVarpId() == VarPlayerID.TOTAL_COMPLETED_GAUNTLET_HM && event.getValue() == 1 && config.gauntletChestSound())
		{
			firstCorrupted = true;
		}
	}

	void recordPet()
	{
		pet = config.gauntletChestSound();
	}

	boolean deferSlot(String item)
	{
		if (!SLOTS.containsKey(item) || !enabled())
		{
			return false;
		}
		slot = item;
		return true;
	}

	boolean hasLoot()
	{
		return !loot.isEmpty() && (config.gauntletChestSound() || (corrupted && config.corruptedGauntletSeeds()));
	}

	String slot()
	{
		return slot;
	}

	boolean finishTick(boolean unrelatedUnlock)
	{
		// Once normal loot is known, let ordinary pet and log messages pair on their original tick.
		if (!corrupted && !loot.isEmpty() && !config.gauntletChestSound() && slot != null)
		{
			return true;
		}
		// A named unlock elsewhere accounts for the change in the global counter.
		if (unrelatedUnlock)
		{
			countChanged = false;
		}
		// The first Corrupted cape can unlock at completion, well before the chest is claimed.
		if (loot.isEmpty() && (CAPE.equals(slot) || (firstCorrupted && countChanged))
			&& enabled() && client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE) > 0)
		{
			return false;
		}
		if (waiting)
		{
			return true;
		}
		waiting = !loot.isEmpty() || slot != null || countChanged || firstCorrupted || pet;
		return false;
	}

	Sound sound()
	{
		if (corrupted && config.corruptedGauntletSeeds())
		{
			return loot.contains(ItemID.PRIF_ARMOUR_SEED) || loot.contains(ItemID.PRIF_WEAPON_SEED_ENHANCED)
				? Sound.GETTING_PURPLE : Sound.WHITE_LIGHT_AFTER_RAID;
		}
		boolean eligible = firstCorrupted || pet || loot.stream().anyMatch(SLOTS::containsValue);
		boolean newSlot = slot != null || (countChanged && eligible);
		return newSlot || loot.contains(ItemID.PRIF_WEAPON_SEED_ENHANCED) ? Sound.COLLECTION_LOG_SLOT : Sound.EMPTY_CHEST;
	}

	void reset()
	{
		loot.clear();
		corrupted = false;
		countChanged = false;
		firstCorrupted = false;
		pet = false;
		slot = null;
		waiting = false;
	}
}
