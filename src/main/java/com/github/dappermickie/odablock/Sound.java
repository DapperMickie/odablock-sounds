package com.github.dappermickie.odablock;

import java.util.List;
import lombok.Getter;

/**
 * One action per directory. The directory is also the persisted override key.
 * File names are relative to that directory on the sounds-v3 branch.
 */
@Getter
public enum Sound
{
	// General Settings
	WELCOME_SCREEN("welcomescreen", "Welcome Screen", "WelcomeScreen.wav"),

	// Specs & Combat
	RUBY_PROC("rubyproc", "Ruby Bolt Proc", "RubyProc.wav"),
	ZEBAK_ROAR("zebakroar", "Zebak Roar", "ZebakRoar.wav"),
	VENGEANCE("vengeance", "Vengeance", "Vengeance.wav"),
	DDS_SPEC("ddsspec", "DDS Spec", "DdsSpec_r1.wav", "DdsSpec_r2.wav", "DdsSpec_r3.wav"),
	AGS_SPEC("agsspec", "AGS Spec", "AgsSpec_r1.wav", "AgsSpec_r2.wav", "AgsSpec_r3.wav"),
	ACB_SPEC("acbspec", "ACB Spec", "AcbSpec_r1.wav", "AcbSpec_r2.wav", "AcbSpec_r3.wav"),
	DH_AXE_CHOP("dhchop", "DH Axe Chop", "DhAxe_chop_r1.wav", "DhAxe_chop_r2.wav"),
	DH_AXE_HACK("dhhack", "DH Axe Hack", "DhAxe_hack_r1.wav", "DhAxe_hack_r2.wav"),
	DH_AXE_BLOCK("dhblock", "DH Axe Block", "DhAxe_block_r1.wav", "DhAxe_block_r2.wav", "DhAxe_block_r3.wav"),
	DH_AXE_SMASH("dhsmash", "DH Axe Smash", "DhAxe_smash_r1.wav", "DhAxe_smash_r2.wav", "DhAxe_smash_r3.wav"),
	SMITED_NO_PRAYER("smited", "Prayer Down", "SmitedNoPrayer.wav"),
	REDEMPTION_PROC("redemption", "Redemption Proc",
		"RedemptionProc_r1.wav", "RedemptionProc_r2.wav", "RedemptionProc_r3.wav", "RedemptionProc_r4.wav"),

	// PvP / PvM
	KILLING_SOMEONE("playerkilling", "Killing Player",
		"KillingSomeone_r1.wav", "KillingSomeone_r2.wav", "KillingSomeone_r3.wav", "KillingSomeone_r4.wav"),
	REPORT_PLAYER("reportplayer", "Report Player",
		"ReportPlayer_r1.wav", "ReportPlayer_r2.wav", "ReportPlayer_r3.wav"),
	CLICKING_PK_LOOT_CHEST("pkchest", "PK Chest", "ClickingPkLootChest.wav"),
	SNOWBALL("snowball", "Snowballed", "Snowball_r1.wav", "Snowball_r2.wav"),
	FREEZE("freeze", "Freeze", "Freeze.wav"),
	CRYPT("crypt", "Crypt (Dharok Barrows)", "Crypt.wav"),
	EMPTY_CHEST("fahhhhh", "Empty Barrows / Moons Chest", "Fahhhhh.wav"),
	NIGHTMARE_PARASITE("nightmareparasite", "Nightmare Parasite", "Pinky.wav"),

	// Achievements & Milestones
	LEVEL_UP("levelup", "Level Up", "LevelUpCompleted_r1.wav"),
	REGULAR_GAMON("regulargamon", "Level 99", "Regular_Gamon.wav"),
	BIG_GAMON("biggamon", "Max Total Level", "Big_Gamon.wav"),
	QUEST("quest", "Quest Completed", "QuestCompleted_r1.wav"),
	COLLECTION_LOG_SLOT("collectionlog", "Collection Log", "ColLogSlotCompleted_r1.wav"),
	ACHIEVEMENT_DIARY("achievementdiary", "Achievement Diary",
		"AchievementDiary_r1.wav", "AchievementDiary_r2.wav"),
	COMBAT_TASK("combattask", "Combat Achievement", "CombatTaskCompleted_r1.wav"),
	DEATH("death", "Death", "DyingHCIMCompleted_r1.wav"),
	NEW_PET("newpet", "New Pet", "NewPet.wav"),
	THE_CRANE("thecrane", "The Crane", "thecrane.wav"),
	KILLING_RAT_OR_SCURRIUS("killingrat", "Killing Rat / Scurrius",
		"KillingRatOrScurrius_r1.wav", "KillingRatOrScurrius_r2.wav"),

	// Trades & Interactions
	ACCEPTED_TRADE("accepttrade", "Accept Trade", "AcceptTrade.wav"),
	DECLINE_TRADE("declinetrade", "Decline Trade", "DeclineTrade.wav"),
	DISMISSING_RANDOM_EVENT("dismissrandomevent", "Dismiss Random Event",
		"DismissingRandomEvent.wav", "Snowball_r1.wav"),
	GETTING_RAGGED("gettingragged", "Random Event Spawned", "GettingRagged.wav", "GettingRagged_r2.wav"),
	PHOENIX_NECKLACE("phoenixnecklace", "Phoenix Necklace", "PhoenixNecklace.wav"),
	PETTING_DOG("pettingdog", "Pet Dog", "PettingDog.wav"),
	EASTER_EGG_STRAYDOG_BONE("givebone", "Give Bone", "GiveBone.wav"),
	HAIRDRESSER("hairdresser", "Hairdresser", "Hairdresser_r1.wav", "Hairdresser_r2.wav", "Hairdresser_r3.wav"),
	TURNING_ON_RUN("turningonrun", "Turn On Run", "TurningOnRun.wav"),
	ITEM_DROP("itemdrop", "Item Drop", "OhMyRod.wav"),
	TYPING_IN_BANKPIN("typingbankpin", "Bank Pin", "TypingInBankpin.wav"),

	// Tombs of Amascut
	WHITE_LIGHT_AFTER_RAID("whitelight", "White Chest Light", "WhiteLightAfterRaid.wav"),
	GETTING_PURPLE("gettingpurple", "Purple Chest", "GettingPurple_r1.wav", "GettingPurple_r2.wav"),
	TOA_CHEST_OPENS("toachestopens", "Opening the Chest (TOA / TFA)", "ToaChestOpens.wav"),

	// Music & Emotes
	WARRIOR("warriors", "Odablock Warriors", "odablock_warriors.wav"),
	TERRY("terry", "Terry - Odablock X @ACRAZEOFFICIAL", "Terry.wav"),

	// Livestream
	LIVESTREAM("livestream", "Livestream Go Live", "Livestream.wav"),

	// Notifications
	ODAS_ALERT("odasalert", "Notification Alert", "OdasAlert.wav"),

	// Other
	CLIENT_DISCONNECTS("clientdisconnects", "Client Disconnects", "ClientDisconnects.wav");

	private final String directory;
	private final String displayName;
	private final List<String> fileNames;

	Sound(String directory, String displayName, String... fileNames)
	{
		this.directory = directory;
		this.displayName = displayName;
		this.fileNames = List.of(fileNames);
	}
}
