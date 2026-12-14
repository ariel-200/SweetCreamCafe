package cafe.gui.panels;

import java.awt.BorderLayout;

import javax.swing.JPanel;

import cafe.gui.GuiComponents;

/**
 * Provides the graphical interface for creating customer orders, customizing
 * products, and processing payments.
 */
public class CreateOrderPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public CreateOrderPanel() {

		setLayout(new BorderLayout());

		add(GuiComponents.createPlaceholderPanel("Create New Order", "Build a customer order and process payment."),
				BorderLayout.CENTER);
	}
}
