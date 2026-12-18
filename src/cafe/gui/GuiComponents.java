package cafe.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import cafe.gui.GuiIcons.Type;

/**
 * Provides reusable graphical components for Sweet Cream Café. Maintains
 * consistent layouts, icons, and styling throughout the graphical application.
 */
public final class GuiComponents {

	private static final int CARD_RADIUS = 14;

	private static final int ICON_BACKGROUND_SIZE = 44;

	private static final int STATISTIC_ICON_SIZE = 24;

	private static final int ACTION_ICON_SIZE = 30;

	private static final int NAVIGATION_ICON_SIZE = 18;

	private GuiComponents() {
		// Utility class.
	}

	/**
	 * Creates a page heading with supporting descriptive text.
	 */
	public static JPanel createPageHeading(String title, String description) {

		JPanel panel = new JPanel();

		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

		panel.setOpaque(false);

		panel.add(GuiTheme.createTitle(title));

		panel.add(Box.createVerticalStrut(4));

		panel.add(GuiTheme.createMutedLabel(description));

		return panel;
	}

	/**
	 * Creates a centered dashboard statistics card. The value label can be updated
	 * when database data is refreshed.
	 */
	public static JPanel createStatisticCard(String title, JLabel value, String description, Type iconType) {

		JPanel card = createRoundedCard();

		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

		JLabel icon = new JLabel(GuiIcons.createIcon(iconType, STATISTIC_ICON_SIZE, GuiTheme.PRIMARY_TEAL));

		JLabel titleLabel = new JLabel(title);

		titleLabel.setFont(GuiTheme.BOLD_FONT);

		titleLabel.setForeground(GuiTheme.MUTED_TEXT);

		value.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));

		value.setForeground(GuiTheme.DEEP_TEAL);

		JLabel descriptionLabel = createCenteredDescription(description);

		// Center the content horizontally and vertically.
		icon.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		titleLabel.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		value.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		descriptionLabel.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		card.add(Box.createVerticalGlue());

		card.add(icon);

		card.add(Box.createVerticalStrut(6));

		card.add(titleLabel);

		card.add(Box.createVerticalStrut(4));

		card.add(value);

		card.add(Box.createVerticalStrut(4));

		card.add(descriptionLabel);

		card.add(Box.createVerticalGlue());

		card.setPreferredSize(new Dimension(220, 140));

		return card;
	}

	/**
	 * Creates a compact horizontal statistics card for management screens.
	 */
	public static JPanel createCompactStatisticCard(String title, JLabel value, Type iconType) {

		JPanel card = createRoundedCard();

		card.setLayout(new BorderLayout(GuiTheme.SMALL_SPACING, 0));

		card.setBorder(GuiTheme.createPadding(12));

		JLabel icon = new JLabel(GuiIcons.createIcon(iconType, STATISTIC_ICON_SIZE, GuiTheme.PRIMARY_TEAL));

		JLabel titleLabel = new JLabel(title);

		titleLabel.setFont(GuiTheme.BOLD_FONT);

		titleLabel.setForeground(GuiTheme.MUTED_TEXT);

		value.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));

		value.setForeground(GuiTheme.DEEP_TEAL);

		card.add(icon, BorderLayout.WEST);

		card.add(titleLabel, BorderLayout.CENTER);

		card.add(value, BorderLayout.EAST);

		card.setPreferredSize(new Dimension(220, 68));

		return card;
	}

	/**
	 * Creates a clickable dashboard card with a centered icon, title, and
	 * description.
	 */
	public static JButton createActionCard(String title, String description, Type iconType, Runnable action) {

		JButton button = new JButton() {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics graphics) {

				Color background = GuiTheme.WHITE;

				// Provide feedback when hovering or pressing.
				if (getModel().isPressed()) {

					background = GuiTheme.BORDER_COLOR;

				} else if (getModel().isRollover()) {

					background = GuiTheme.SOFT_MINT;
				}

				paintRoundedBackground(graphics, getWidth(), getHeight(), background, GuiTheme.BORDER_COLOR,
						CARD_RADIUS);

				super.paintComponent(graphics);

				// Preserve visible keyboard focus.
				if (isFocusOwner()) {

					paintFocusOutline(graphics, getWidth(), getHeight());
				}
			}
		};

		button.setLayout(new BoxLayout(button, BoxLayout.Y_AXIS));

		button.setOpaque(false);

		button.setContentAreaFilled(false);

		button.setBorderPainted(false);

		button.setFocusPainted(false);

		button.setRolloverEnabled(true);

		button.setBorder(GuiTheme.createPadding(GuiTheme.MEDIUM_SPACING));

		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		JPanel iconBackground = createIconBackground(iconType);

		JLabel titleLabel = GuiTheme.createHeading(title);

		JLabel descriptionLabel = createCenteredDescription(description);

		iconBackground.setAlignmentX(JPanel.CENTER_ALIGNMENT);

		titleLabel.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		descriptionLabel.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		button.add(Box.createVerticalGlue());

		button.add(iconBackground);

		button.add(Box.createVerticalStrut(GuiTheme.SMALL_SPACING));

		button.add(titleLabel);

		button.add(Box.createVerticalStrut(4));

		button.add(descriptionLabel);

		button.add(Box.createVerticalGlue());

		button.setPreferredSize(new Dimension(260, 140));

		button.getAccessibleContext().setAccessibleName(title);

		button.getAccessibleContext().setAccessibleDescription(description);

		button.addActionListener(_ -> action.run());

		return button;
	}

	/**
	 * Creates a sidebar navigation button with a matching icon and a custom
	 * keyboard focus indicator.
	 */
	public static JButton createNavigationButton(String title, Type iconType, Runnable action) {

		JButton button = new JButton(title) {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics graphics) {

				super.paintComponent(graphics);

				// Display a subtle focus indicator instead of
				// the default outline around the button text.
				if (isFocusOwner()) {

					Graphics2D g = (Graphics2D) graphics.create();

					try {

						g.setColor(GuiTheme.SOFT_MINT);

						g.fillRoundRect(3, 10, 3, getHeight() - 20, 3, 3);

					} finally {

						g.dispose();
					}
				}
			}
		};

		button.setFont(GuiTheme.BOLD_FONT);

		button.setForeground(GuiTheme.WHITE);

		button.setBackground(GuiTheme.SIDEBAR_TEAL);

		button.setIcon(GuiIcons.createIcon(iconType, NAVIGATION_ICON_SIZE, GuiTheme.WHITE));

		button.setIconTextGap(10);

		button.setOpaque(true);

		button.setContentAreaFilled(true);

		button.setFocusPainted(false);

		button.setBorderPainted(false);

		button.setHorizontalAlignment(SwingConstants.LEFT);

		button.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 12));

		button.setMargin(new Insets(0, 0, 0, 0));

		button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

		button.setAlignmentX(JButton.LEFT_ALIGNMENT);

		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		button.addActionListener(_ -> action.run());

		return button;
	}

	/**
	 * Highlights the currently selected navigation screen.
	 */
	public static void setNavigationSelected(JButton button, boolean selected) {

		Color background = selected ? GuiTheme.PRIMARY_TEAL : GuiTheme.SIDEBAR_TEAL;

		button.setBackground(background);

		button.setForeground(GuiTheme.WHITE);
	}

	/**
	 * Adds a matching icon to an existing application button. Can be reused for
	 * refresh, printing, saving, and other actions.
	 */
	public static void addButtonIcon(JButton button, Type iconType) {

		button.setIcon(GuiIcons.createIcon(iconType, 16, button.getForeground()));

		button.setIconTextGap(8);

		button.setHorizontalAlignment(SwingConstants.CENTER);

		button.setVerticalAlignment(SwingConstants.CENTER);
	}

	/**
	 * Creates a reusable rounded white card.
	 */
	public static JPanel createRoundedCard() {

		JPanel card = new JPanel() {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics graphics) {

				super.paintComponent(graphics);

				paintRoundedBackground(graphics, getWidth(), getHeight(), GuiTheme.WHITE, GuiTheme.BORDER_COLOR,
						CARD_RADIUS);
			}
		};

		card.setOpaque(false);

		card.setBorder(GuiTheme.createPadding(GuiTheme.MEDIUM_SPACING));

		return card;
	}

	/**
	 * Creates the soft mint background for a quick-action icon.
	 */
	private static JPanel createIconBackground(Type iconType) {

		JPanel background = new JPanel(new BorderLayout()) {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics graphics) {

				super.paintComponent(graphics);

				paintRoundedBackground(graphics, getWidth(), getHeight(), GuiTheme.SOFT_MINT, null, 12);
			}
		};

		background.setOpaque(false);

		Dimension size = new Dimension(ICON_BACKGROUND_SIZE, ICON_BACKGROUND_SIZE);

		background.setPreferredSize(size);

		background.setMinimumSize(size);

		background.setMaximumSize(size);

		JLabel icon = new JLabel(GuiIcons.createIcon(iconType, ACTION_ICON_SIZE, GuiTheme.PRIMARY_TEAL));

		icon.setHorizontalAlignment(SwingConstants.CENTER);

		icon.setVerticalAlignment(SwingConstants.CENTER);

		background.add(icon, BorderLayout.CENTER);

		return background;
	}

	/**
	 * Creates a centered description that supports text wrapping.
	 */
	private static JLabel createCenteredDescription(String text) {

		JLabel label = GuiTheme.createMutedLabel("<html><div style='text-align:center;'>" + text + "</div></html>");

		label.setHorizontalAlignment(SwingConstants.CENTER);

		return label;
	}

	/**
	 * Paints a rounded background with an optional border. Shared by statistic
	 * cards, action buttons, and icon backgrounds.
	 */
	private static void paintRoundedBackground(Graphics graphics, int width, int height, Color background, Color border,
			int radius) {

		Graphics2D g = (Graphics2D) graphics.create();

		try {

			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			g.setColor(background);

			g.fillRoundRect(0, 0, width - 1, height - 1, radius, radius);

			if (border != null) {

				g.setColor(border);

				g.drawRoundRect(0, 0, width - 1, height - 1, radius, radius);
			}

		} finally {

			g.dispose();
		}
	}

	/**
	 * Draws a visible focus indicator for keyboard navigation.
	 */
	private static void paintFocusOutline(Graphics graphics, int width, int height) {

		Graphics2D g = (Graphics2D) graphics.create();

		try {

			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			g.setColor(GuiTheme.PRIMARY_TEAL);

			g.drawRoundRect(3, 3, width - 7, height - 7, CARD_RADIUS, CARD_RADIUS);

		} finally {

			g.dispose();
		}
	}

	/**
	 * Creates a transparent panel with vertically arranged components.
	 */
	public static JPanel createVerticalPanel() {

		JPanel panel = new JPanel();

		panel.setOpaque(false);
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

		return panel;
	}

	/**
	 * Applies compact sizing to secondary workspace controls.
	 */
	public static void styleCompactButton(JButton button) {

		button.setMargin(new Insets(3, 8, 3, 8));

		int extraWidth = button.getText().length() > 1 ? 24 : 0;

		button.setPreferredSize(new Dimension(button.getPreferredSize().width + extraWidth, 32));
	}

	/**
	 * Creates a top-aligned scrollable area that follows the viewport width.
	 */
	public static JScrollPane createVerticalScrollPane(JComponent content) {

		ScrollableContentPanel viewport = new ScrollableContentPanel();

		viewport.add(content, BorderLayout.NORTH);

		JScrollPane scroll = new JScrollPane(viewport);

		scroll.setBorder(BorderFactory.createEmptyBorder());

		scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

		scroll.getViewport().setBackground(GuiTheme.WHITE);
		scroll.getVerticalScrollBar().setUnitIncrement(16);

		return scroll;
	}

	/**
	 * Formats monetary values consistently in the ordering interface.
	 */
	public static String formatMoney(BigDecimal amount) {

		return String.format(Locale.US, "$%.2f", amount);
	}

	/**
	 * Escapes and wraps label text within a specified display width.
	 */
	public static String wrapText(String text, int width) {

		return "<html><div style='width:" + width + "px'>"
				+ text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</div></html>";
	}

	/**
	 * Prevents horizontal overflow while allowing vertical scrolling.
	 */
	private static class ScrollableContentPanel extends JPanel implements Scrollable {

		private static final long serialVersionUID = 1L;

		ScrollableContentPanel() {

			super(new BorderLayout());

			setBackground(GuiTheme.WHITE);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize() {

			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {

			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {

			return Math.max(16, visible.height - 16);
		}

		@Override
		public boolean getScrollableTracksViewportWidth() {

			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight() {

			return false;
		}
	}

	/**
	 * Creates a reusable placeholder for graphical features that are currently
	 * under development.
	 */
	public static JPanel createPlaceholderPanel(String title, String description) {

		JPanel panel = new JPanel(new BorderLayout(0, GuiTheme.LARGE_SPACING));

		panel.setBackground(GuiTheme.PALE_TEAL);

		panel.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		panel.add(createPageHeading(title, description), BorderLayout.NORTH);

		JPanel card = createRoundedCard();

		card.setLayout(new BorderLayout());

		JPanel content = new JPanel();

		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

		content.setOpaque(false);

		JLabel heading = GuiTheme.createTitle("Coming Soon");

		JLabel message = createCenteredDescription("This graphical feature is currently under development.");

		JLabel instructions = createCenteredDescription("Please use the console interface to complete this task.");

		heading.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		message.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		instructions.setAlignmentX(JLabel.CENTER_ALIGNMENT);

		content.add(Box.createVerticalGlue());

		content.add(heading);

		content.add(Box.createVerticalStrut(GuiTheme.MEDIUM_SPACING));

		content.add(message);

		content.add(Box.createVerticalStrut(4));

		content.add(instructions);

		content.add(Box.createVerticalGlue());

		card.add(content, BorderLayout.CENTER);

		panel.add(card, BorderLayout.CENTER);

		return panel;
	}
}
