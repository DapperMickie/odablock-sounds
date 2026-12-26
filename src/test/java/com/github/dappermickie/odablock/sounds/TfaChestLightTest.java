package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.*;

public class TfaChestLightTest
{
	private final Client client = mock(Client.class);
	private final OdablockConfig config = mock(OdablockConfig.class);
	private final SoundEngine engine = mock(SoundEngine.class);
	private final ClientThread thread = mock(ClientThread.class);
	private final TfaChestLight chests = new TfaChestLight(client, config, engine, thread);
	private final NPC unique = chest(NpcID.TFA_UNIQUE_CHEST_VAULT_CLOSED);
	private MockedStatic<WorldPoint> locations;

	@Before
	public void enterVault()
	{
		Player local = mock(Player.class);
		LocalPoint tile = LocalPoint.fromScene(32, 32);
		WorldPoint vault = WorldPoint.fromRegion(16474, 32, 32, 0);
		when(client.getLocalPlayer()).thenReturn(local);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(local.getLocalLocation()).thenReturn(tile);
		when(config.tfaPurpleChest()).thenReturn(true);
		when(config.tfaWhiteChest()).thenReturn(true);
		when(config.tfaPurpleChestOpens()).thenReturn(true);
		locations = mockStatic(WorldPoint.class);
		locations.when(() -> WorldPoint.fromLocalInstance(client, tile)).thenReturn(vault);
	}

	@After
	public void leaveVault()
	{
		locations.close();
	}

	@Test
	public void emptyRoomIsSilentAndLateOwnershipWinsOverAnEarlyPurple()
	{
		NPC standard = chest(NpcID.TFA_REWARDS_CHEST_VAULT_CLOSED_NOTMINE);
		when(client.getNpcs()).thenReturn(List.of(standard));
		chests.onGameTick(new GameTick());
		Runnable endOfTick = spawnUnique();
		verifyNoInteractions(engine);
		when(client.getVarbitValue(VarbitID.TFA_VAULT_OWN_CHEST)).thenReturn(1);
		endOfTick.run();
		chests.onGameTick(new GameTick());
		verify(engine).play(Sound.WHITE_LIGHT_AFTER_RAID);
		verify(engine, never()).play(Sound.GETTING_PURPLE);
	}

	@Test
	public void openingAfterRewardCanStillPlayOnce()
	{
		spawnUnique().run();
		when(unique.getAnimation()).thenReturn(AnimationID.CHEST_GUTHIXIAN01_OPEN);
		chests.onNpcSpawned(new NpcSpawned(unique));
		chests.onGameTick(new GameTick());
		verify(engine).play(Sound.GETTING_PURPLE);
		verify(engine).play(Sound.TOA_CHEST_OPENS);
	}

	@Test
	public void pendingPurpleCannotCrossAReset()
	{
		Runnable endOfTick = spawnUnique();
		chests.reset();
		endOfTick.run();
		verifyNoInteractions(engine);
	}

	private Runnable spawnUnique()
	{
		when(client.getNpcs()).thenReturn(List.of(unique));
		chests.onNpcSpawned(new NpcSpawned(unique));
		chests.onNpcSpawned(new NpcSpawned(unique));
		ArgumentCaptor<Runnable> endOfTick = ArgumentCaptor.forClass(Runnable.class);
		verify(thread).invokeAtTickEnd(endOfTick.capture());
		return endOfTick.getValue();
	}

	private static NPC chest(int id)
	{
		NPC npc = mock(NPC.class);
		NPCComposition composition = mock(NPCComposition.class);
		when(composition.getId()).thenReturn(id);
		when(npc.getTransformedComposition()).thenReturn(composition);
		return npc;
	}
}
