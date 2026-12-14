package cafe.gui.panels;

import java.awt.BorderLayout;

import javax.swing.JPanel;

import cafe.gui.GuiComponents;

/**
 * Provides the graphical interface for registering customers and managing
 * existing customer information.
 */
public class CustomerManagementPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public CustomerManagementPanel() {

		setLayout(new BorderLayout());

		add(GuiComponents.createPlaceholderPanel("Customer Management",
				"Register customers and manage their information."), BorderLayout.CENTER);
	}
}
