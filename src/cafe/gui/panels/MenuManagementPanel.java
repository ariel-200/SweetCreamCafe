package cafe.gui.panels;

import java.awt.BorderLayout;

import javax.swing.JPanel;

import cafe.gui.GuiComponents;

/**
 * Provides the graphical interface for managing menu products, pricing, and
 * availability.
 */
public class MenuManagementPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public MenuManagementPanel() {

		setLayout(new BorderLayout());

		add(GuiComponents.createPlaceholderPanel("Menu Management", "Manage products, pricing, and availability."),
				BorderLayout.CENTER);
	}
}
