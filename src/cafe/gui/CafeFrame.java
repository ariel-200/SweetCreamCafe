package cafe.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import cafe.utils.CafeLogo;

/**
 * Provides the main graphical application window for Sweet Cream Café. Manages
 * application branding, screen navigation, and interface controls.
 */
public class CafeFrame extends JFrame {

	private static final long serialVersionUID = 1L;

	private static final int WINDOW_WIDTH = 1200;
	private static final int WINDOW_HEIGHT = 800;

	// Shared screen navigation.
	private final CardLayout screenLayout = new CardLayout();
	private final JPanel screenContainer = new JPanel(screenLayout);

	// Notifies the application when the graphical interface closes.
	private final Consumer<Boolean> closeHandler;

	private boolean closing;

	/**
	 * Creates the graphical application window. The close handler receives true
	 * when switching to the console and false when exiting the application.
	 */
	public CafeFrame(Consumer<Boolean> closeHandler) {

		super("Sweet Cream Café - Order Management System");

		this.closeHandler = closeHandler;

		configureWindow();
		initializeLayout();
	}

	/**
	 * Configures the main window properties and close behavior.
	 */
	private void configureWindow() {

		setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

		setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
		setMinimumSize(new Dimension(900, 650));

		setLocationRelativeTo(null);

		setIconImage(createWindowIcon());

		// Handle the window close button consistently with Exit.
		addWindowListener(new WindowAdapter() {

			@Override
			public void windowClosing(WindowEvent event) {

				requestClose(false);
			}
		});
	}

	/**
	 * Builds the shared application layout.
	 */
	private void initializeLayout() {

		JPanel root = new JPanel(new BorderLayout());

		root.setBackground(GuiTheme.PALE_TEAL);

		root.add(createHeader(), BorderLayout.NORTH);
		root.add(screenContainer, BorderLayout.CENTER);
		root.add(createFooter(), BorderLayout.SOUTH);

		screenContainer.setBackground(GuiTheme.PALE_TEAL);

		// Register the initial graphical screen.
		addScreen("welcome", createWelcomePanel());
		showScreen("welcome");

		setContentPane(root);
	}

	/**
	 * Creates the branded application header.
	 */
	private JPanel createHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		header.setBackground(GuiTheme.DEEP_TEAL);

