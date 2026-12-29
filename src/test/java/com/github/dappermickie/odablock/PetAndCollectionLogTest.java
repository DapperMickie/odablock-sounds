package com.github.dappermickie.odablock;

import net.runelite.api.ChatMessageType;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemID;
import net.runelite.api.events.GameTick;
import org.junit.Test;

import static net.runelite.api.ChatMessageType.GAMEMESSAGE;
import static org.mockito.Mockito.*;

public class PetAndCollectionLogTest extends PluginTestFixture
{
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
		bus.post(new GameTick());
		verify(engine).play(Sound.NEW_PET);
	}

	@Test
	public void petLogEntryAloneUsesGamePetNamesAndNeverPostsAnOrdinaryUnlock()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		when(config.showChatMessages()).thenReturn(true);
		petItem(ItemID.BEAVER, "Beaver");

		chat(GAMEMESSAGE, "", "New item added to your collection log: <col=ff0000>Beaver</col>");
		bus.post(new GameTick());
		bus.post(new GameTick());

		verify(engine).play(Sound.NEW_PET);
		verify(engine, never()).play(Sound.COLLECTION_LOG_SLOT);
		verify(client, never()).addChatMessage(eq(ChatMessageType.PUBLICCHAT), anyString(), anyString(), isNull());
	}

	@Test
	public void petAndLogOnAdjacentTicksPlayOnceInEitherOrder()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		petItem(ItemID.BEAVER, "Beaver");

		chat(ChatMessageType.SPAM, "", "<col=ff0000>You have a funny feeling like you're being followed.</col>");
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", "New item added to your collection log: Heron");
		bus.post(new GameTick());
		bus.post(new GameTick());
		verify(engine).play(Sound.THE_CRANE);
		verify(engine, never()).play(Sound.NEW_PET);

		chat(GAMEMESSAGE, "", "New item added to your collection log: Beaver");
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", "You feel something weird sneaking into your backpack.");
		bus.post(new GameTick());
		bus.post(new GameTick());
		verify(engine).play(Sound.NEW_PET);
		verify(engine, never()).play(Sound.COLLECTION_LOG_SLOT);
	}

	@Test
	public void ordinaryLogEntriesAreIndependentAndPetDetectionRespectsBothSettings()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		petItem(ItemID.BEAVER, "Beaver");
		chat(ChatMessageType.PUBLICCHAT, "another player", "New item added to your collection log: Beaver");
		chat(ChatMessageType.PUBLICCHAT, "another player", "You have a funny feeling like you're being followed.");
		bus.post(new GameTick());
		bus.post(new GameTick());
		verify(engine, never()).play(any(Sound.class));

		chat(GAMEMESSAGE, "", "New item added to your collection log: Beaver");
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", "New item added to your collection log: Bones");
		bus.post(new GameTick());
		verify(engine).play(Sound.NEW_PET);
		verify(engine).play(Sound.COLLECTION_LOG_SLOT);

		when(config.receivedPet()).thenReturn(false);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		chat(GAMEMESSAGE, "", "New item added to your collection log: Heron");
		bus.post(new GameTick());
		verify(engine, times(2)).play(Sound.COLLECTION_LOG_SLOT);
		verify(engine, never()).play(Sound.THE_CRANE);

		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(false);
		chat(ChatMessageType.SPAM, "", "<col=ff0000>New item added to your collection log: Heron</col>");
		bus.post(new GameTick());
		verify(engine).play(Sound.THE_CRANE);
	}

	@Test
	public void hoppingDiscardsUnpairedPetMessages()
	{
		when(config.receivedPet()).thenReturn(true);
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		bus.post(new GameTick());
		changeState(GameState.HOPPING);
		changeState(GameState.LOGGED_IN);
		bus.post(new GameTick());
		verify(engine, never()).play(Sound.NEW_PET);
	}

	@Test
	public void aDifferentUnlockDoesNotGetSwallowedByThePetWindow()
	{
		when(config.receivedPet()).thenReturn(true);
		when(config.announceCollectionLog()).thenReturn(true);
		petItem(ItemID.BEAVER, "Beaver");
		chat(GAMEMESSAGE, "", "You have a funny feeling like you're being followed.");
		bus.post(new GameTick());
		chat(GAMEMESSAGE, "", "New item added to your collection log: Bones");
		bus.post(new GameTick());
		verify(engine).play(Sound.NEW_PET);
		verify(engine).play(Sound.COLLECTION_LOG_SLOT);
	}

	private void petItem(int id, String name)
	{
		EnumComposition pets = mock(EnumComposition.class);
		when(client.getEnum(EnumID.PETS)).thenReturn(pets);
		when(pets.getIntVals()).thenReturn(new int[]{id});
		ItemComposition item = mock(ItemComposition.class);
		when(items.getItemComposition(id)).thenReturn(item);
		when(item.getName()).thenReturn(name);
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
}
