package com.github.dappermickie.odablock.ui;

import com.github.dappermickie.odablock.SoundEngine;
import com.github.dappermickie.odablock.overrides.SoundOverrideOption;
import com.github.dappermickie.odablock.overrides.SoundOverrideService;
import com.github.dappermickie.odablock.overrides.SoundPools;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.SwingUtil;

@Slf4j
class SoundPickerView extends JPanel
{
	private final SoundOverrideService soundOverrideService;
	private final SoundEngine soundEngine;
	private final ScheduledExecutorService executor;
	private final Runnable onClose;

	private final JLabel titleLabel;
	private final JLabel summaryLabel;
	private final PickerResults results = new PickerResults();

	private String currentPoolDirectory;
	private int loadId;
	private final Set<String> selectedKeys = new LinkedHashSet<>();

	SoundPickerView(
		SoundOverrideService soundOverrideService,
		SoundEngine soundEngine,
		ScheduledExecutorService executor,
		Runnable onClose)
	{
		this.soundOverrideService = soundOverrideService;
		this.soundEngine = soundEngine;
		this.executor = executor;
		this.onClose = onClose;

		this.titleLabel = new JLabel();
		this.summaryLabel = new JLabel();
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		add(buildHeader(), BorderLayout.NORTH);
		add(results, BorderLayout.CENTER);
	}

	void loadPool(String directory)
	{
		currentPoolDirectory = directory;
		titleLabel.setText(SoundPools.getDisplayName(directory));
		titleLabel.setToolTipText(titleLabel.getText());
		summaryLabel.setText("Loading sounds…");
		results.reset();
		results.showInfo("Loading sounds", "Checking the available files.");
		int request = ++loadId;
		CompletableFuture.supplyAsync(() -> {
			soundOverrideService.refreshFiles();
			return soundOverrideService.getAllSoundOptions(directory);
		}, executor).whenCompleteAsync((options, error) -> {
			if (request != loadId)
			{
				return;
			}
			if (error != null)
			{
				log.warn("Could not load sound options", error);
				summaryLabel.setText(" ");
				results.showInfo("Unable to load sounds", "Go back and try again.");
				return;
			}
			showOptions(directory, options);
		}, SwingUtilities::invokeLater);
	}

	void cancelLoad()
	{
		loadId++;
	}

	private void showOptions(String directory, List<SoundOverrideOption> options)
	{
		Set<String> existing = soundOverrideService.getOverrides().get(directory);
		selectedKeys.clear();
		selectedKeys.addAll(existing == null ? soundOverrideService.getDefaultStorageKeys(directory) : existing);
		updateSummary();
		if (options.isEmpty())
		{
			results.showInfo("No sounds found", "Open the plugin once in-game so the assets can download, then come back here.");
			return;
		}

		for (SoundOverrideOption option : options)
		{
			OptionRow row = new OptionRow(option, selectedKeys.contains(option.getStorageKey()),
				this::toggleSelection, optionToPlay -> soundEngine.preview(optionToPlay.getFile()));
			results.addRow(row, option.getDisplayLabel(), option.getFileName());
		}
		results.showRows();
	}

	private JPanel buildHeader()
	{
		JButton backButton = new JButton();
		backButton.setIcon(ToolbarIcons.BACK);
		backButton.setRolloverIcon(ToolbarIcons.BACK_HOVER);
		backButton.setToolTipText("Back to overrides");
		backButton.setFocusPainted(false);
		SwingUtil.removeButtonDecorations(backButton);
		backButton.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
		backButton.setBackground(ColorScheme.DARK_GRAY_COLOR);
		backButton.addActionListener(event -> {
			cancelLoad();
			if (onClose != null)
			{
				onClose.run();
			}
		});

		titleLabel.setFont(FontManager.getRunescapeBoldFont());
		titleLabel.setForeground(Color.WHITE);
		titleLabel.setBorder(new EmptyBorder(0, 6, 0, 0));

		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setOpaque(false);
		titleRow.add(backButton, BorderLayout.WEST);
		titleRow.add(titleLabel, BorderLayout.CENTER);

		return results.header(titleRow, summaryLabel);
	}

	private void updateSummary()
	{
		summaryLabel.setText(selectedKeys.size() + " selected");
	}

	private void toggleSelection(SoundOverrideOption option)
	{
		String key = option.getStorageKey();
		if (!selectedKeys.remove(key))
		{
			selectedKeys.add(key);
		}
		soundOverrideService.setOverrideFileNames(currentPoolDirectory, new LinkedHashSet<>(selectedKeys));
		updateSummary();
	}
}
