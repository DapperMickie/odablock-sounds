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
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.api.gameval.SpotanimID;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;

@Singleton
public final class PrayerSounds implements SoundAction
{
	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	private int redemptionTick = -1;
	private int loginTick = -1;
	private int previousPrayer = -1;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onEffect(SoundEffectID.REDEMPTION_HEAL, this::onRedemption);
		triggers.onEffect(SoundEffectID.PRAYER_DRAIN, this::onDrain);
		triggers.onLogin(this::loggedIn);
		triggers.onLogout(this::reset);
		triggers.onStop(this::reset);
		triggers.onTick(event -> checkPrayer());
	}

	private void loggedIn(int tick)
	{
		loginTick = tick;
		previousPrayer = client.getBoostedSkillLevel(Skill.PRAYER);
	}

	private void reset()
	{
		redemptionTick = -1;
		loginTick = -1;
		previousPrayer = -1;
	}

	private void onRedemption(SoundEffectPlayed event)
	{
		Player local = client.getLocalPlayer();
		if (config.redemptionMessage() && local != null && event.getSource() == local)
		{
			event.consume();
		}
	}

	private void onDrain(SoundEffectPlayed event)
	{
		Actor source = event.getSource();
		if ((!config.ownPlayerOnly() || (source != null && source == client.getLocalPlayer()))
			&& replacePrayer(client.getTickCount()))
		{
			event.consume();
		}
	}

	private boolean replacePrayer(int tick)
	{
		return config.prayerMessage() && loginTick != -1 && tick - loginTick > 2 && redemptionTick == -1;
	}

	private void checkPrayer()
	{
		int tick = client.getTickCount();
		Player local = client.getLocalPlayer();
		// Redemption takes priority over prayer depletion, including on the expiry tick.
		if (config.redemptionMessage() && redemptionTick == -1 && local.hasSpotAnim(SpotanimID.REDEMPTION_SPOTANIM))
		{
			redemptionTick = tick;
			if (config.showChatMessages())
			{
				client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "Your redemption has procced.", null);
			}
			engine.play(Sound.REDEMPTION_PROC);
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
}
