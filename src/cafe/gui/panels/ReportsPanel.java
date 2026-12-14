package cafe.gui.panels;

import java.awt.BorderLayout;

import javax.swing.JPanel;

import cafe.gui.GuiComponents;

/**
 * Provides the graphical interface for reviewing business performance and
 * generating printable reports.
 */
public class ReportsPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public ReportsPanel() {

		setLayout(new BorderLayout());

		add(GuiComponents.createPlaceholderPanel("Reports", "Review business performance and generate reports."),
				BorderLayout.CENTER);
	}
}
