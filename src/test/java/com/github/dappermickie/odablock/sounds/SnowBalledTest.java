package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.SnowballUserManager;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import com.google.inject.Guice;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ProjectileMoved;
import org.junit.Test;

import static org.mockito.Mockito.*;

public class SnowBalledTest
{
	@Test
	public void onlyAnAllowedNearbyThrowerCanTriggerTheLocalSnowball()
	{
		Client client = mock(Client.class);
		OdablockConfig config = mock(OdablockConfig.class);
		SoundEngine engine = mock(SoundEngine.class);
		SnowBalled snow = Guice.createInjector(binder -> {
			binder.bind(Client.class).toInstance(client);
			binder.bind(OdablockConfig.class).toInstance(config);
			binder.bind(SoundEngine.class).toProvider(() -> engine);
		}).getInstance(SnowBalled.class);
		try (var users = mockStatic(SnowballUserManager.class))
		{
			users.when(SnowballUserManager::getUsers).thenReturn(new String[] {"allowed"});
			snow.loadUsers();

			Player local = mock(Player.class);
			Player thrower = mock(Player.class);
			when(client.getLocalPlayer()).thenReturn(local);
			when(client.getTopLevelWorldView()).thenReturn(mock(WorldView.class));
			when(client.getPlayers()).thenReturn(List.of(thrower));
			when(thrower.getName()).thenReturn("Other", "Allowed");
			when(thrower.getWorldLocation()).thenReturn(new WorldPoint(3, 0, 0), new WorldPoint(2, 0, 0));
			when(config.snowballed()).thenReturn(true);
			Projectile projectile = mock(Projectile.class);
			when(projectile.getId()).thenReturn(861);
			when(projectile.getInteracting()).thenReturn(thrower, local);
			ProjectileMoved event = new ProjectileMoved();
			event.setProjectile(projectile);
			snow.onProjectileMoved(event); // targets someone else
			snow.onProjectileMoved(event); // too far
			snow.onProjectileMoved(event); // not on the list
			verifyNoInteractions(engine);
			snow.onProjectileMoved(event);
			when(client.getTickCount()).thenReturn(49);
			snow.onProjectileMoved(event);
			verify(engine).play(Sound.SNOWBALL);
			when(client.getTickCount()).thenReturn(50);
			snow.onProjectileMoved(event);
			verify(engine, times(2)).play(Sound.SNOWBALL);
			users.verify(SnowballUserManager::getUsers, times(1));
		}
	}
}
