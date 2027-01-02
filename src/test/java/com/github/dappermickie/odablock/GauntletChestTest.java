package com.github.dappermickie.odablock;

import net.runelite.api.ChatMessageType;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.NPCComposition;
import net.runelite.api.ScriptEvent;
import net.runelite.api.ScriptID;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Before;
import org.junit.Test;

import static net.runelite.api.ChatMessageType.GAMEMESSAGE;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.*;

public class GauntletChestTest extends PluginTestFixture
{
	private static final int NORMAL = NpcID.CRYSTAL_HUNLLEF_MELEE;
	private static final int CORRUPTED = NpcID.CRYSTAL_HUNLLEF_MELEE_HM;
	private static final String LOG = "New item added to your collection log: ";

	@Before
	public void enable()
	{
		when(config.gauntletChestSound()).thenReturn(true);
	}

	@Test
	public void seedRuleOnlyCountsCorruptedArmourAndEnhancedDrops()
	{
		assertFalse(new OdablockConfig() {}.corruptedGauntletSeeds());
		when(config.gauntletChestSound()).thenReturn(false);
		when(config.corruptedGauntletSeeds()).thenReturn(true);
		loot(NORMAL, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		expect();
		loot(NpcID.COW, ItemID.PRIF_ARMOUR_SEED);
		expect();
		loot(CORRUPTED, ItemID.PRIF_ARMOUR_SEED);
		expect(Sound.GETTING_PURPLE);
		loot(NpcID.CRYSTAL_HUNLLEF_DEATH_HM, ItemID.CRYSTAL_SEED_OLD, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		expect(Sound.GETTING_PURPLE);
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.WHITE_LIGHT_AFTER_RAID);
	}

	@Test
	public void seedRuleTakesPriorityOnlyOnCorruptedChests()
	{
		when(config.corruptedGauntletSeeds()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		when(config.receivedPet()).thenReturn(true);
		chat(GAMEMESSAGE, "", LOG + "Crystal weapon seed");
		bus.post(new GameTick());
		loot(CORRUPTED, ItemID.CRYSTAL_SEED_OLD);
		varp(VarPlayerID.COLLECTION_COUNT, 42);
		bus.post(new GameTick());
		verifyNoInteractions(engine);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		chat(GAMEMESSAGE, "", LOG + "Youngllef");
		expect(Sound.WHITE_LIGHT_AFTER_RAID);
		loot(NORMAL, ItemID.PRIF_ARMOUR_SEED);
		expect(Sound.EMPTY_CHEST);
		loot(CORRUPTED, ItemID.PRIF_ARMOUR_SEED, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		expect(Sound.GETTING_PURPLE);
	}

	@Test
	public void seedRuleLeavesNormalYoungllefMessagesPaired()
	{
		when(config.gauntletChestSound()).thenReturn(false);
		when(config.corruptedGauntletSeeds()).thenReturn(true);
		when(config.receivedPet()).thenReturn(true);
		EnumComposition pets = mock(EnumComposition.class);
		when(client.getEnum(EnumID.PETS)).thenReturn(pets);
		when(pets.getIntVals()).thenReturn(new int[]{ItemID.GAUNTLETPET});
		ItemComposition item = mock(ItemComposition.class);
		when(items.getItemComposition(ItemID.GAUNTLETPET)).thenReturn(item);
		when(item.getName()).thenReturn("Youngllef");

		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", LOG + "Youngllef");
		expect(Sound.NEW_PET);

		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		bus.post(new GameTick());
		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		chat(GAMEMESSAGE, "", LOG + "Youngllef");
		expect(Sound.NEW_PET);
	}

	@Test
	public void seedRuleAloneCoalescesLateSlotsAndCancelsPendingLootWhenDisabled()
	{
		when(config.gauntletChestSound()).thenReturn(false);
		when(config.corruptedGauntletSeeds()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		loot(CORRUPTED, ItemID.CRYSTAL_SEED_OLD);
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", LOG + "Crystal weapon seed");
		expect(Sound.WHITE_LIGHT_AFTER_RAID);
		loot(NORMAL, ItemID.PRIF_ARMOUR_SEED);
		chat(GAMEMESSAGE, "", LOG + "Crystal armour seed");
		expect(Sound.COLLECTION_LOG_SLOT);
		loot(CORRUPTED, ItemID.PRIF_ARMOUR_SEED);
		bus.post(new GameTick());
		when(config.corruptedGauntletSeeds()).thenReturn(false);
		expect();
	}

	@Test
	public void ordinaryLootAndDuplicateSeedsOrPetPlayOneEmptyCue()
	{
		when(config.receivedPet()).thenReturn(true);
		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.EMPTY_CHEST);
		loot(CORRUPTED, ItemID.PRIF_ARMOUR_SEED, ItemID.CRYSTAL_SEED_OLD);
		expect(Sound.EMPTY_CHEST);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you would have been followed...");
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.EMPTY_CHEST);
	}

	@Test
	public void enhancedSeedWinsEvenWhenAlreadyLoggedAndOtherAnnouncementsAreOff()
	{
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		expect(Sound.COLLECTION_LOG_SLOT);
		loot(NORMAL, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		expect(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void newSlotsWinOnceAcrossTheLootTick()
	{
		when(config.announceCollectionLog()).thenReturn(true);
		when(config.showChatMessages()).thenReturn(true);
		chat(ChatMessageType.SPAM, "", LOG + "<col=ff0000>Crystal armour seed</col>");
		varp(VarPlayerID.COLLECTION_COUNT, 42);
		loot(NORMAL, ItemID.PRIF_ARMOUR_SEED);
		expect(Sound.COLLECTION_LOG_SLOT);
		verify(client).addChatMessage(ChatMessageType.PUBLICCHAT, OdablockPlugin.ODABLOCK,
			"Collection log slot: completed.", null);

		loot(CORRUPTED, ItemID.CRYSTAL_SEED_OLD);
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", LOG + "Crystal weapon seed");
		expect(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void capeAtCompletionWaitsForTheChestAndOnlyWinsOnce()
	{
		when(config.announceCollectionLog()).thenReturn(true);
		when(client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE)).thenReturn(1);
		chat(GAMEMESSAGE, "", LOG + "Gauntlet cape");
		varp(VarPlayerID.COLLECTION_COUNT, 42);
		expect();

		when(client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE)).thenReturn(0);
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.COLLECTION_LOG_SLOT);
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.EMPTY_CHEST);
	}

	@Test
	public void firstCorruptedCompletionCanIdentifyTheCapeWithoutChat()
	{
		when(client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE)).thenReturn(1);
		varp(VarPlayerID.TOTAL_COMPLETED_GAUNTLET_HM, 1);
		varp(VarPlayerID.COLLECTION_COUNT, 42);
		expect();
		when(client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE)).thenReturn(0);
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void abandonedRewardDoesNotApplyToTheNextChest()
	{
		when(config.announceCollectionLog()).thenReturn(true);
		when(client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE)).thenReturn(1);
		chat(GAMEMESSAGE, "", LOG + "Gauntlet cape");
		expect();
		when(client.getVarbitValue(VarbitID.GAUNTLET_REWARD_AVAILABLE)).thenReturn(0);
		expect(Sound.COLLECTION_LOG_SLOT);
		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.EMPTY_CHEST);
	}

