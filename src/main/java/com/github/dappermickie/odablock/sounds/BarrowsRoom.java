package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.ObjectID;

/** Declaration order preserves face priority when multiple rooms are visible. */
enum BarrowsRoom
{
	AHRIM(OdablockConfig::customBarrowsAhrim),
	DHAROK(OdablockConfig::customBarrowsDharok),
	GUTHAN(OdablockConfig::customBarrowsGuthan),
	KARIL(OdablockConfig::customBarrowsKaril),
	TORAG(OdablockConfig::customBarrowsTorag),
	VERAC(OdablockConfig::customBarrowsVerac);

	static final int CRYPT_REGION = 14231;
	private static final int RADIUS = 20;
	private final Predicate<OdablockConfig> enabled;

	BarrowsRoom(Predicate<OdablockConfig> enabled)
	{
		this.enabled = enabled;
	}

	boolean faceEnabled(OdablockConfig config)
	{
		return enabled.test(config);
	}

	static BarrowsRoom forFace(Client client)
	{
		Player local = client.getLocalPlayer();
		if (local == null || local.getWorldLocation().getRegionID() != CRYPT_REGION)
		{
			return null;
		}
		EnumSet<BarrowsRoom> rooms = nearby(client, local);
		if (!rooms.isEmpty())
		{
			return rooms.iterator().next();
		}
		// Keep the legacy tunnel fallback exclusive to the face overlay.
		int tunnel = client.getVarbitValue(457);
		BarrowsRoom[] brothers = values();
		return tunnel >= 0 && tunnel < brothers.length ? brothers[tunnel] : null;
	}

	static EnumSet<BarrowsRoom> nearby(Client client, Player local)
	{
		EnumSet<BarrowsRoom> rooms = EnumSet.noneOf(BarrowsRoom.class);
		LocalPoint location = local.getLocalLocation();
		Scene scene = client.getScene();
		if (location == null || scene == null)
		{
			return rooms;
		}
		Tile[][] tiles = scene.getTiles()[client.getPlane()];
		int x = location.getSceneX();
		int y = location.getSceneY();
		for (int i = Math.max(0, x - RADIUS); i <= x + RADIUS && i < tiles.length; i++)
		{
			for (int j = Math.max(0, y - RADIUS); j <= y + RADIUS && j < tiles[i].length; j++)
			{
				Tile tile = tiles[i][j];
				if (tile == null)
				{
					continue;
				}
				for (GameObject object : tile.getGameObjects())
				{
					if (object != null)
					{
						BarrowsRoom room = roomOf(object.getId());
						if (room != null)
						{
							rooms.add(room);
						}
					}
				}
			}
		}
		return rooms;
	}

	private static BarrowsRoom roomOf(int id)
	{
		switch (id)
		{
			case ObjectID.BARROWS_STAIRS_AHRIM:
			case ObjectID.BARROW_AHRIM_SARCOPHAGUS:
				return AHRIM;
			case ObjectID.BARROWS_STAIRS_DHAROK:
			case ObjectID.BARROW_DHAROK_SARCOPHAGUS:
				return DHAROK;
			case ObjectID.BARROWS_STAIRS_GUTHAN:
			case ObjectID.BARROW_GUTHAN_SARCOPHAGUS:
				return GUTHAN;
			case ObjectID.BARROWS_STAIRS_KARIL:
			case ObjectID.BARROW_KARIL_SARCOPHAGUS:
				return KARIL;
			case ObjectID.BARROWS_STAIRS_TORAG:
			case ObjectID.BARROW_TORAG_SARCOPHAGUS:
				return TORAG;
			case ObjectID.BARROWS_STAIRS_VERAC:
			case ObjectID.BARROW_VERAC_SARCOPHAGUS:
				return VERAC;
			default:
				return null;
		}
	}
}
