package com.github.dappermickie.odablock.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.ui.components.PluginErrorPanel;
import net.runelite.client.util.SwingUtil;

/** Build a row once per picker visit. Searching only changes its visibility. */
final class PickerResults extends JPanel
{
	private static final String RESULTS = "results";
	private static final String INFO = "info";

	final IconTextField searchField = new IconTextField();
	private final VerticalScrollPane scroll = new VerticalScrollPane();
	private final CardLayout cards = new CardLayout();
	private final PluginErrorPanel info = new PluginErrorPanel();
	private final Map<JPanel, String> rows = new LinkedHashMap<>();

	PickerResults()
	{
		setLayout(cards);
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(ColorScheme.DARK_GRAY_COLOR);
		wrapper.setBorder(new EmptyBorder(20, 8, 20, 8));
		wrapper.add(info, BorderLayout.NORTH);
		add(scroll, RESULTS);
		add(wrapper, INFO);

		searchField.setIcon(IconTextField.Icon.SEARCH);
		searchField.setPreferredSize(new Dimension(100, 28));
		searchField.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		searchField.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		searchField.addClearListener(this::filter);
		searchField.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent event)
			{
				filter();
			}

			@Override
			public void removeUpdate(DocumentEvent event)
			{
				filter();
			}

			@Override
			public void changedUpdate(DocumentEvent event)
			{
				filter();
			}
		});
	}

	JPanel header(JPanel titleRow, JLabel subtitle)
	{
		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(ColorScheme.DARK_GRAY_COLOR);
		header.setBorder(new EmptyBorder(10, 10, 6, 10));
		subtitle.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		subtitle.setBorder(new EmptyBorder(4, 0, 8, 0));
		header.add(titleRow, BorderLayout.NORTH);
		header.add(subtitle, BorderLayout.CENTER);
		header.add(searchField, BorderLayout.SOUTH);
		return header;
	}

	void reset()
	{
		rows.clear();
		SwingUtil.fastRemoveAll(scroll.getContainer());
		searchField.setText("");
		SwingUtilities.invokeLater(searchField::requestFocusInWindow);
	}

	void addRow(JPanel row, String label, String key)
	{
		JPanel margin = new JPanel(new BorderLayout());
		margin.setBackground(ColorScheme.DARK_GRAY_COLOR);
		margin.setBorder(new EmptyBorder(2, 8, 2, 8));
		margin.add(row, BorderLayout.CENTER);
		margin.setMaximumSize(new Dimension(Integer.MAX_VALUE, margin.getPreferredSize().height));
		rows.put(margin, (label + "\n" + key).toLowerCase(Locale.ENGLISH));
		scroll.getContainer().add(margin);
	}

	void showRows()
	{
		scroll.getContainer().add(Box.createVerticalGlue());
		filter();
	}

	void showInfo(String title, String message)
	{
		info.setContent(title, message);
		cards.show(this, INFO);
	}

	private void filter()
	{
		if (rows.isEmpty())
		{
			return;
		}
		String query = searchField.getText().trim().toLowerCase(Locale.ENGLISH);
		boolean matched = false;
		for (Map.Entry<JPanel, String> row : rows.entrySet())
		{
			boolean visible = row.getValue().contains(query);
			row.getKey().setVisible(visible);
			matched |= visible;
		}
		if (matched)
		{
			cards.show(this, RESULTS);
		}
		else
		{
			showInfo("No matches", "Try a different search.");
		}
		scroll.getContainer().revalidate();
		scroll.getContainer().repaint();
		scroll.scrollToTop();
	}
}