	@Test
	public void newYoungllefReplacesBothNormalPetAndLogSounds()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", LOG + "Youngllef");
		expect(Sound.COLLECTION_LOG_SLOT);

		chat(GAMEMESSAGE, "", LOG + "Youngllef");
		bus.post(new GameTick());
		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", "You feel something weird sneaking into your backpack.");
		expect(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void collectionCountAlsoIdentifiesNewSlotsWithChatNotificationsOff()
	{
		varp(VarPlayerID.COLLECTION_COUNT, 42);
		loot(CORRUPTED, ItemID.PRIF_ARMOUR_SEED);
		expect(Sound.COLLECTION_LOG_SLOT);

		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		varp(VarPlayerID.COLLECTION_COUNT, 43);
		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.COLLECTION_LOG_SLOT);

		varp(VarPlayerID.COLLECTION_COUNT, 44);
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.EMPTY_CHEST);
	}

	@Test
	public void onlyHunllefRewardsCountAndDisablingPreservesOrdinaryAnnouncements()
	{
		assertFalse(new OdablockConfig() {}.gauntletChestSound());
		when(config.announceCollectionLog()).thenReturn(true);
		loot(NpcID.COW, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		chat(ChatMessageType.PUBLICCHAT, "another player", LOG + "Crystal armour seed");
		chat(GAMEMESSAGE, "", "You find some treasure in the chest!");
		expect();

		when(config.gauntletChestSound()).thenReturn(false);
		loot(NORMAL, ItemID.PRIF_WEAPON_SEED_ENHANCED);
		expect();
		loot(CORRUPTED, ItemID.PRIF_ARMOUR_SEED);
		chat(GAMEMESSAGE, "", LOG + "Crystal armour seed");
		expect(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void hopClearsAnUnfinishedRewardAndUnrelatedUnlocksKeepTheirOwnCue()
	{
		when(config.announceCollectionLog()).thenReturn(true);
		loot(NORMAL, ItemID.PRIF_CRYSTAL_SHARD);
		bus.post(new GameTick());
		changeState(GameState.HOPPING);
		changeState(GameState.LOGGED_IN);
		verify(engine, never()).play(any(Sound.class));
		clearInvocations(engine);
		expect();

		chat(GAMEMESSAGE, "", LOG + "Bones");
		varp(VarPlayerID.COLLECTION_COUNT, 42);
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		expect(Sound.COLLECTION_LOG_SLOT, Sound.EMPTY_CHEST);
	}

	@Test
	public void disablingCancelsPendingChestAndLeavesOtherSourcesAlone()
	{
		loot(CORRUPTED, ItemID.PRIF_CRYSTAL_SHARD);
		bus.post(new GameTick());
		when(config.gauntletChestSound()).thenReturn(false);
		expect();

		when(config.gauntletChestSound()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		chat(GAMEMESSAGE, "", LOG + "Crystal weapon seed");
		expect(Sound.COLLECTION_LOG_SLOT);
	}

	private void varp(int id, int value)
	{
		VarbitChanged change = new VarbitChanged();
		change.setVarpId(id);
		change.setValue(value);
		bus.post(change);
	}

	// Exercise RuneLite's real grouping and dispatch of ServerNpcLoot during GameTick.
	private void loot(int npcId, int... items)
	{
		NPCComposition npc = mock(NPCComposition.class);
		when(npc.getId()).thenReturn(npcId);
		when(npc.getName()).thenReturn(npcId == NORMAL ? "Crystalline Hunllef" :
			npcId == CORRUPTED ? "Corrupted Hunllef" : "Cow");
		when(client.getNpcDefinition(npcId)).thenReturn(npc);
		for (int item : items)
		{
			ScriptEvent script = mock(ScriptEvent.class);
			when(script.getArguments()).thenReturn(new Object[]{ScriptID.LOOTTRACKER_ADD_LOOT, npcId, 1, item, 1});
			ScriptPreFired event = new ScriptPreFired(ScriptID.LOOTTRACKER_ADD_LOOT);
			event.setScriptEvent(script);
			bus.post(event);
		}
	}

	private void expect(Sound... cues)
	{
		bus.post(new GameTick());
		bus.post(new GameTick());
		bus.post(new GameTick());
		for (Sound cue : cues)
		{
			verify(engine).play(cue);
		}
		verifyNoMoreInteractions(engine);
		clearInvocations(engine);
	}
}
