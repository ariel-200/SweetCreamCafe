package cafe.gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.MetalButtonUI;

/**
 * Defines the shared Sweet Cream Café graphical interface theme. Provides
 * consistent colors, typography, spacing, and reusable component styling
 * throughout the application.
 */
public final class GuiTheme {

	// Primary application colors.
	public static final Color DEEP_TEAL = Color.decode("#174E58");
	public static final Color SIDEBAR_TEAL = new Color(0x103F48);
	public static final Color PRIMARY_TEAL = Color.decode("#197D83");
	public static final Color SOFT_MINT = Color.decode("#D5EEEB");
	public static final Color PALE_TEAL = Color.decode("#F0F7F7");
	public static final Color WHITE = Color.WHITE;

	// Supporting interface colors.
	public static final Color TEXT_COLOR = Color.decode("#263238");
	public static final Color MUTED_TEXT = Color.decode("#607D80");
	public static final Color BORDER_COLOR = Color.decode("#D5E3E3");
	public static final Color DANGER = Color.decode("#A33838");

	// Order status colors.
	public static final Color PENDING_BACKGROUND = Color.decode("#FFF0CF");
	public static final Color PENDING_TEXT = Color.decode("#916312");

	public static final Color PREPARING_BACKGROUND = Color.decode("#DDEDFC");
	public static final Color PREPARING_TEXT = Color.decode("#245E98");

	public static final Color COMPLETED_BACKGROUND = Color.decode("#DDF2E5");
	public static final Color COMPLETED_TEXT = Color.decode("#28734A");

	public static final Color CANCELLED_BACKGROUND = Color.decode("#FBE0E0");
	public static final Color CANCELLED_TEXT = Color.decode("#A33838");

	public static final Color REFUNDED_BACKGROUND = Color.decode("#EEE2FA");
	public static final Color REFUNDED_TEXT = Color.decode("#7743A1");

	// Shared typography.
	public static final Font BRAND_FONT = new Font(Font.SERIF, Font.BOLD, 28);

