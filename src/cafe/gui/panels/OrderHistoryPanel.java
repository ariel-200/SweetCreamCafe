package cafe.gui.panels;

import java.awt.BorderLayout;

import javax.swing.JPanel;

import cafe.gui.GuiComponents;

/**
 * Provides the graphical interface for reviewing previous orders, processing
 * refunds, and retrieving customer receipts.
 */
public class OrderHistoryPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public OrderHistoryPanel() {

		setLayout(new BorderLayout());

		add(GuiComponents.createPlaceholderPanel("Order History", "Review previous purchases, refunds, and receipts."),
				BorderLayout.CENTER);
	}
}
