package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import com.github.dappermickie.odablock.Sound;
import com.github.dappermickie.odablock.SoundEngine;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Varbits;
import net.runelite.api.annotations.Varbit;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

import static com.github.dappermickie.odablock.OdablockPlugin.ODABLOCK;
import static net.runelite.api.Varbits.DIARY_KARAMJA_EASY;
import static net.runelite.api.Varbits.DIARY_KARAMJA_HARD;
import static net.runelite.api.Varbits.DIARY_KARAMJA_MEDIUM;

@Singleton
public class AchievementDiaries implements SoundAction
{
	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private SoundEngine soundEngine;

	private static final int LOGIN_GRACE_TICKS = 8;

	private int lastLoginTick = -1;
	private boolean changedDuringLogin;

	private static final int[] DIARIES = {
		Varbits.DIARY_ARDOUGNE_EASY, Varbits.DIARY_ARDOUGNE_MEDIUM, Varbits.DIARY_ARDOUGNE_HARD, Varbits.DIARY_ARDOUGNE_ELITE,
		Varbits.DIARY_DESERT_EASY, Varbits.DIARY_DESERT_MEDIUM, Varbits.DIARY_DESERT_HARD, Varbits.DIARY_DESERT_ELITE,
		Varbits.DIARY_FALADOR_EASY, Varbits.DIARY_FALADOR_MEDIUM, Varbits.DIARY_FALADOR_HARD, Varbits.DIARY_FALADOR_ELITE,
		Varbits.DIARY_KANDARIN_EASY, Varbits.DIARY_KANDARIN_MEDIUM, Varbits.DIARY_KANDARIN_HARD, Varbits.DIARY_KANDARIN_ELITE,
		DIARY_KARAMJA_EASY, DIARY_KARAMJA_MEDIUM, DIARY_KARAMJA_HARD, Varbits.DIARY_KARAMJA_ELITE,
		Varbits.DIARY_KOUREND_EASY, Varbits.DIARY_KOUREND_MEDIUM, Varbits.DIARY_KOUREND_HARD, Varbits.DIARY_KOUREND_ELITE,
		Varbits.DIARY_LUMBRIDGE_EASY, Varbits.DIARY_LUMBRIDGE_MEDIUM, Varbits.DIARY_LUMBRIDGE_HARD, Varbits.DIARY_LUMBRIDGE_ELITE,
		Varbits.DIARY_MORYTANIA_EASY, Varbits.DIARY_MORYTANIA_MEDIUM, Varbits.DIARY_MORYTANIA_HARD, Varbits.DIARY_MORYTANIA_ELITE,
		Varbits.DIARY_VARROCK_EASY, Varbits.DIARY_VARROCK_MEDIUM, Varbits.DIARY_VARROCK_HARD, Varbits.DIARY_VARROCK_ELITE,
		Varbits.DIARY_WESTERN_EASY, Varbits.DIARY_WESTERN_MEDIUM, Varbits.DIARY_WESTERN_HARD, Varbits.DIARY_WESTERN_ELITE,
		Varbits.DIARY_WILDERNESS_EASY, Varbits.DIARY_WILDERNESS_MEDIUM, Varbits.DIARY_WILDERNESS_HARD, Varbits.DIARY_WILDERNESS_ELITE
	};

	private final Map<Integer, Integer> oldAchievementDiaries = new HashMap<>();

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onStart(state -> {
			if (state == GameState.LOGGED_IN)
			{
				setOldAchievementDiaries();
			}
		});
		triggers.onLogin(this::setLastLoginTick);
		triggers.onLogout(() -> lastLoginTick = -1);
		triggers.onReset(this::clearOldAchievementDiaries);
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		// Login sends a burst of already completed diaries. Seed once when it settles.
		if (lastLoginTick == -1 || client.getTickCount() - lastLoginTick < LOGIN_GRACE_TICKS)
		{
			changedDuringLogin |= oldAchievementDiaries.containsKey(event.getVarbitId());
			return;
		}
		if (oldAchievementDiaries.isEmpty())
		{
			setOldAchievementDiaries();
			return;
		}

		if (changedDuringLogin)
		{
			// A scene reload can interrupt a session with an existing baseline.
			changedDuringLogin = false;
			for (int diary : DIARIES)
			{
				update(diary, client.getVarbitValue(diary));
			}
			return;
		}
		update(event.getVarbitId(), event.getValue());
	}

	private void update(int diary, int value)
	{
		Integer previous = oldAchievementDiaries.replace(diary, value);
		if (previous == null || previous == value || !isAchievementDiaryCompleted(diary, value)
			|| !config.announceAchievementDiary())
		{
			return;
		}
		if (config.showChatMessages())
		{
			client.addChatMessage(ChatMessageType.PUBLICCHAT, ODABLOCK, "Achievement diary: completed.", null);
		}
		soundEngine.play(Sound.ACHIEVEMENT_DIARY);
	}

	public void setLastLoginTick(int tick)
	{
		lastLoginTick = tick;
	}

	private boolean isAchievementDiaryCompleted(int diary, int value)
	{
		switch (diary)
		{
			case DIARY_KARAMJA_EASY:
			case DIARY_KARAMJA_MEDIUM:
			case DIARY_KARAMJA_HARD:
				return value == 2; // jagex, why?
			default:
				return value == 1;
		}
	}

	private void clearOldAchievementDiaries()
	{
		lastLoginTick = -1;
		oldAchievementDiaries.clear();
		changedDuringLogin = false;
	}

	public void setOldAchievementDiaries()
	{
		for (@Varbit int diary : DIARIES)
		{
			int value = client.getVarbitValue(diary);
			oldAchievementDiaries.put(diary, value);
		}
	}
}