	public static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 26);

	public static final Font HEADING_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 18);

	public static final Font BODY_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 14);

	public static final Font BOLD_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);

	public static final Font SMALL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

	// Shared spacing values.
	public static final int SMALL_SPACING = 8;
	public static final int MEDIUM_SPACING = 16;
	public static final int LARGE_SPACING = 24;

	private GuiTheme() {
		// Utility class.
	}

	/**
	 * Applies shared Swing component defaults. Called before constructing the
	 * graphical interface.
	 */
	public static void applyDefaults() {

		FontUIResource defaultFont = new FontUIResource(BODY_FONT);

		UIManager.put("Label.font", defaultFont);
		UIManager.put("Label.foreground", TEXT_COLOR);

		UIManager.put("Button.font", new FontUIResource(BOLD_FONT));
		UIManager.put("Button.background", PRIMARY_TEAL);
		UIManager.put("Button.foreground", WHITE);

		// Apply consistent button focus styling throughout the application.
		UIManager.put("ButtonUI", CafeButtonUI.class.getName());
		UIManager.put(CafeButtonUI.class.getName(), CafeButtonUI.class);

		UIManager.put("Panel.background", PALE_TEAL);

		UIManager.put("TextField.font", defaultFont);
		UIManager.put("TextField.background", WHITE);
		UIManager.put("TextField.foreground", TEXT_COLOR);
		UIManager.put("TextField.caretForeground", TEXT_COLOR);

		UIManager.put("TextArea.font", defaultFont);
		UIManager.put("TextArea.background", WHITE);
		UIManager.put("TextArea.foreground", TEXT_COLOR);

		UIManager.put("ComboBox.font", defaultFont);
		UIManager.put("ComboBox.background", WHITE);
		UIManager.put("ComboBox.foreground", TEXT_COLOR);

		UIManager.put("CheckBox.font", defaultFont);
		UIManager.put("RadioButton.font", defaultFont);

		UIManager.put("Table.font", defaultFont);
		UIManager.put("Table.background", WHITE);
		UIManager.put("Table.foreground", TEXT_COLOR);
		UIManager.put("Table.selectionBackground", SOFT_MINT);
		UIManager.put("Table.selectionForeground", DEEP_TEAL);
		UIManager.put("Table.gridColor", BORDER_COLOR);
		UIManager.put("Table.rowHeight", 32);

		UIManager.put("TableHeader.font", new FontUIResource(BOLD_FONT));

		UIManager.put("TableHeader.background", DEEP_TEAL);
		UIManager.put("TableHeader.foreground", WHITE);

		UIManager.put("OptionPane.messageFont", defaultFont);
		UIManager.put("OptionPane.buttonFont", new FontUIResource(BOLD_FONT));

		UIManager.put("TitledBorder.font", new FontUIResource(BOLD_FONT));

		UIManager.put("TitledBorder.titleColor", DEEP_TEAL);
	}

	/**
	 * Replaces the default text focus rectangle with a clean, contrasting indicator
	 * along the bottom of the button.
	 */
	public static class CafeButtonUI extends MetalButtonUI {

		public static ComponentUI createUI(JComponent component) {

			return new CafeButtonUI();
		}

		@Override
		protected void paintFocus(Graphics graphics, AbstractButton button, Rectangle viewRect, Rectangle textRect,
				Rectangle iconRect) {

			Color background = button.getBackground();

			int brightness = (background.getRed() * 299 + background.getGreen() * 587 + background.getBlue() * 114)
					/ 1000;

			Graphics focus = graphics.create();

			try {

				focus.setColor(brightness < 150 ? WHITE : DEEP_TEAL);

				focus.fillRect(5, button.getHeight() - 6, Math.max(0, button.getWidth() - 10), 2);

			} finally {

				focus.dispose();
			}
		}
	}

	/**
	 * Creates a consistently styled primary action button.
	 */
	public static JButton createPrimaryButton(String text) {

		return createButton(text, PRIMARY_TEAL, WHITE);
	}

	public static JButton createSecondaryButton(String text) {

		return createSecondaryButton(text, DEEP_TEAL);
	}

	/**
	 * Creates a secondary action with the shared mint background and a semantic
	 * text color.
	 */
	public static JButton createSecondaryButton(String text, Color foreground) {

		return createButton(text, SOFT_MINT, foreground);
	}

	/**
	 * Creates a button for destructive or sensitive actions.
	 */
	public static JButton createDangerButton(String text) {

		return createButton(text, DANGER, WHITE);
	}

	/**
	 * Provides shared button formatting.
	 */
	private static JButton createButton(String text, Color background, Color foreground) {

		JButton button = new JButton(text);

		button.setFont(BOLD_FONT);
		button.setBackground(background);
		button.setForeground(foreground);
		button.setOpaque(true);
		button.setContentAreaFilled(true);
		button.setFocusPainted(true);

		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		button.setMargin(new Insets(10, 18, 10, 18));

		return button;
	}

	/**
	 * Creates a standard application page title.
	 */
	public static JLabel createTitle(String text) {

		JLabel label = new JLabel(text);

		label.setFont(TITLE_FONT);
		label.setForeground(DEEP_TEAL);

		return label;
	}

	/**
	 * Creates a reusable section heading.
	 */
	public static JLabel createHeading(String text) {

		JLabel label = new JLabel(text);

		label.setFont(HEADING_FONT);
		label.setForeground(DEEP_TEAL);

		return label;
	}

	/**
	 * Creates a label for supporting information.
	 */
	public static JLabel createMutedLabel(String text) {

		JLabel label = new JLabel(text);

		label.setFont(SMALL_FONT);
		label.setForeground(MUTED_TEXT);

		return label;
	}

	/**
	 * Creates consistent spacing around a component.
	 */
	public static Border createPadding(int spacing) {

		return BorderFactory.createEmptyBorder(spacing, spacing, spacing, spacing);
	}

	/**
	 * Applies shared styling to a content card.
	 */
	public static void styleCard(JPanel panel) {

		panel.setBackground(WHITE);
		panel.setOpaque(true);

		panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER_COLOR),
				createPadding(MEDIUM_SPACING)));
	}

	/**
	 * Returns the background color associated with an order status.
	 */
	public static Color getStatusBackground(String status) {

		return switch (status) {
		case "Pending" -> PENDING_BACKGROUND;
		case "Preparing" -> PREPARING_BACKGROUND;
		case "Completed" -> COMPLETED_BACKGROUND;
		case "Cancelled" -> CANCELLED_BACKGROUND;
		case "Refunded" -> REFUNDED_BACKGROUND;
		default -> PALE_TEAL;
		};
	}

	/**
	 * Returns the text color associated with an order status.
	 */
	public static Color getStatusForeground(String status) {

		return switch (status) {
		case "Pending" -> PENDING_TEXT;
		case "Preparing" -> PREPARING_TEXT;
		case "Completed" -> COMPLETED_TEXT;
		case "Cancelled" -> CANCELLED_TEXT;
		case "Refunded" -> REFUNDED_TEXT;
		default -> TEXT_COLOR;
		};
	}
}
