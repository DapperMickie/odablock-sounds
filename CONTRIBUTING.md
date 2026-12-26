# Adding a sound

For a personal sound pack, use the [custom folder and override picker](README.md#customizing-your-sounds). The instructions below cover sounds shipped to everyone.

## Add a recording to an existing action

1. Put the WAV in the action's folder on the [sounds-v3 branch](https://github.com/DapperMickie/odablock-sounds/tree/sounds-v3). Keep the exact filename and case. A new filename is picked up as a missing file. Bump `SOUNDVERSION` on that branch when replacing existing bytes under the same name.
2. Append the filename to that action in [Sound.java](src/main/java/com/github/dappermickie/odablock/Sound.java). For example, a second bank PIN recording would change one entry.

```java
TYPING_IN_BANKPIN("typingbankpin", "Bank Pin", "TypingInBankpin.wav", "TypingInBankpin_r2.wav"),
```

The downloader, picker and random selection all use this entry. Players who selected specific clips keep their selection. The new recording joins the default pool.

## Add an action

Start with the existing **Bank PIN** example. Follow `TYPING_IN_BANKPIN` from the catalog to `SoundEffectID.PIN_BEEP` in [SoundEffects.java](src/main/java/com/github/dappermickie/odablock/sounds/SoundEffects.java).

1. Add one enum entry with a unique, stable directory, a display name and one or more WAV filenames. The directory is the saved override key. Changing the display name keeps those settings intact.
2. Add the user-facing switch to the relevant section of [OdablockConfig.java](src/main/java/com/github/dappermickie/odablock/OdablockConfig.java). Give it a unique `keyName` and choose a default.
3. Match the event in the smallest applicable handler. Check the ID or message first, then the setting and any local-player, cooldown or location requirements. Call `soundEngine.play(Sound.YOUR_ACTION)`. Consume a RuneLite sound event only when the enabled cue replaces the original sound.

| Trigger | Start here |
| --- | --- |
| Game effects, area sounds and combat animations | [SoundEffects](src/main/java/com/github/dappermickie/odablock/sounds/SoundEffects.java) |
| Chat messages with ordered matching | [ChatSounds](src/main/java/com/github/dappermickie/odablock/sounds/ChatSounds.java) |
| Menu clicks, widgets, deaths and player settings | [InteractionSounds](src/main/java/com/github/dappermickie/odablock/sounds/InteractionSounds.java) |
| Stateful events, including raids and level changes | Existing handler in [sounds](src/main/java/com/github/dappermickie/odablock/sounds) |

A stateful feature with its own events can use a `@Singleton` listener with `@Subscribe` methods. Add it once to [OdablockPlugin.LISTENERS](src/main/java/com/github/dappermickie/odablock/OdablockPlugin.java). The plugin registers and unregisters the same instance. Use [GameSession](src/main/java/com/github/dappermickie/odablock/GameSession.java) for work that needs tick ordering or a reset at login, hop or shutdown.

Only the playback service needs to know about file selection, volume or scheduling. Use `play(action, delay)` for a delayed cue. The music tab uses `playManagedClip(action)` for a track that can be stopped or replaced.

## Check the change

Run `./gradlew clean build` on macOS or Linux, or `.\gradlew.bat clean build` in PowerShell. Tests use temporary files, silent audio and intercepted requests.

- [SoundFileManagerTest](src/test/java/com/github/dappermickie/odablock/SoundFileManagerTest.java) checks the catalog's download paths, cache repairs, failed updates and custom files.
- [SoundOverrideServiceTest](src/test/java/com/github/dappermickie/odablock/overrides/SoundOverrideServiceTest.java) checks directory uniqueness, legacy keys, custom folders, imports and selection.
- Add a matching and a nonmatching case to [PluginEventsTest](src/test/java/com/github/dappermickie/odablock/PluginEventsTest.java) or the relevant focused test. Check disabled behavior, player attribution and repeated events where applicable.
- For a manual check, run `./gradlew run`, preview the file in the picker, trigger it in game and verify that an existing override survives a plugin restart.

## Compatibility

The plugin stores overrides in `odablockplugin.soundOverridePools`. A key such as `"typingbankpin": ["custom/hello.wav"]` refers to a file in the global custom folder. A legacy `typingbankpin/custom/` folder replaces the action's default pool. Explicit selections can use another action's files. [SoundPools](src/main/java/com/github/dappermickie/odablock/overrides/SoundPools.java) maps historical settings to current directories.

Keep the WAVs and the face images on their asset branch. The plugin checks the version on startup and repairs missing or invalid files. It writes the new version only after the whole sound catalog succeeds. Opening the picker refreshes the local file index. Changing overrides or switching profiles rebuilds the choices on the next read.
