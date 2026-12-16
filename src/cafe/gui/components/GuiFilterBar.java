package cafe.gui.components;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;

import cafe.gui.GuiComponents;
import cafe.gui.GuiIcons;
import cafe.gui.GuiTheme;

/**
 * Provides reusable search fields, filter controls, and filter bar layouts
 * throughout the graphical interface.
 */
public final class GuiFilterBar {

	private static final int CONTROL_HEIGHT = 38;

	private GuiFilterBar() {
	}

	/**
	 * Creates a filter bar with an expandable primary control and optional controls
	 * aligned to the right.
	 */
	public static JPanel createFilterBar(JComponent primaryControl, JComponent... additionalControls) {

		JPanel filters = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		filters.setOpaque(false);

		if (primaryControl != null) {

			filters.add(primaryControl, BorderLayout.CENTER);
		}

		JPanel rightSection = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));

		rightSection.setOpaque(false);

		for (JComponent control : additionalControls) {

			rightSection.add(control);
		}

		if (additionalControls.length > 0) {

			filters.add(rightSection, BorderLayout.EAST);
		}

		return filters;
	}

	/**
	 * Creates a labeled control with consistent spacing.
	 */
	public static JPanel createLabeledControl(String label, JComponent control) {

		JPanel panel = new JPanel(new BorderLayout(0, 6));

		panel.setOpaque(false);

		panel.add(GuiTheme.createMutedLabel(label), BorderLayout.NORTH);

		panel.add(control, BorderLayout.CENTER);

		return panel;
	}

	/**
	 * Configures a search field and places it beneath a descriptive label.
	 */
	public static JPanel createSearchControl(String label, JTextField searchField, String tooltip) {

		searchField.setPreferredSize(new Dimension(240, CONTROL_HEIGHT));

		searchField.setToolTipText(tooltip);

		searchField.getAccessibleContext().setAccessibleName(label);

		return createLabeledControl(label, searchField);
	}

	/**
	 * Creates a labeled dropdown filter with a configurable width.
	 */
	public static JPanel createDropdownControl(String label, JComboBox<?> dropdown, int width) {

		dropdown.setPreferredSize(new Dimension(width, CONTROL_HEIGHT));

		dropdown.getAccessibleContext().setAccessibleName(label);

		return createLabeledControl(label, dropdown);
	}

	/**
	 * Aligns an action button with the filter input controls.
	 */
	public static JPanel createButtonControl(JButton button, int width) {

		button.setPreferredSize(new Dimension(width, CONTROL_HEIGHT));

		return createLabeledControl(" ", button);
	}

	/**
	 * Configures a refresh button with the shared refresh icon.
	 */
	public static JPanel createRefreshControl(JButton refreshButton) {

		GuiComponents.addButtonIcon(refreshButton, GuiIcons.Type.REFRESH);

		refreshButton.setToolTipText("Refresh displayed records");

		return createButtonControl(refreshButton, 145);
	}
}
