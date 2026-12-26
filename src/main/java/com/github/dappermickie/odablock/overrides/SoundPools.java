package com.github.dappermickie.odablock.overrides;

import com.github.dappermickie.odablock.Sound;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** UI order and compatibility with overrides saved before directory-based keys. */
public final class SoundPools
{
	private static final Map<String, String> LEGACY_OVERRIDE_KEYS = buildLegacyKeys();
	private static final Map<String, String> DISPLAY_NAMES = new LinkedHashMap<>();
	private static final List<String> ALL_DIRECTORIES;

	static
	{
		for (Sound sound : Sound.values())
		{
			DISPLAY_NAMES.put(sound.getDirectory(), sound.getDisplayName());
		}
		List<String> directories = new ArrayList<>(DISPLAY_NAMES.keySet());
		Collator collator = displayOrder();
		directories.sort((left, right) -> collator.compare(getDisplayName(left), getDisplayName(right)));
		ALL_DIRECTORIES = List.copyOf(directories);
	}

	private SoundPools()
	{
	}

	public static List<String> allDirectories()
	{
		return ALL_DIRECTORIES;
	}

	static boolean isKnown(String directory)
	{
		return DISPLAY_NAMES.containsKey(directory);
	}

	static Collator displayOrder()
	{
		Collator collator = Collator.getInstance(Locale.ENGLISH);
		collator.setStrength(Collator.PRIMARY);
		return collator;
	}

	public static String getDisplayName(String directory)
	{
		String label = DISPLAY_NAMES.get(directory);
		return label == null ? SoundLabelNormalizer.normalize(directory) : label;
	}

	/**
	 * Maps persisted override keys from older plugin versions to sound directories.
	 */
	public static String normalizePoolKey(final String key)
	{
		if (key == null || key.isEmpty())
		{
			return key;
		}
		return LEGACY_OVERRIDE_KEYS.getOrDefault(key, key);
	}

	private static Map<String, String> buildLegacyKeys()
	{
		Map<String, String> legacy = new LinkedHashMap<>();
		legacy.put("death", "death");
		legacy.put("levelUp", "levelup");
		legacy.put("collectionLog", "collectionlog");
		legacy.put("questCompleted", "quest");
		legacy.put("combatAchievement", "combattask");
		legacy.put("achievementDiary", "achievementdiary");
		legacy.put("newPet", "newpet");
		legacy.put("petDog", "pettingdog");
		legacy.put("acceptTrade", "accepttrade");
		legacy.put("declineTrade", "declinetrade");
		legacy.put("dismissRandomEvent", "dismissrandomevent");
		legacy.put("vengeance", "vengeance");
		legacy.put("killingPlayer", "playerkilling");
		legacy.put("reportPlayer", "reportplayer");
		legacy.put("zebakRoar", "zebakroar");
		legacy.put("rubyBoltProc", "rubyproc");
		legacy.put("bankPin", "typingbankpin");
		legacy.put("prayerDown", "smited");
		legacy.put("turnOnRun", "turningonrun");
		legacy.put("redemptionProc", "redemption");
		legacy.put("ddsSpec", "ddsspec");
		legacy.put("agsSpec", "agsspec");
		legacy.put("acbSpec", "acbspec");
		legacy.put("dhAxeChop", "dhchop");
		legacy.put("dhAxeHack", "dhhack");
		legacy.put("dhAxeSmash", "dhsmash");
		legacy.put("dhAxeBlock", "dhblock");
		legacy.put("toaPurpleChest", "gettingpurple");
		legacy.put("toaWhiteChest", "whitelight");
		legacy.put("toaChestOpens", "toachestopens");
		legacy.put("tobPurpleChest", "gettingpurple");
		legacy.put("tobWhiteChest", "whitelight");
		legacy.put("coxPurpleChest", "gettingpurple");
		legacy.put("coxWhiteChest", "whitelight");
		legacy.put("pkChest", "pkchest");
		legacy.put("giveBone", "givebone");
		legacy.put("hairdresser", "hairdresser");
		legacy.put("snowballed", "snowball");
		legacy.put("killingRat", "killingrat");
		return Collections.unmodifiableMap(legacy);
	}
}
