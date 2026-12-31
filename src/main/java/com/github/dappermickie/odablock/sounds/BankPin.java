package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.time.Duration;
import java.util.concurrent.Future;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public final class BankPin implements SoundAction
{
	// The default clip lasts 236 ms. Leave a small gap between plays.
	private static final Duration SPACING = Duration.ofMillis(300);

	@Inject private Client client;
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	private final TickCooldown cooldown = new TickCooldown(2);
	private final Future<?>[] repeats = new Future<?>[3];
	private int remainingBeeps;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onEffect(SoundEffectID.PIN_BEEP, this::onBeep);
		triggers.onLogout(this::reset);
		triggers.onStop(this::reset);
		triggers.onSetting(key -> {
			if ("bankPin".equals(key) || "bankPinSequence".equals(key))
			{
				reset();
			}
		});
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.BANKPIN_KEYPAD)
		{
			reset();
		}
	}

	private void onBeep(SoundEffectPlayed event)
	{
		if (!config.bankPin())
		{
			return;
		}
		event.consume();
		if (!config.bankPinSequence())
		{
			engine.play(Sound.TYPING_IN_BANKPIN);
		}
		else if (remainingBeeps > 0)
		{
			// A slow entry can outlast the cooldown. Count only the game's sound events.
			remainingBeeps--;
		}
		else if (cooldown.tryAcquire(client.getTickCount()))
		{
			remainingBeeps = repeats.length;
			engine.play(Sound.TYPING_IN_BANKPIN);
			for (int i = 0; i < repeats.length; i++)
			{
				repeats[i] = engine.play(Sound.TYPING_IN_BANKPIN, SPACING.multipliedBy(i + 1));
			}
		}
	}

	private void reset()
	{
		remainingBeeps = 0;
		cooldown.reset();
		for (int i = 0; i < repeats.length; i++)
		{
			if (repeats[i] != null)
			{
				repeats[i].cancel(false);
				repeats[i] = null;
			}
		}
	}
}
