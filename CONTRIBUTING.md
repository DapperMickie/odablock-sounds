# Adding a sound

For a personal sound pack, use the [custom folder and override picker](README.md#customizing-your-sounds). The instructions below cover sounds shipped to everyone.

## Add a recording to an existing action

1. Put the WAV in the action's folder on the [sounds-v3 branch](https://github.com/DapperMickie/odablock-sounds/tree/sounds-v3). Keep the exact filename and case. A new filename is picked up as a missing file. Bump `SOUNDVERSION` on that branch when replacing existing bytes under the same name.
2. Append the filename to that action in [Sound.java](src/main/java/com/github/dappermickie/odablock/Sound.java). For example, a second bank PIN recording would change one entry.

```java
TYPING_IN_BANKPIN("typingbankpin", "Bank Pin", "TypingInBankpin.wav", "TypingInBankpin_r2.wav"),
```

The downloader, picker and random selection all use this entry. Players who selected specific clips keep their selection. The new recording joins the default pool.

## Add a game action

Each action owns the events it listens to, its settings checks, any state it needs and the cue it plays. Put events that describe one outcome in the same class. For example, [PetAndCollectionLog](src/main/java/com/github/dappermickie/odablock/sounds/PetAndCollectionLog.java) chooses one cue when two messages describe a single pet.

1. Add a class in [sounds](src/main/java/com/github/dappermickie/odablock/sounds) that implements [SoundAction](src/main/java/com/github/dappermickie/odablock/sounds/SoundAction.java). Use RuneLite's `@Subscribe` for ordinary events. [Death](src/main/java/com/github/dappermickie/odablock/sounds/Death.java) is a complete example.
2. Add the class once to [SoundActions.TYPES](src/main/java/com/github/dappermickie/odablock/sounds/SoundActions.java). The registry creates the action with Guice, binds its callbacks once and attaches or detaches its RuneLite listeners with the plugin. Leave `OdablockPlugin` alone.
3. Reuse an existing cue or add a new entry in [Sound.java](src/main/java/com/github/dappermickie/odablock/Sound.java) with a stable, unique folder, picker name and WAV filenames. Add a switch to [OdablockConfig](src/main/java/com/github/dappermickie/odablock/OdablockConfig.java) if the action should have its own setting.

For example, the existing [Bank PIN action](src/main/java/com/github/dappermickie/odablock/sounds/BankPin.java) binds just one effect ID.

```java
@Singleton
public final class BankPin implements SoundAction
{
	@Inject private OdablockConfig config;
	@Inject private SoundEngine engine;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onEffect(SoundEffectID.PIN_BEEP, event -> {
			if (config.bankPin())
			{
				event.consume();
				engine.play(Sound.TYPING_IN_BANKPIN);
			}
		});
	}
}
```

[SoundTriggers](src/main/java/com/github/dappermickie/odablock/sounds/SoundTriggers.java) covers events where actions share a rule. Use only the hooks the action needs.

| Need | Hook | Example |
| --- | --- | --- |
| Replace one game sound | `onEffect` checks the ID first. Consume only when replacing the sound. | [RubyBoltProc](src/main/java/com/github/dappermickie/odablock/sounds/RubyBoltProc.java) |
| Match text | `onChat` runs first, then `onGameMessage` for game and spam messages. Return true to stop matching. Rules run in registry order within each group. | [Trade](src/main/java/com/github/dappermickie/odablock/sounds/Trade.java) |
| Handle an existing scene and live spawns once | `onSpawn` handles game objects, walls and NPCs. Use this hook alone for those events. | [ToaChestLight](src/main/java/com/github/dappermickie/odablock/sounds/ToaChestLight.java) |
| Wait for a logged-in player | `onTick` runs only with a local player. | [CoxSounds](src/main/java/com/github/dappermickie/odablock/sounds/CoxSounds.java) |
| Track state | `onStart`, `onLogin`, `onSetting` and `onStop` run on the client thread. `onReset` covers logout, hop and disable. `onLogout` also covers lost connections, but excludes disable. | [AchievementDiaries](src/main/java/com/github/dappermickie/odablock/sounds/AchievementDiaries.java) |

Use `engine.play(action)` for normal cues, `engine.play(action, delay)` for delayed cues and `engine.playManagedClip(action)` for stoppable music. Playback handles the file choice, volume and scheduling.

## Check the change

Run `./gradlew clean build` on macOS or Linux, or `.\gradlew.bat clean build` in PowerShell. Tests use temporary files, silent audio and intercepted requests.

- [SoundFileManagerTest](src/test/java/com/github/dappermickie/odablock/SoundFileManagerTest.java) checks the catalog's download paths, cache repairs, failed updates and custom files.
- [SoundOverrideServiceTest](src/test/java/com/github/dappermickie/odablock/overrides/SoundOverrideServiceTest.java) checks directory uniqueness, legacy keys, custom folders, imports and selection.
- Add a matching and a nonmatching case to [PluginEventsTest](src/test/java/com/github/dappermickie/odablock/PluginEventsTest.java) or the relevant focused test. Check disabled behavior, player attribution and repeated events where applicable.
- For a manual check, run `./gradlew run`, preview the file in the picker, trigger it in game and verify that an existing override survives a plugin restart.

## Compatibility

The plugin stores overrides in `odablockplugin.soundOverridePools`. A key such as `"typingbankpin": ["custom/hello.wav"]` refers to a file in the global custom folder. A legacy `typingbankpin/custom/` folder replaces the action's default pool. Explicit selections can use another action's files. [SoundPools](src/main/java/com/github/dappermickie/odablock/overrides/SoundPools.java) maps historical settings to current directories.

Keep the WAVs and the face images on their asset branch. The plugin checks the version on startup and repairs missing or invalid files. It writes the new version only after the whole sound catalog succeeds. Opening the picker refreshes the local file index. Changing overrides or switching profiles rebuilds the choices on the next read.
