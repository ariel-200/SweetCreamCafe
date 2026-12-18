package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import cafe.database.MenuItemDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiForm;
import cafe.logging.ApplicationLogger;
import cafe.models.MenuItem;
import cafe.utils.InputValidator;

/**
 * Provides a shared form for adding and editing cafe menu products.
 */
public class MenuItemDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private static final BigDecimal MAX_PRICE = new BigDecimal("9999.99");

	private final MenuItemDAO menuItemDAO = new MenuItemDAO();

	private final MenuItem item;
	private final boolean editing;

	private final JTextField nameField = new JTextField();
	private final JTextArea descriptionField = new JTextArea(3, 30);
	private final JTextField priceField = new JTextField();

	private final JComboBox<String> categoryField = new JComboBox<>(
			new String[] { "Coffee", "Tea", "Refreshers", "Bakery", "Holiday" });

	private final JComboBox<String> availabilityField = new JComboBox<>(new String[] { "Available", "Unavailable" });

	private final JComboBox<String> statusField = new JComboBox<>(new String[] { "Active", "Inactive" });

	private final JLabel validationMessage = GuiForm.createValidationMessage();

	private final JButton cancelButton = GuiTheme.createSecondaryButton("Cancel");
	private final JButton saveButton;

	private boolean saved;
	private boolean saving;

	/**
	 * Stores form values or, when editing, only the fields that have changed.
	 */
	private record ProductData(String name, String description, String category, BigDecimal price, Boolean available,
			Boolean active) {

		private boolean isEmpty() {

			return name == null && description == null && category == null && price == null && available == null
					&& active == null;
		}
	}

	private enum SaveResult {
		SUCCESS, DUPLICATE_NAME, FAILED
	}

	public MenuItemDialog(Window owner, MenuItem item) {

		super(owner, item == null ? "Add Product" : "Edit Product", ModalityType.APPLICATION_MODAL);

		this.item = item;
		editing = item != null;

		saveButton = GuiTheme.createPrimaryButton(editing ? "Save Changes" : "Add Product");

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		setResizable(false);

		setContentPane(createContent());
		populateFields();

		cancelButton.addActionListener(_ -> dispose());
		saveButton.addActionListener(_ -> submitForm());

		getRootPane().setDefaultButton(saveButton);

		pack();
		setLocationRelativeTo(owner);
	}

	/**
	 * Creates the product form and action bar.
	 */
	private JPanel createContent() {

		JPanel content = new JPanel(new BorderLayout(0, GuiTheme.LARGE_SPACING));

		content.setBackground(GuiTheme.PALE_TEAL);
		content.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		content.add(
				GuiComponents.createPageHeading(editing ? "Edit Product" : "Add Product",
						editing ? "Update the selected menu item." : "Enter information for a new menu item."),
				BorderLayout.NORTH);

		content.add(createFormCard(), BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));

		actions.setOpaque(false);
		actions.add(cancelButton);
		actions.add(saveButton);

		content.add(actions, BorderLayout.SOUTH);

		Dimension size = content.getPreferredSize();

		content.setPreferredSize(new Dimension(Math.max(600, size.width), size.height));

		return content;
	}

	private JPanel createFormCard() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout());

		JPanel form = GuiForm.createForm();

		form.add(GuiForm.createTextField("Product Name", nameField, true));

		descriptionField.setFont(GuiTheme.BODY_FONT);
		descriptionField.getAccessibleContext().setAccessibleName("Description");
		descriptionField.setLineWrap(true);
		descriptionField.setWrapStyleWord(true);

		JScrollPane descriptionScroll = new JScrollPane(descriptionField);

		descriptionScroll.setPreferredSize(new Dimension(300, 80));

		form.add(GuiForm.createField("Description", descriptionScroll, true));

		form.add(GuiForm.createFieldRow(GuiForm.createDropdown("Category", categoryField, true),
				GuiForm.createTextField("Base Price ($)", priceField, true)));

		if (editing) {

			form.add(GuiForm.createFieldRow(GuiForm.createDropdown("Availability", availabilityField, true),
					GuiForm.createDropdown("Status", statusField, true)));

		} else {

			JLabel note = GuiTheme.createMutedLabel("New products are active and available by default.");

			note.setAlignmentX(LEFT_ALIGNMENT);

			form.add(note);
			form.add(Box.createVerticalStrut(6));
		}

		form.add(GuiForm.createRequiredFieldsNote());

		card.add(form, BorderLayout.CENTER);
		card.add(validationMessage, BorderLayout.SOUTH);

		return card;
	}

	/**
	 * Loads the original product information when editing.
	 */
	private void populateFields() {

		if (!editing) {
			return;
		}

		nameField.setText(item.getName());
		descriptionField.setText(item.getDescription());
		categoryField.setSelectedItem(item.getCategory());
		priceField.setText(item.getBasePrice().toPlainString());

		availabilityField.setSelectedItem(item.isAvailable() ? "Available" : "Unavailable");

		statusField.setSelectedItem(item.isActive() ? "Active" : "Inactive");
	}

	/**
	 * Validates the form before confirming the database operation.
	 */
	private void submitForm() {

		if (saving) {
			return;
		}

		GuiForm.showValidationMessage(validationMessage, null);

		String name = nameField.getText().trim();
		String description = descriptionField.getText().trim();

		if (!InputValidator.isValidRequiredInput(name, 100)) {

			showError("Enter a product name of 1 to 100 characters.", nameField);
			return;
		}

		if (!InputValidator.isValidRequiredInput(description, 255)) {

			showError("Enter a description of 1 to 255 characters.", descriptionField);
			return;
		}

		BigDecimal price;

		try {

			price = parsePrice(priceField.getText().trim());

		} catch (IllegalArgumentException exception) {

			showError(exception.getMessage(), priceField);
			return;
		}

		ProductData data = new ProductData(name, description, (String) categoryField.getSelectedItem(), price,
				"Available".equals(availabilityField.getSelectedItem()),
				"Active".equals(statusField.getSelectedItem()));

		ProductData changes = editing ? getChanges(data) : data;

		if (changes.isEmpty()) {

			GuiForm.showValidationMessage(validationMessage, "No changes were made.");
			return;
		}

		String message = editing ? "Save changes to " + name + "?" : "Add " + name + " to the menu?";

		if (editing && changes.category() != null) {
			message += "\nChanging the category will reset the product's customization options and default recipe.";
		}

		int confirmation = JOptionPane.showConfirmDialog(this, message, "Confirm Save", JOptionPane.YES_NO_OPTION,
				JOptionPane.QUESTION_MESSAGE);

		if (confirmation == JOptionPane.YES_OPTION) {

			saveProduct(data, changes);
		}
	}

	/**
	 * Validates the supported monetary range and decimal precision.
	 */
	private static BigDecimal parsePrice(String input) {

		String message = "Enter a price from 0.00 to 9999.99 with up to two decimal places.";

		if (!input.matches("(?:[0-9]+(?:\\.[0-9]{1,2})?|\\.[0-9]{1,2})")) {

			throw new IllegalArgumentException(message);
		}

		BigDecimal price = new BigDecimal(input);

		if (price.compareTo(MAX_PRICE) > 0) {

			throw new IllegalArgumentException(message);
		}

		return price.setScale(2);
	}

	private ProductData getChanges(ProductData data) {

		return new ProductData(InputValidator.getChangedValue(item.getName(), data.name()),
				InputValidator.getChangedValue(item.getDescription(), data.description()),
				InputValidator.getChangedValue(item.getCategory(), data.category()),
				InputValidator.getChangedValue(item.getBasePrice(), data.price()),
				InputValidator.getChangedValue(item.isAvailable(), data.available()),
				InputValidator.getChangedValue(item.isActive(), data.active()));
	}

	/**
	 * Saves validated product information without blocking the graphical interface.
	 */
	private void saveProduct(ProductData data, ProductData changes) {

		setSaving(true);

		SwingWorker<SaveResult, Void> worker = new SwingWorker<>() {

			@Override
			protected SaveResult doInBackground() throws SQLException {

				Integer excludedId = editing ? item.getMenuItemId() : null;

				if (menuItemDAO.menuItemExists(data.name(), excludedId)) {

					return SaveResult.DUPLICATE_NAME;
				}

				boolean success;

				if (editing) {

					success = menuItemDAO.updateMenuItem(item.getMenuItemId(), changes.name(), changes.description(),
							changes.category(), changes.price(), changes.available(), changes.active());

				} else {

					success = menuItemDAO.addMenuItem(data.name(), data.description(), data.category(), data.price());
				}

				return success ? SaveResult.SUCCESS : SaveResult.FAILED;
			}

			@Override
			protected void done() {

				setSaving(false);

				try {

					switch (get()) {

					case SUCCESS -> {
						saved = true;
						dispose();
					}

					case DUPLICATE_NAME -> showError("A product with this name already exists.", nameField);

					case FAILED ->
						GuiForm.showValidationMessage(validationMessage, "Unable to save product information.");
					}

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					showSaveError();

				} catch (ExecutionException exception) {

					ApplicationLogger.severe("Unable to save menu item: " + exception.getCause());

					showSaveError();
				}
			}
		};

		worker.execute();
	}

	private void setSaving(boolean saving) {

		this.saving = saving;

		nameField.setEnabled(!saving);
		descriptionField.setEnabled(!saving);
		categoryField.setEnabled(!saving);
		priceField.setEnabled(!saving);
		availabilityField.setEnabled(!saving);
		statusField.setEnabled(!saving);
		cancelButton.setEnabled(!saving);
		saveButton.setEnabled(!saving);

		saveButton.setText(saving ? "Saving..." : editing ? "Save Changes" : "Add Product");

		setDefaultCloseOperation(saving ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
	}

	private void showError(String message, JComponent field) {

		GuiForm.showValidationMessage(validationMessage, message);
		field.requestFocusInWindow();
	}

	private void showSaveError() {

		GuiForm.showValidationMessage(validationMessage, "Unable to save product information. Please try again.");
	}

	public static boolean showDialog(Window owner, MenuItem item) {

		MenuItemDialog dialog = new MenuItemDialog(owner, item);

		dialog.setVisible(true);

		return dialog.saved;
	}
}
