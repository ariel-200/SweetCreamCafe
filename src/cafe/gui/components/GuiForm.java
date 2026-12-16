package cafe.gui.components;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import cafe.gui.GuiTheme;

/**
 * Provides reusable form controls and consistent input styling throughout the
 * graphical interface.
 */
public final class GuiForm {

	private static final int FIELD_HEIGHT = 38;

	private GuiForm() {
	}

	/**
	 * Creates a vertically arranged form.
	 */
	public static JPanel createForm() {

		JPanel form = new JPanel();

		form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

		form.setOpaque(false);

		return form;
	}

	/**
	 * Creates a labeled form field with an optional required indicator.
	 */
	public static JPanel createField(String label, JComponent control, boolean required) {

		JPanel field = new JPanel(new BorderLayout(0, 6));

		field.setOpaque(false);

		field.setAlignmentX(JComponent.LEFT_ALIGNMENT);

		field.setBorder(BorderFactory.createEmptyBorder(0, 0, GuiTheme.MEDIUM_SPACING, 0));

		JLabel fieldLabel = new JLabel(label + (required ? " *" : ""));

		fieldLabel.setFont(GuiTheme.BOLD_FONT);

		fieldLabel.setForeground(GuiTheme.TEXT_COLOR);

		fieldLabel.setLabelFor(control);

		control.getAccessibleContext().setAccessibleName(label);

		field.add(fieldLabel, BorderLayout.NORTH);

		field.add(control, BorderLayout.CENTER);

		field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));

		return field;
	}

	/**
	 * Creates a labeled text input.
	 */
	public static JPanel createTextField(String label, JTextField textField, boolean required) {

		textField.setFont(GuiTheme.BODY_FONT);

		textField.setPreferredSize(new Dimension(280, FIELD_HEIGHT));

		return createField(label, textField, required);
	}

	/**
	 * Creates a labeled dropdown input.
	 */
	public static JPanel createDropdown(String label, JComboBox<?> dropdown, boolean required) {

		dropdown.setFont(GuiTheme.BODY_FONT);

		dropdown.setPreferredSize(new Dimension(280, FIELD_HEIGHT));

		return createField(label, dropdown, required);
	}

	/**
	 * Creates a labeled numeric input.
	 */
	public static JPanel createNumericField(String label, JSpinner spinner, boolean required) {

		spinner.setFont(GuiTheme.BODY_FONT);

		spinner.setPreferredSize(new Dimension(280, FIELD_HEIGHT));

		return createField(label, spinner, required);
	}

	/**
	 * Creates a consistently styled checkbox control.
	 */
	public static JCheckBox createCheckbox(String label, boolean selected) {

		JCheckBox checkbox = new JCheckBox(label, selected);

		checkbox.setFont(GuiTheme.BODY_FONT);

		checkbox.setForeground(GuiTheme.TEXT_COLOR);

		checkbox.setOpaque(false);

		checkbox.setAlignmentX(JComponent.LEFT_ALIGNMENT);

		checkbox.setBorder(BorderFactory.createEmptyBorder(0, 0, GuiTheme.MEDIUM_SPACING, 0));

		return checkbox;
	}

	/**
	 * Places two form fields side by side.
	 */
	public static JPanel createFieldRow(JComponent leftField, JComponent rightField) {

		JPanel row = new JPanel(new java.awt.GridLayout(1, 2, GuiTheme.MEDIUM_SPACING, 0));

		row.setOpaque(false);

		row.setAlignmentX(JComponent.LEFT_ALIGNMENT);

		row.add(leftField);

		row.add(rightField);

		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));

		return row;
	}

	/**
	 * Creates a note explaining required field indicators.
	 */
	public static JLabel createRequiredFieldsNote() {

		JLabel note = GuiTheme.createMutedLabel("* Indicates a required field");

		note.setAlignmentX(JComponent.LEFT_ALIGNMENT);

		return note;
	}

	/**
	 * Creates an inline validation message.
	 */
	public static JLabel createValidationMessage() {

		JLabel message = new JLabel(" ");

		message.setFont(GuiTheme.SMALL_FONT);

		message.setForeground(GuiTheme.DANGER);

		message.setAlignmentX(JComponent.LEFT_ALIGNMENT);

		return message;
	}

	/**
	 * Displays a validation message without closing the form.
	 */
	public static void showValidationMessage(JLabel messageLabel, String message) {

		messageLabel.setText(message == null || message.isBlank() ? " " : message);
	}
}
