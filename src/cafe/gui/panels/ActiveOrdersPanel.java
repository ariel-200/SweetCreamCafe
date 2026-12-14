package cafe.gui.panels;

import java.awt.BorderLayout;

import javax.swing.JPanel;

import cafe.gui.GuiComponents;

/**
 * Provides the graphical interface for reviewing active orders, updating order
 * statuses, and processing cancellations.
 */
public class ActiveOrdersPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public ActiveOrdersPanel() {

		setLayout(new BorderLayout());

		add(GuiComponents.createPlaceholderPanel("Active Orders", "Manage orders awaiting fulfillment."),
				BorderLayout.CENTER);
	}
}
