package com.github.dappermickie.odablock.ui;

import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import com.github.dappermickie.odablock.overrides.SoundPools;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.SwingUtil;

class ActionPickerView extends JPanel
{
	private final SoundOverrideService soundOverrideService;
	private final Consumer<String> onPoolSelected;
	private final Runnable onCancel;

	private final PickerResults results = new PickerResults();

	ActionPickerView(
		SoundOverrideService soundOverrideService,
		Consumer<String> onPoolSelected,
		Runnable onCancel)
	{
		this.soundOverrideService = soundOverrideService;
		this.onPoolSelected = onPoolSelected;
		this.onCancel = onCancel;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		add(buildHeader(), BorderLayout.NORTH);
		add(results, BorderLayout.CENTER);
	}

	void refresh()
	{
		results.reset();
		var overrides = soundOverrideService.getOverrides();
		for (String directory : SoundPools.allDirectories())
		{
			String label = SoundPools.getDisplayName(directory);
			results.addRow(createRow(directory, label, overrides.containsKey(directory)), label, directory);
		}
		results.showRows();
	}

	private JPanel buildHeader()
	{
		JLabel titleLabel = new JLabel("New Override");
		titleLabel.setFont(FontManager.getRunescapeBoldFont());
		titleLabel.setForeground(Color.WHITE);

		JButton closeButton = new JButton();
		closeButton.setIcon(ToolbarIcons.CLOSE);
		closeButton.setRolloverIcon(ToolbarIcons.CLOSE_HOVER);
		closeButton.setToolTipText("Cancel");
		closeButton.setFocusPainted(false);
		SwingUtil.removeButtonDecorations(closeButton);
		closeButton.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
		closeButton.setBackground(ColorScheme.DARK_GRAY_COLOR);
		closeButton.addActionListener(event -> {
			if (onCancel != null)
			{
				onCancel.run();
			}
		});

		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setOpaque(false);
		titleRow.add(titleLabel, BorderLayout.WEST);
		titleRow.add(closeButton, BorderLayout.EAST);

		return results.header(titleRow, new JLabel("Choose a sound to override"));
	}

	private JPanel createRow(String poolDirectory, String displayName, boolean alreadyOverridden)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		Color accent = alreadyOverridden ? new Color(95, 175, 95) : ColorScheme.BORDER_COLOR;
		row.setBorder(new CompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
			new EmptyBorder(8, 10, 8, 10)
		));

		JLabel nameLabel = new JLabel(displayName);
		nameLabel.setForeground(Color.WHITE);
		nameLabel.setFont(FontManager.getRunescapeFont());

		row.add(nameLabel, BorderLayout.CENTER);

		if (alreadyOverridden)
		{
			JLabel statusLabel = new JLabel("override set");
			statusLabel.setForeground(new Color(95, 175, 95));
			statusLabel.setFont(FontManager.getRunescapeSmallFont());
			row.add(statusLabel, BorderLayout.EAST);
		}

		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		row.setToolTipText(alreadyOverridden
			? "Edit existing override for " + displayName
			: "Create override for " + displayName);

		final Color hoverBackground = ColorScheme.DARK_GRAY_HOVER_COLOR;
		final Color normalBackground = ColorScheme.DARKER_GRAY_COLOR;
		row.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent event)
			{
				row.setBackground(hoverBackground);
			}

			@Override
			public void mouseExited(MouseEvent event)
			{
				row.setBackground(normalBackground);
			}

			@Override
			public void mouseReleased(MouseEvent event)
			{
				if (event.getButton() == MouseEvent.BUTTON1 && onPoolSelected != null)
				{
					onPoolSelected.accept(poolDirectory);
				}
			}
		});
		return row;
	}
}
