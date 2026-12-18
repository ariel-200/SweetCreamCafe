package cafe.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import cafe.gui.panels.ActiveOrdersPanel;
import cafe.gui.panels.CreateOrderPanel;
import cafe.gui.panels.CustomerManagementPanel;
import cafe.gui.panels.DashboardPanel;
import cafe.gui.panels.MenuManagementPanel;
import cafe.gui.panels.OrderHistoryPanel;
import cafe.gui.panels.ReportsPanel;
import cafe.utils.CafeLogo;

/**
 * Provides the main graphical application window. Manages application branding,
 * screen navigation, and switching between application interfaces.
 */
public class CafeFrame extends JFrame {

	private static final long serialVersionUID = 1L;

	// Application window dimensions.
	private static final int WINDOW_WIDTH = 1200;
	private static final int WINDOW_HEIGHT = 800;
	private static final int SIDEBAR_WIDTH = 220;
	private static final int COLLAPSED_SIDEBAR_WIDTH = 64;

	// Screen navigation components.
	private final CardLayout screenLayout = new CardLayout();

	private final JPanel screenContainer = new JPanel(screenLayout);

	private final JPanel sidebar = new JPanel();

	// Collapsible sidebar controls.
	private final JLabel workspaceLabel = new JLabel("WORKSPACE");

	private final JButton sidebarToggleButton = new JButton();

	private boolean sidebarCollapsed;

	private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();

	// Application dashboard.
	private final DashboardPanel dashboardPanel = new DashboardPanel(this::showScreen);

	// Application lifecycle controls.
	private final Consumer<Boolean> closeHandler;

	private boolean closing;

	/**
	 * Creates the main graphical application window.
	 */
	public CafeFrame(Consumer<Boolean> closeHandler) {

		super("Sweet Cream Café - Order Management System");

		this.closeHandler = closeHandler;

		configureWindow();
		initializeLayout();
	}

	/**
	 * Configures the application window and closing behavior.
	 */
	private void configureWindow() {

		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

		setSize(WINDOW_WIDTH, WINDOW_HEIGHT);

		setMinimumSize(new Dimension(900, 650));

		setLocationRelativeTo(null);

		setIconImage(createWindowIcon());

		addWindowListener(new WindowAdapter() {

			@Override
			public void windowClosing(WindowEvent event) {

				requestClose(false);
			}
		});
	}

	/**
	 * Initializes the permanent application layout.
	 */
	private void initializeLayout() {

		JPanel root = new JPanel(new BorderLayout());

		root.setBackground(GuiTheme.PALE_TEAL);

		// Create the permanent application header.
		root.add(createHeader(), BorderLayout.NORTH);

		// Configure the workspace containing navigation and screens.
		JPanel workspace = new JPanel(new BorderLayout());

		workspace.setBackground(GuiTheme.PALE_TEAL);

		configureSidebar();

		screenContainer.setBackground(GuiTheme.PALE_TEAL);

		registerScreens();

		workspace.add(sidebar, BorderLayout.WEST);

		workspace.add(screenContainer, BorderLayout.CENTER);

		root.add(workspace, BorderLayout.CENTER);

		// Create the permanent application footer.
		root.add(createFooter(), BorderLayout.SOUTH);

		setContentPane(root);

		// Open the dashboard when the graphical interface starts.
		showScreen("dashboard");
	}

	/**
	 * Creates the branded application header.
	 */
	private JPanel createHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		header.setBackground(GuiTheme.DEEP_TEAL);

