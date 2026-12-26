package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemVariationMapping;

@Singleton
public final class DhAxe implements SoundAction
{
	private static final Set<Integer> AXES = Set.of(ItemID.DHAROKS_GREATAXE, ItemID.SOULREAPER_AXE);
	private final TickCooldown cooldown = new TickCooldown(5);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine soundEngine;
	@Inject private ClientThread clientThread;

	private int mode = -1;
	private int stance = -1;
	private boolean weaponEquipped;

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		// Track the style even when disabled. Equipping another weapon can leave it unchanged.
		switch (event.getVarpId())
		{
			case VarPlayerID.COM_MODE:
				mode = event.getValue();
				break;
			case VarPlayerID.COM_STANCE:
				stance = event.getValue();
				break;
			case VarPlayerID.RANDOMHITSOUND:
				weaponEquipped = event.getValue() != 0;
				break;
			default:
				return;
		}
		if (config.dhAxe())
		{
			clientThread.invokeLater(this::play);
		}
	}

	private void play()
	{
		Sound sound = style();
		int tick = client.getTickCount();
		if (!weaponEquipped || sound == null || !cooldown.ready(tick))
		{
			return;
		}
		ItemContainer equipment = client.getItemContainer(InventoryID.EQUIPMENT);
		Item weapon = equipment == null ? null : equipment.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		// ItemVariationMapping also covers degraded and ornamented weapons.
		if (weapon != null && AXES.contains(ItemVariationMapping.map(weapon.getId()))
			&& cooldown.tryAcquire(tick))
		{
			soundEngine.play(sound);
		}
	}

	private Sound style()
	{
		switch (mode)
		{
			case 0:
				return stance == 1 ? Sound.DH_AXE_CHOP : null;
			case 1:
				return stance == 2 ? Sound.DH_AXE_HACK : null;
			case 2:
				return stance == 2 ? Sound.DH_AXE_SMASH : null;
			case 3:
				return stance == 3 ? Sound.DH_AXE_BLOCK : null;
			default:
				return null;
		}
	}
}
