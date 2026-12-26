package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.SnowballUserManager;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.Arrays;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class SnowBalled implements SoundAction
{
	private static final int SNOWBALL = 861;
	private static final int COOLDOWN_TICKS = 50;

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;

	private volatile Set<String> users = Set.of();
	private int lastTick = -1;

	/** Read the local user list on the asset worker, never on a player spawn. */
	public void loadUsers()
	{
		users = Set.copyOf(Arrays.asList(SnowballUserManager.getUsers()));
	}

	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		Projectile projectile = event.getProjectile();
		if (projectile.getId() != SNOWBALL || users.isEmpty())
		{
			return;
		}
		int tick = client.getTickCount();
		if (lastTick >= 0 && tick >= lastTick && tick - lastTick < COOLDOWN_TICKS)
		{
			return;
		}
		Player local = client.getLocalPlayer();
		if (local == null || local != projectile.getInteracting() || !config.snowballed())
		{
			return;
		}

		// Check only a snowball targeting us. Allow a moving thrower two tiles of leeway.
		WorldPoint origin = WorldPoint.fromLocal(client, projectile.getX1(), projectile.getY1(), client.getPlane());
		for (Player player : client.getPlayers())
		{
			if (player.getWorldLocation().distanceTo2D(origin) > 2)
			{
				continue;
			}
			String name = player.getName();
			if (name != null && users.contains(Text.standardize(name)))
			{
				lastTick = tick;
				soundEngine.play(Sound.SNOWBALL);
				if (config.showChatMessages())
				{
					client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, name + " already kicked you!", null);
				}
				return;
			}
		}
	}
}
