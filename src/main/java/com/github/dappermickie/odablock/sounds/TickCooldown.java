package com.github.dappermickie.odablock.sounds;

/** A delay of N suppresses repeats on the same tick and the next N ticks. */
final class TickCooldown
{
	private final int delay;
	private int last = -1;

	TickCooldown(int delay)
	{
		this.delay = delay;
	}

	void reset()
	{
		last = -1;
	}

	boolean ready(int tick)
	{
		return last == -1 || tick < last || tick - last > delay;
	}

	boolean tryAcquire(int tick)
	{
		if (!ready(tick))
		{
			return false;
		}
		last = tick;
		return true;
	}
}