		header.setBorder(
				BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 6, 0, GuiTheme.PRIMARY_TEAL),
						GuiTheme.createPadding(GuiTheme.MEDIUM_SPACING)));

		// Display the reusable café logo.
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
	 * Configures the permanent sidebar navigation and its expand/collapse control.
	 */
	private void configureSidebar() {

		sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

		sidebar.setBackground(GuiTheme.SIDEBAR_TEAL);

		sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));

		sidebar.setBorder(BorderFactory.createEmptyBorder(24, 8, 24, 8));

		// Sidebar heading and toggle control.
		JPanel sidebarHeader = new JPanel(new BorderLayout());

		sidebarHeader.setOpaque(false);

		sidebarHeader.setAlignmentX(LEFT_ALIGNMENT);

		sidebarHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

		workspaceLabel.setFont(GuiTheme.SMALL_FONT);

		workspaceLabel.setForeground(GuiTheme.SOFT_MINT);

		workspaceLabel.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));

		sidebarHeader.add(workspaceLabel, BorderLayout.CENTER);

		// Configure the sidebar toggle button.
		sidebarToggleButton.setIcon(GuiIcons.createIcon(GuiIcons.Type.COLLAPSE_SIDEBAR, 20, GuiTheme.WHITE));

		sidebarToggleButton.setPreferredSize(new Dimension(32, 32));

		sidebarToggleButton.setOpaque(false);

		sidebarToggleButton.setContentAreaFilled(false);

		sidebarToggleButton.setFocusPainted(false);

		sidebarToggleButton.setBorderPainted(false);

		sidebarToggleButton.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

		sidebarToggleButton.setHorizontalAlignment(SwingConstants.CENTER);

		sidebarToggleButton.setToolTipText("Collapse sidebar");

		sidebarToggleButton.getAccessibleContext().setAccessibleName("Collapse sidebar");

		sidebarToggleButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));

		// Toggle between expanded and collapsed sidebar modes.
		sidebarToggleButton.addActionListener(_ -> toggleSidebar());

		sidebarHeader.add(sidebarToggleButton, BorderLayout.EAST);

		sidebar.add(sidebarHeader);

		sidebar.add(Box.createVerticalStrut(GuiTheme.MEDIUM_SPACING));
	}

	/**
	 * Expands or collapses the sidebar while preserving the selected screen and
	 * navigation functionality.
	 */
	private void toggleSidebar() {

		sidebarCollapsed = !sidebarCollapsed;

		// Adjust the available workspace.
		int sidebarWidth = sidebarCollapsed ? COLLAPSED_SIDEBAR_WIDTH : SIDEBAR_WIDTH;

		sidebar.setPreferredSize(new Dimension(sidebarWidth, 0));

		workspaceLabel.setVisible(!sidebarCollapsed);

		// Update the toggle icon and description.
		GuiIcons.Type toggleIcon = sidebarCollapsed ? GuiIcons.Type.EXPAND_SIDEBAR : GuiIcons.Type.COLLAPSE_SIDEBAR;

		String toggleDescription = sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar";

		sidebarToggleButton.setIcon(GuiIcons.createIcon(toggleIcon, 20, GuiTheme.WHITE));

		sidebarToggleButton.setToolTipText(toggleDescription);

		sidebarToggleButton.getAccessibleContext().setAccessibleName(toggleDescription);

		// Update navigation button labels and alignment.
		for (JButton button : navigationButtons.values()) {

			String title = (String) button.getClientProperty("navigationTitle");

			button.setText(sidebarCollapsed ? "" : title);

			button.setHorizontalAlignment(sidebarCollapsed ? SwingConstants.CENTER : SwingConstants.LEFT);

			button.setIconTextGap(sidebarCollapsed ? 0 : 10);

			if (sidebarCollapsed) {

				button.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));

			} else {

				button.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 12));
			}
		}

		// Refresh the layout without recreating any screens.
		sidebar.revalidate();

		sidebar.repaint();

		getContentPane().revalidate();

		getContentPane().repaint();
	}

	/**
	 * Registers all graphical application screens. Each screen receives a
	 * corresponding sidebar button and icon.
	 */
	private void registerScreens() {

		registerScreen("dashboard", "Dashboard", GuiIcons.Type.DASHBOARD, dashboardPanel);

		registerScreen("createOrder", "Create Order", GuiIcons.Type.CREATE_ORDER, new CreateOrderPanel());

		registerScreen("activeOrders", "Active Orders", GuiIcons.Type.ACTIVE_ORDERS, new ActiveOrdersPanel());

		registerScreen("orderHistory", "Order History", GuiIcons.Type.ORDER_HISTORY, new OrderHistoryPanel());

		registerScreen("menu", "Menu Management", GuiIcons.Type.MENU, new MenuManagementPanel());

		registerScreen("customers", "Customers", GuiIcons.Type.CUSTOMERS, new CustomerManagementPanel());

		registerScreen("reports", "Reports", GuiIcons.Type.REPORTS, new ReportsPanel());

		sidebar.add(Box.createVerticalGlue());
	}

	/**
	 * Registers a screen and creates its navigation button. Preserves navigation
	 * labels for collapsed sidebar mode.
	 */
	private void registerScreen(String screenName, String buttonTitle, GuiIcons.Type iconType, JPanel panel) {

		screenContainer.add(panel, screenName);

		JButton button = GuiComponents.createNavigationButton(buttonTitle, iconType, () -> showScreen(screenName));

		// Preserve the original navigation label.
		button.putClientProperty("navigationTitle", buttonTitle);

		// Keep navigation identifiable when labels are hidden.
		button.setToolTipText(buttonTitle);

		button.getAccessibleContext().setAccessibleName(buttonTitle);

		navigationButtons.put(screenName, button);

		sidebar.add(button);

		sidebar.add(Box.createVerticalStrut(4));
	}

	/**
	 * Displays the selected application screen and updates the sidebar to indicate
	 * the current location.
	 */
	private void showScreen(String screenName) {

		// Prevent navigation to an unregistered screen.
		if (!navigationButtons.containsKey(screenName)) {
			return;
		}

		screenLayout.show(screenContainer, screenName);

		// Highlight only the currently selected screen.
		navigationButtons.forEach((name, button) ->

		GuiComponents.setNavigationSelected(button, name.equals(screenName)));

		// Retrieve current database information whenever
		// the employee opens the dashboard.
		if ("dashboard".equals(screenName)) {

			dashboardPanel.refreshStatistics();
		}
	}

	/**
	 * Creates the permanent application footer with interface switching and exit
	 * controls.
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

		GuiComponents.addButtonIcon(switchButton, GuiIcons.Type.CONSOLE);

		switchButton.addActionListener(_ -> requestClose(true));

		JButton exitButton = GuiTheme.createDangerButton("Exit Application");

		GuiComponents.addButtonIcon(exitButton, GuiIcons.Type.EXIT);

		exitButton.addActionListener(_ -> requestClose(false));

		controls.add(switchButton);

		controls.add(exitButton);

		footer.add(controls, BorderLayout.EAST);

		return footer;
	}

	/**
	 * Creates the application window icon using the café logo.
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
	 * Confirms interface switching or application exit. Returns control to the main
	 * application lifecycle.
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
