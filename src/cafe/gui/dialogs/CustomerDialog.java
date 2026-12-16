package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import cafe.database.CustomerDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiForm;
import cafe.models.Customer;
import cafe.utils.InputValidator;

/**
 * Provides a shared dialog for registering new customers and editing existing
 * customer information.
 */
public class CustomerDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final CustomerDAO customerDAO = new CustomerDAO();

	private final Customer customer;

	private final boolean editing;

	private final JTextField firstNameField = new JTextField();
	private final JTextField lastNameField = new JTextField();
	private final JTextField emailField = new JTextField();
	private final JTextField phoneField = new JTextField();

	private final JLabel validationMessage = GuiForm.createValidationMessage();

	private final JButton saveButton;

	private final JButton cancelButton = GuiTheme.createSecondaryButton("Cancel");

	private boolean saving;

	private boolean saved;

	/**
	 * Stores validated customer information.
	 */
	public record CustomerData(String firstName, String lastName, String email, String phone) {
	}

	/**
	 * Represents the result of a customer database operation.
	 */
	private enum SaveResult {
		SUCCESS, DUPLICATE_EMAIL, NO_CHANGES, FAILED
	}

	/**
	 * Initializes the registration or editing dialog. A null customer indicates a
	 * new registration.
	 */
	public CustomerDialog(Window owner, Customer customer) {

		super(owner, customer == null ? "Register Customer" : "Edit Customer", ModalityType.APPLICATION_MODAL);

		this.customer = customer;

		editing = customer != null;

		saveButton = GuiTheme.createPrimaryButton(editing ? "Save Changes" : "Register Customer");

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		setResizable(false);

		setContentPane(createContent());

		populateFields();

		configureListeners();

		getRootPane().setDefaultButton(saveButton);

		pack();

		setLocationRelativeTo(owner);
	}

	/**
	 * Creates the dialog layout and form controls.
	 */
	private JPanel createContent() {

		JPanel content = new JPanel(new BorderLayout(0, GuiTheme.LARGE_SPACING));

		content.setBackground(GuiTheme.PALE_TEAL);

		content.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		content.setPreferredSize(new Dimension(560, 470));

		content.add(GuiComponents.createPageHeading(editing ? "Edit Customer" : "Register Customer",
				editing ? "Update the selected customer's information." : "Enter the information for a new customer."),
				BorderLayout.NORTH);

		content.add(createFormCard(), BorderLayout.CENTER);

		content.add(createActionBar(), BorderLayout.SOUTH);

		return content;
	}

	/**
	 * Creates the customer information form.
	 */
	private JPanel createFormCard() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout());

		JPanel form = GuiForm.createForm();

		form.add(GuiForm.createFieldRow(GuiForm.createTextField("First Name", firstNameField, true),
				GuiForm.createTextField("Last Name", lastNameField, true)));

		form.add(GuiForm.createTextField("Email Address", emailField, true));

		form.add(GuiForm.createTextField("Phone Number", phoneField, true));

		form.add(GuiForm.createRequiredFieldsNote());

		card.add(form, BorderLayout.CENTER);

		card.add(validationMessage, BorderLayout.SOUTH);

		return card;
	}

	/**
	 * Creates the dialog action buttons.
	 */
	private JPanel createActionBar() {

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));

		actions.setOpaque(false);

		actions.add(cancelButton);

		actions.add(saveButton);

		return actions;
	}

	/**
	 * Populates the form when editing an existing customer.
	 */
	private void populateFields() {

		if (!editing) {
			return;
		}

		firstNameField.setText(customer.getFirstName());
		lastNameField.setText(customer.getLastName());
		emailField.setText(customer.getEmail());
		phoneField.setText(customer.getPhone());
	}

	/**
	 * Connects the form buttons to their corresponding actions.
	 */
	private void configureListeners() {

		cancelButton.addActionListener(_ -> dispose());

		saveButton.addActionListener(_ -> submitForm());
	}

	/**
	 * Validates customer information using shared validation methods before
	 * beginning the database operation.
	 */
	private void submitForm() {

		if (saving) {
			return;
		}

		String firstName = firstNameField.getText().trim();
		String lastName = lastNameField.getText().trim();
		String email = emailField.getText().trim();
		String phone = phoneField.getText().trim();

		GuiForm.showValidationMessage(validationMessage, null);

		if (!InputValidator.isValidRequiredInput(firstName, 50)) {

			showError("Enter a first name of 1 to 50 characters.", firstNameField);

			return;
		}

		if (!InputValidator.isValidRequiredInput(lastName, 50)) {

			showError("Enter a last name of 1 to 50 characters.", lastNameField);

			return;
		}

		if (!InputValidator.isValidEmail(email)) {

			showError("Enter a valid email address.", emailField);

			return;
		}

		if (!InputValidator.isValidPhone(phone)) {

			showError("Enter a valid phone number with 10 to 15 digits.", phoneField);

			return;
		}

		saveCustomer(new CustomerData(firstName, lastName, email, phone));
	}

	/**
	 * Saves validated customer information in a background worker.
	 */
	private void saveCustomer(CustomerData data) {

		setSaving(true);

		SwingWorker<SaveResult, Void> worker = new SwingWorker<>() {

			@Override
			protected SaveResult doInBackground() throws SQLException {

				return persistCustomer(data);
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

					case DUPLICATE_EMAIL -> showError("A customer with this email already exists.", emailField);

					case NO_CHANGES -> GuiForm.showValidationMessage(validationMessage, "No changes were made.");

					case FAILED ->
						GuiForm.showValidationMessage(validationMessage, "Unable to save customer information.");
					}

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					showSaveError();

				} catch (ExecutionException exception) {

					showSaveError();
				}
			}
		};

		worker.execute();
	}

	/**
	 * Reuses existing DAO methods to register or update customers.
	 */
	private SaveResult persistCustomer(CustomerData data) throws SQLException {

		Integer excludedId = editing ? customer.getCustomerId() : null;

		if (customerDAO.customerExists(data.email(), excludedId)) {

			return SaveResult.DUPLICATE_EMAIL;
		}

		if (!editing) {

			boolean registered = customerDAO.addCustomer(data.firstName(), data.lastName(), data.email(), data.phone());

			return registered ? SaveResult.SUCCESS : SaveResult.FAILED;
		}

		// Identify only the fields that have changed.
		String firstName = InputValidator.getChangedValue(customer.getFirstName(), data.firstName());

		String lastName = InputValidator.getChangedValue(customer.getLastName(), data.lastName());

		String email = InputValidator.getChangedValue(customer.getEmail(), data.email());

		String phone = InputValidator.getChangedValue(customer.getPhone(), data.phone());

		if (firstName == null && lastName == null && email == null && phone == null) {

			return SaveResult.NO_CHANGES;
		}

		boolean updated = customerDAO.updateCustomer(customer.getCustomerId(), firstName, lastName, email, phone, null);

		return updated ? SaveResult.SUCCESS : SaveResult.FAILED;
	}

	/**
	 * Prevents duplicate submissions and closing the dialog while a database
	 * operation is in progress.
	 */
	private void setSaving(boolean saving) {

		this.saving = saving;

		firstNameField.setEnabled(!saving);
		lastNameField.setEnabled(!saving);
		emailField.setEnabled(!saving);
		phoneField.setEnabled(!saving);

		saveButton.setEnabled(!saving);
		cancelButton.setEnabled(!saving);

		saveButton.setText(saving ? "Saving..." : editing ? "Save Changes" : "Register Customer");

		setDefaultCloseOperation(saving ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
	}

	/**
	 * Displays a validation message and focuses the invalid field.
	 */
	private void showError(String message, JTextField field) {

		GuiForm.showValidationMessage(validationMessage, message);

		field.requestFocusInWindow();
	}

	/**
	 * Displays a database error without clearing the form.
	 */
	private void showSaveError() {

		GuiForm.showValidationMessage(validationMessage, "Unable to save customer information. Please try again.");
	}

	/**
	 * Displays the dialog and returns whether customer information was successfully
	 * saved.
	 */
	public static boolean showDialog(Window owner, Customer customer) {

		CustomerDialog dialog = new CustomerDialog(owner, customer);

		dialog.setVisible(true);

		return dialog.saved;
	}
}