		header.setBorder(
				BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 4, 0, GuiTheme.PRIMARY_TEAL),
						GuiTheme.createPadding(GuiTheme.MEDIUM_SPACING)));

		JLabel logo = new JLabel(CafeLogo.createIcon(64, GuiTheme.WHITE, GuiTheme.SOFT_MINT));

		header.add(logo, BorderLayout.WEST);

		JPanel branding = new JPanel();

		branding.setLayout(new BoxLayout(branding, BoxLayout.Y_AXIS));

		branding.setOpaque(false);

		JLabel brandName = new JLabel("Sweet Cream Café");

		brandName.setFont(GuiTheme.BRAND_FONT);
		brandName.setForeground(GuiTheme.WHITE);

		JLabel subtitle = new JLabel("Order Management System");

		subtitle.setFont(GuiTheme.BODY_FONT);
		subtitle.setForeground(GuiTheme.SOFT_MINT);

		branding.add(Box.createVerticalGlue());
		branding.add(brandName);
		branding.add(Box.createVerticalStrut(4));
		branding.add(subtitle);
		branding.add(Box.createVerticalGlue());

		header.add(branding, BorderLayout.CENTER);

		return header;
	}

	/**
	 * Creates the temporary welcome screen. This screen will be replaced by the
	 * application dashboard.
	 */
	private JPanel createWelcomePanel() {

		JPanel welcomePanel = new JPanel(new GridBagLayout());

		welcomePanel.setBackground(GuiTheme.PALE_TEAL);
		welcomePanel.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		JPanel welcomeCard = new JPanel();

		welcomeCard.setLayout(new BoxLayout(welcomeCard, BoxLayout.Y_AXIS));

		GuiTheme.styleCard(welcomeCard);

		JLabel logo = new JLabel(CafeLogo.createIcon(110, GuiTheme.DEEP_TEAL, GuiTheme.PRIMARY_TEAL));

		JLabel title = GuiTheme.createTitle("Welcome to Sweet Cream Café!");

		JLabel description = new JLabel("Manage your café operations in one place.");

		description.setFont(GuiTheme.BODY_FONT);
		description.setForeground(GuiTheme.MUTED_TEXT);

		JLabel status = GuiTheme.createMutedLabel("Graphical interface foundation");

		// Center the welcome content within the card.
		logo.setAlignmentX(CENTER_ALIGNMENT);
		title.setAlignmentX(CENTER_ALIGNMENT);
		description.setAlignmentX(CENTER_ALIGNMENT);
		status.setAlignmentX(CENTER_ALIGNMENT);

		welcomeCard.add(Box.createVerticalStrut(GuiTheme.LARGE_SPACING));

		welcomeCard.add(logo);

		welcomeCard.add(Box.createVerticalStrut(GuiTheme.MEDIUM_SPACING));

		welcomeCard.add(title);

		welcomeCard.add(Box.createVerticalStrut(GuiTheme.SMALL_SPACING));

		welcomeCard.add(description);

		welcomeCard.add(Box.createVerticalStrut(GuiTheme.LARGE_SPACING));

		welcomeCard.add(status);

		welcomeCard.add(Box.createVerticalStrut(GuiTheme.LARGE_SPACING));

		welcomePanel.add(welcomeCard);

		return welcomePanel;
	}

	/**
	 * Creates the shared footer and interface controls.
	 */
	private JPanel createFooter() {

		JPanel footer = new JPanel(new BorderLayout());

		footer.setBackground(GuiTheme.WHITE);

		footer.setBorder(
				BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, GuiTheme.BORDER_COLOR),
						GuiTheme.createPadding(GuiTheme.SMALL_SPACING)));

		JLabel interfaceLabel = GuiTheme.createMutedLabel("Graphical Interface");

		footer.add(interfaceLabel, BorderLayout.WEST);

		JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));

		controls.setOpaque(false);

		JButton switchButton = GuiTheme.createSecondaryButton("Switch to Console");

		JButton exitButton = GuiTheme.createDangerButton("Exit Application");

		switchButton.addActionListener(_ -> requestClose(true));

		exitButton.addActionListener(_ -> requestClose(false));

		controls.add(switchButton);
		controls.add(exitButton);

		footer.add(controls, BorderLayout.EAST);

		return footer;
	}

	/**
	 * Registers a screen with the shared card layout.
	 */
	private void addScreen(String name, JPanel panel) {

		screenContainer.add(panel, name);
	}

	/**
	 * Displays the requested application screen.
	 */
	private void showScreen(String name) {

		screenLayout.show(screenContainer, name);
	}

	/**
	 * Creates the window icon using the shared café logo.
	 */
	private BufferedImage createWindowIcon() {

		int size = 64;

		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);

		Graphics2D graphics = image.createGraphics();

		try {

			CafeLogo.draw(graphics, 0, 0, size, GuiTheme.DEEP_TEAL, GuiTheme.PRIMARY_TEAL);

		} finally {

			graphics.dispose();
		}

		return image;
	}

	/**
	 * Confirms interface switching or application shutdown before closing the
	 * graphical window.
	 */
	private void requestClose(boolean switchToConsole) {

		if (closing) {
			return;
		}

		String title = switchToConsole ? "Switch Interface" : "Exit Application";

		String message = switchToConsole ? "Would you like to switch to the console interface?"
				: "Are you sure you want to exit Sweet Cream Café?";

		int selection = JOptionPane.showConfirmDialog(this, message, title, JOptionPane.YES_NO_OPTION,
				JOptionPane.QUESTION_MESSAGE);

		if (selection != JOptionPane.YES_OPTION) {
			return;
		}

		closing = true;

		dispose();

		closeHandler.accept(switchToConsole);
	}
}
