package com.github.dappermickie.odablock.sounds;

/**
 * An action owns its RuneLite @Subscribe methods and any state shared between them.
 * Bind only the triggers that need plugin-specific ordering or lifecycle handling.
 */
public interface SoundAction
{
	default void bind(SoundTriggers triggers)
	{
	}
}
