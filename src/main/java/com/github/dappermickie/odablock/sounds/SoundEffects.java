package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

/** Routes only mapped IDs. Some effects replace the sound now, others play on the matching animation. */
@Singleton
public final class SoundEffects
{
	private final Client client;
	private final OdablockConfig config;
	private final SoundEngine engine;
	private final TickCooldown roar = new TickCooldown(10);
	private final TickCooldown dds = new TickCooldown(2);
	private final TickCooldown ags = new TickCooldown(5);

	private int redemptionTick = -1;
	private int loginTick = -1;
	private int previousPrayer = -1;

	@Inject
	public SoundEffects(Client client, OdablockConfig config, SoundEngine engine)
	{
		this.client = client;
		this.config = config;
		this.engine = engine;
	}

	@Subscribe
	public void onSoundEffectPlayed(SoundEffectPlayed event)
	{
		switch (event.getSoundId())
		{
			case SoundEffectID.PIN_BEEP:
				if (config.bankPin())
				{
					event.consume();
					engine.play(Sound.TYPING_IN_BANKPIN);
				}
				break;
			case SoundEffectID.TOA_ZEBAK_ROAR_SINGLE_TREMOR_01:
				if (config.zebakRoar())
				{
					event.consume();
					if (roar.tryAcquire(client.getTickCount()))
					{
						engine.play(Sound.ZEBAK_ROAR);
					}
				}
				break;
			case SoundEffectID.BLOOD_SACRIFICE:
				// Recorded local procs can be non-positional (no source). Still require a player.
				Player local = client.getLocalPlayer();
				if (config.rubyBoltProc() && local != null
					&& (!config.ownPlayerOnly() || event.getSource() == null || event.getSource() == local))
				{
					event.consume();
					engine.play(Sound.RUBY_PROC);
				}
				break;
			case SoundEffectID.GODWARS_ARMADYL_AVATAR_ATTACK:
				if (config.acbSpec() && matchesPlayer(event.getSource()))
				{
					event.consume();
					announce(Sound.ACB_SPEC, "ACB SPECCLE!");
				}
				break;
			case SoundEffectID.GODWARS_GODSWORD_SPECIAL_ATTACK:
				if (config.agsSpec() && matchesPlayer(event.getSource()))
				{
					event.consume();
				}
				break;
			case SoundEffectID.PUNCTURE:
				if (config.ddsSpec() && matchesPlayer(event.getSource()))
				{
					event.consume();
					if (!config.ownPlayerOnly() && dds.ready(client.getTickCount()))
					{
						engine.play(Sound.DDS_SPEC);
					}
				}
				break;
			case SoundEffectID.REDEMPTION_HEAL:
				if (config.redemptionMessage() && matchesPlayer(event.getSource())
					&& event.getSource() == client.getLocalPlayer())
				{
					event.consume();
				}
				break;
			case SoundEffectID.PRAYER_DRAIN:
				if (matchesPlayer(event.getSource()) && replacePrayer(client.getTickCount()))
				{
					event.consume();
				}
				break;
		}
	}

	@Subscribe
	public void onAreaSoundEffectPlayed(AreaSoundEffectPlayed event)
	{
		if (event.getSoundId() == SoundEffectID.GODWARS_ARMADYL_AVATAR_ATTACK && config.acbSpec() && matchesPlayer(event.getSource()))
		{
			event.consume();
			announce(Sound.ACB_SPEC, "ACB SPECCLE!");
		}
	}

	private boolean matchesPlayer(Actor source)
	{
		return !config.ownPlayerOnly() || (source != null && source == client.getLocalPlayer());
	}

	public void setLoginTick(int tick)
	{
		if (tick < 0)
		{
			redemptionTick = -1;
			roar.reset();
			dds.reset();
			ags.reset();
		}
		loginTick = tick;
		previousPrayer = tick < 0 ? -1 : client.getBoostedSkillLevel(Skill.PRAYER);
	}

	private boolean replacePrayer(int tick)
	{
		return config.prayerMessage() && loginTick != -1 && tick - loginTick > 2 && redemptionTick == -1;
	}

	public void onTick(int tick, Player local)
	{
		// Redemption takes priority over prayer depletion, including on the expiry tick.
		if (config.redemptionMessage() && redemptionTick == -1 && local.hasSpotAnim(SpotanimID.REDEMPTION_SPOTANIM))
		{
			redemptionTick = tick;
			announce(Sound.REDEMPTION_PROC, "Your redemption has procced.");
		}
		if (config.ddsSpec() && local.hasSpotAnim(SpotanimID.SP_ATTACK_PUNCTURE_SPOTANIM) && dds.tryAcquire(tick))
		{
			announce(Sound.DDS_SPEC, "ZEW ZEW.");
		}
		if (config.agsSpec() && local.hasSpotAnim(SpotanimID.DH_SWORD_UPDATE_ARMADYL_SPECIAL_SPOTANIM) && ags.tryAcquire(tick))
		{
			announce(Sound.AGS_SPEC, "OGS!");
		}
		if (replacePrayer(tick))
		{
			int prayer = client.getBoostedSkillLevel(Skill.PRAYER);
			if (previousPrayer > 0 && prayer <= 0)
			{
				engine.play(Sound.SMITED_NO_PRAYER);
			}
			previousPrayer = prayer;
		}
		if (redemptionTick != -1 && (tick < redemptionTick || tick - redemptionTick > 5))
		{
			redemptionTick = -1;
		}
	}

	private void announce(Sound sound, String message)
	{
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, message, null);
		}
		engine.play(sound);
	}
}
