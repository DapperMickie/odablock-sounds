package com.github.dappermickie.odablock.ui;

import com.github.dappermickie.odablock.OdablockConfig;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

@Singleton
public final class OverridesNavigation
{
	@Inject private ClientToolbar clientToolbar;
	@Inject private OdablockConfig config;
	@Inject private Provider<SoundOverridesPanel> panel;
	private NavigationButton button;
	private SoundOverridesPanel activePanel;

	@Subscribe(priority = -1)
	public void onProfileChanged(ProfileChanged event)
	{
		// Invalidate the previous profile's selections before the sidebar reads the new ones.
		SwingUtilities.invokeLater(this::profileChanged);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (OdablockConfig.CONFIG_GROUP.equals(event.getGroup()) && "showSidebar".equals(event.getKey()))
		{
			SwingUtilities.invokeLater(this::refresh);
		}
	}

	public void refresh()
	{
		remove();
		if (!config.showSidebar())
		{
			return;
		}
		activePanel = panel.get();
		button = NavigationButton.builder()
			.tooltip("Odablock Sound Overrides")
			.icon(createOverridesIcon())
			.priority(8)
			.panel(activePanel)
			.build();
		clientToolbar.addNavigation(button);
	}

	public void profileChanged()
	{
		if (activePanel != null)
		{
			activePanel.profileChanged();
		}
	}

	public void remove()
	{
		if (button != null)
		{
			clientToolbar.removeNavigation(button);
			button = null;
			activePanel = null;
		}
	}

	private static BufferedImage createOverridesIcon()
	{
		final int size = 16;
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try
		{
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

			Color speakerColor = new Color(235, 235, 235);
			graphics.setColor(speakerColor);

			int[] speakerX = {3, 6, 9, 9, 6, 3};
			int[] speakerY = {6, 6, 3, 13, 10, 10};
			graphics.fillPolygon(speakerX, speakerY, speakerX.length);

			graphics.setStroke(new java.awt.BasicStroke(1.4f));
			Color waveColor = new Color(255, 152, 41);
			graphics.setColor(waveColor);
			graphics.drawArc(7, 4, 4, 8, -55, 110);
			graphics.drawArc(9, 2, 5, 12, -55, 110);
		}
		finally
		{
			graphics.dispose();
		}
		return image;
	}
}
