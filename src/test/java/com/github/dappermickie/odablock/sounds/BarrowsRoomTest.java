package com.github.dappermickie.odablock.sounds;

import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BarrowsRoomTest
{
	private final Client client = mock(Client.class);
	private final Player player = mock(Player.class);
	private final Tile[][][] tiles = new Tile[1][64][64];

	@Before
	public void setUp()
	{
		Scene scene = mock(Scene.class);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getScene()).thenReturn(scene);
		when(scene.getTiles()).thenReturn(tiles);
		when(player.getLocalLocation()).thenReturn(LocalPoint.fromScene(32, 32));
		when(player.getWorldLocation()).thenReturn(WorldPoint.fromRegion(14231, 32, 32, 0));
	}

	@Test
	public void singlePassKeepsFacePriorityAndRecognizesTheDharokCrypt()
	{
		Tile first = tile(ObjectID.BARROWS_STAIRS_DHAROK);
		tiles[0][12][12] = first;
		tiles[0][52][52] = tile(ObjectID.BARROW_AHRIM_SARCOPHAGUS);
		tiles[0][53][52] = tile(ObjectID.BARROWS_STAIRS_GUTHAN);
		assertEquals(BarrowsRoom.AHRIM, BarrowsRoom.forFace(client));
		verify(first).getGameObjects();
		assertEquals(Set.of(BarrowsRoom.AHRIM, BarrowsRoom.DHAROK), BarrowsRoom.nearby(client, player));
	}

	@Test
	public void onlyFacesUseTheTunnelFallback()
	{
		when(client.getVarbitValue(457)).thenReturn(1, 6);
		assertEquals(BarrowsRoom.DHAROK, BarrowsRoom.forFace(client));
		assertTrue(BarrowsRoom.nearby(client, player).isEmpty());
		assertNull(BarrowsRoom.forFace(client));
	}

	private Tile tile(int id)
	{
		Tile tile = mock(Tile.class);
		GameObject object = mock(GameObject.class);
		when(object.getId()).thenReturn(id);
		when(tile.getGameObjects()).thenReturn(new GameObject[] {null, object});
		return tile;
	}
}
