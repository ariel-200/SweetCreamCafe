package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import cafe.gui.GuiTheme;
import cafe.gui.components.GuiForm;
import cafe.models.CustomizationOption;
import cafe.models.OrderItem;
import cafe.models.SelectedCustomization;
import cafe.services.CustomizationService;

/**
 * Configures a product before adding it to the cart or editing an existing
 * order line. Changes are made to independent drafts until confirmed.
 */
public class ProductCustomizationDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final CustomizationService service = new CustomizationService();

	private final List<OrderItem> drafts = new ArrayList<>();

	private List<OrderItem> result = List.of();

	private final JSpinner quantity;

	private final JCheckBox individual = GuiForm.createCheckbox("Customize each drink individually", false);

	private final JComboBox<String> drinkSelector = new JComboBox<>();

	private final JPanel options = GuiForm.createForm();

	private final JLabel price = GuiTheme.createHeading("");
	private final JLabel basePrice = new JLabel();
	private final JLabel extrasPrice = new JLabel();
	private final JLabel unitPrice = new JLabel();

	private final JTextArea recipe = new JTextArea();

	private final JLabel recipeHeading = GuiTheme.createHeading("Current Recipe");

	private final boolean customizable;

	private boolean updating;

	/**
	 * Represents a selectable customization option.
	 */
	private record Choice(SelectedCustomization option, String label) {

		@Override
		public String toString() {

			return label;
		}
	}

	/**
	 * Displays the modal customization dialog and returns confirmed items.
	 */
	public static List<OrderItem> showDialog(Component parent, OrderItem item, boolean editing, Icon image) {

		ProductCustomizationDialog dialog = new ProductCustomizationDialog(parent, item, editing, image);

		dialog.setVisible(true);

		return dialog.result;
	}

	private ProductCustomizationDialog(Component parent, OrderItem item, boolean editing, Icon image) {

		super(SwingUtilities.getWindowAncestor(parent),
				editing ? "Edit Product" : item.getCustomizations().isEmpty() ? "Add Product" : "Customize Product",
				ModalityType.APPLICATION_MODAL);

		customizable = !item.getCustomizations().isEmpty();

		drafts.add(copyItem(item, item.getQuantity()));

		quantity = new JSpinner(new SpinnerNumberModel(item.getQuantity(), 1, 99, 1));

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		JPanel content = new JPanel(new BorderLayout(16, 16));

		content.setBackground(GuiTheme.PALE_TEAL);

		content.setBorder(GuiTheme.createPadding(24));

		JPanel heading = GuiForm.createForm();

		heading.add(
				GuiTheme.createTitle(editing ? "Edit Product" : customizable ? "Customize Product" : "Add Product"));

		heading.add(Box.createVerticalStrut(5));

		heading.add(GuiTheme.createMutedLabel(item.getMenuItem().getName()));

		content.add(heading, BorderLayout.NORTH);

		// Customization controls.

		JPanel controls = new JPanel(new BorderLayout(0, 12));

		GuiTheme.styleCard(controls);

		JPanel top = GuiForm.createForm();

		top.add(GuiForm.createNumericField("Quantity", quantity, false));

		if (customizable) {

			top.add(individual);

			top.add(GuiForm.createDropdown("Drink to customize", drinkSelector, false));
		}

		controls.add(top, BorderLayout.NORTH);

		JScrollPane scroll = new JScrollPane(options);

		scroll.setBorder(BorderFactory.createEmptyBorder());

		scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

		scroll.getViewport().setBackground(GuiTheme.WHITE);

		scroll.getVerticalScrollBar().setUnitIncrement(16);

		controls.add(scroll, BorderLayout.CENTER);

		if (customizable) {

			JButton reset = GuiTheme.createSecondaryButton("Reset to Default Recipe");

			reset.addActionListener(_ -> {

				service.resetCustomizations(currentItem());

				rebuildOptions();
			});

			controls.add(reset, BorderLayout.SOUTH);
		}

		content.add(controls, BorderLayout.CENTER);

		content.add(createSummary(item, image), BorderLayout.EAST);

		// Dialog actions.

		JButton cancel = GuiTheme.createSecondaryButton("Cancel");

		cancel.addActionListener(_ -> dispose());

		JButton confirm = GuiTheme.createPrimaryButton(editing ? "Save Changes" : "Add to Order");

		confirm.addActionListener(_ -> confirmSelection());

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

		actions.setOpaque(false);

		actions.add(cancel);
		actions.add(confirm);

		content.add(actions, BorderLayout.SOUTH);

		// Connect customization controls.

		quantity.addChangeListener(_ -> changeQuantity());

		individual.addActionListener(_ -> changeMode());

		drinkSelector.addActionListener(_ -> {

			if (!updating) {

				rebuildOptions();
			}
		});

		synchronizeSelector(0);
		rebuildOptions();

		setContentPane(content);

		if (customizable) {
			setSize(860, 760);
			setMinimumSize(new Dimension(740, 640));
		} else {

			// Calculate the required height for bakery products.
			pack();

			int requiredHeight = Math.max(540, getHeight());

			setSize(650, Math.max(560, requiredHeight));

			setMinimumSize(new Dimension(600, requiredHeight));
		}

		setLocationRelativeTo(parent);
	}

	/**
	 * Creates an independent copy of a product and its current recipe.
	 */
	private static OrderItem copyItem(OrderItem source, int quantity) {

		List<CustomizationOption> available = source.getCustomizations().stream().map(SelectedCustomization::getOption)
				.toList();

		OrderItem copy = new OrderItem(source.getMenuItem(), quantity, available);

		for (SelectedCustomization selection : source.getCustomizations()) {

			copy.setCustomizationQuantity(selection.getOption().getCustomizationId(), selection.getQuantity());
		}

		return copy;
	}

	/**
	 * Retrieves the drink currently being customized.
	 */
	private OrderItem currentItem() {

		return drafts.get(Math.max(0, drinkSelector.getSelectedIndex()));
	}

	/**
	 * Updates the product quantity while preserving existing recipes.
	 */
	private void changeQuantity() {

		if (updating) {

			return;
		}

		int count = (Integer) quantity.getValue();

		int selected = Math.max(0, drinkSelector.getSelectedIndex());

		if (individual.isSelected() && count > 1) {

			while (drafts.size() < count) {

				drafts.add(copyItem(drafts.get(0), 1));
			}

			while (drafts.size() > count) {

				drafts.remove(drafts.size() - 1);
			}

		} else {

			OrderItem first = copyItem(drafts.get(0), count);

			drafts.clear();

			drafts.add(first);
		}

		synchronizeSelector(selected);

		rebuildOptions();
	}

	/**
	 * Switches between a shared recipe and individual drink recipes.
	 */
	private void changeMode() {

		if (updating) {

			return;
		}

		int count = (Integer) quantity.getValue();

		OrderItem selected = currentItem();

		if (individual.isSelected()) {

			drafts.clear();

			for (int i = 0; i < count; i++) {

				drafts.add(copyItem(selected, 1));
			}

		} else {

			int answer = JOptionPane.showConfirmDialog(this,
					"Use the current drink's recipe for all " + count + " drinks?", "Combine Drink Recipes",
					JOptionPane.YES_NO_OPTION);

			if (answer != JOptionPane.YES_OPTION) {

				individual.setSelected(true);

				return;
			}

			OrderItem combined = copyItem(selected, count);

			drafts.clear();

			drafts.add(combined);
		}

		synchronizeSelector(0);

		rebuildOptions();
	}

	/**
	 * Updates the available drink selections.
	 */
	private void synchronizeSelector(int selected) {

		updating = true;

		try {

			individual.setSelected(drafts.size() > 1);

			individual.setEnabled(customizable && (Integer) quantity.getValue() > 1);

			drinkSelector.removeAllItems();

			if (drafts.size() > 1) {

				for (int i = 0; i < drafts.size(); i++) {

					drinkSelector.addItem("Drink " + (i + 1));
				}

			} else {

				drinkSelector.addItem("Shared recipe");
			}

			drinkSelector.setSelectedIndex(Math.min(selected, drafts.size() - 1));

			drinkSelector.setEnabled(drafts.size() > 1);

		} finally {

			updating = false;
		}
	}

	/**
	 * Displays customization options applicable to the current product.
	 */
	private void rebuildOptions() {

		options.removeAll();

		if (customizable) {

			OrderItem item = currentItem();

			List<String> types = service.getCustomizationTypes(item);

			JPanel basic = new JPanel(new GridLayout(0, 2, 12, 0));

			basic.setOpaque(false);

			// Display standard drink options in two columns.

			for (String type : types) {

				if (service.isSingleSelectionType(type)) {

					basic.add(createSelection(type));
				}
			}

			if (basic.getComponentCount() > 0) {

				options.add(GuiTheme.createHeading("Drink Options"));

				options.add(Box.createVerticalStrut(8));

				basic.setAlignmentX(Component.LEFT_ALIGNMENT);

				basic.setMaximumSize(new Dimension(Integer.MAX_VALUE, basic.getPreferredSize().height));

				options.add(basic);
			}

			// Display adjustable quantities and optional extras.

			for (String type : types) {

				if (service.isSingleSelectionType(type)) {

					continue;
				}

				options.add(GuiTheme.createHeading(type));

				options.add(Box.createVerticalStrut(8));

				for (SelectedCustomization option : service.getOptionsByType(item, type)) {

					if (service.isQuantityBasedType(type)) {

						options.add(createQuantityOption(option));

					} else if (service.isToggleSelectionType(type)) {

						JCheckBox check = GuiForm.createCheckbox(optionLabel(option), option.getQuantity() > 0);

						check.addActionListener(_ -> {

							service.updateCustomization(currentItem(), option.getOption().getCustomizationId(),
									check.isSelected() ? 1 : 0);

							updateSummary();
						});

						options.add(check);
					}
				}
			}

		} else {

			options.add(GuiTheme.createMutedLabel("This product does not require customization."));
		}

		options.revalidate();
		options.repaint();

		updateSummary();
	}

	/**
	 * Creates a dropdown for mutually exclusive customization selections.
	 */
	private JPanel createSelection(String type) {

		OrderItem item = currentItem();

		JComboBox<Choice> choices = new JComboBox<>();

		if ("Milk".equals(type) && !"Refreshers".equals(item.getMenuItem().getCategory())) {

			choices.addItem(new Choice(null, "No Milk"));
		}

		Choice selected = null;

		for (SelectedCustomization option : service.getOptionsByType(item, type)) {

			Choice choice = new Choice(option, optionLabel(option));

			choices.addItem(choice);

			if (option.getQuantity() > 0) {

				selected = choice;
			}
		}

		if (selected != null) {

			choices.setSelectedItem(selected);
		}

		choices.addActionListener(_ -> {

			Choice choice = (Choice) choices.getSelectedItem();

			if (choice == null) {

				return;
			}

			if (choice.option() == null) {

				for (SelectedCustomization option : service.getOptionsByType(currentItem(), type)) {

					if (option.getQuantity() > 0) {

						service.updateCustomization(currentItem(), option.getOption().getCustomizationId(), 0);
					}
				}

			} else {

				service.updateCustomization(currentItem(), choice.option().getOption().getCustomizationId(), 1);
			}

			if ("Temperature".equals(type) || "Refresher Base".equals(type)) {

				rebuildOptions();

			} else {

				updateSummary();
			}
		});

		choices.setPreferredSize(new Dimension(160, 36));

		return GuiForm.createField(type, choices, false);
	}

	/**
	 * Creates a quantity control for espresso shots and syrups.
	 */
	private JPanel createQuantityOption(SelectedCustomization selection) {

		JSpinner spinner = new JSpinner(new SpinnerNumberModel(selection.getQuantity(), 0, 10, 1));

		spinner.setPreferredSize(new Dimension(66, 30));

		spinner.addChangeListener(_ -> {

			service.updateCustomization(currentItem(), selection.getOption().getCustomizationId(),
					(Integer) spinner.getValue());

			updateSummary();
		});

		JPanel row = new JPanel(new BorderLayout(8, 0));

		row.setOpaque(false);

		row.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

		row.add(new JLabel(optionLabel(selection)), BorderLayout.CENTER);

		row.add(spinner, BorderLayout.EAST);

		row.setAlignmentX(Component.LEFT_ALIGNMENT);

		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));

		return row;
	}

	/**
	 * Displays included quantities and additional customization prices.
	 */
	private String optionLabel(SelectedCustomization selection) {

		CustomizationOption option = selection.getOption();

		String label = option.getName();

		if (option.getDefaultQuantity() > 0 && (service.isQuantityBasedType(option.getCustomizationType())
				|| service.isToggleSelectionType(option.getCustomizationType()))) {

			label += " (" + option.getDefaultQuantity() + " included)";
		}

		if (option.getAdditionalPrice().signum() > 0
				&& (service.isQuantityBasedType(option.getCustomizationType()) || option.getDefaultQuantity() == 0)) {

			label += " +" + money(option.getAdditionalPrice());

			if (service.isQuantityBasedType(option.getCustomizationType())) {

				label += "/extra";
			}
		}

		return label;
	}

	/**
	 * Creates the product image, selected recipe, and pricing summary.
	 */
	private JPanel createSummary(OrderItem item, Icon image) {

		JPanel summary = new JPanel(new BorderLayout(0, 12)) {

			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {

				return new Dimension(250, super.getPreferredSize().height);
			}
		};

		GuiTheme.styleCard(summary);

		JPanel product = GuiForm.createForm();

		if (image != null) {

			JLabel picture = new JLabel(image, SwingConstants.CENTER);

			picture.setOpaque(true);

			picture.setBackground(GuiTheme.SOFT_MINT);

			picture.setAlignmentX(Component.LEFT_ALIGNMENT);

			picture.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

			product.add(picture);

			product.add(Box.createVerticalStrut(8));
		}

		JTextArea description = textArea(item.getMenuItem().getDescription());

		product.add(description);

		product.add(Box.createVerticalStrut(12));

		if (customizable) {

			product.add(recipeHeading);
		}

		summary.add(product, BorderLayout.NORTH);

		recipe.setEditable(false);
		recipe.setLineWrap(true);
		recipe.setWrapStyleWord(true);
		recipe.setFont(GuiTheme.BODY_FONT);
		recipe.setForeground(GuiTheme.TEXT_COLOR);
		recipe.setBackground(GuiTheme.WHITE);

		JScrollPane recipeScroll = new JScrollPane(recipe);

		recipeScroll.setBorder(BorderFactory.createEmptyBorder());

		recipeScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

		if (customizable) {

			summary.add(recipeScroll, BorderLayout.CENTER);
		}

		JPanel totals = GuiForm.createForm();

		totals.add(basePrice);
		totals.add(Box.createVerticalStrut(5));
		totals.add(extrasPrice);
		totals.add(Box.createVerticalStrut(5));
		totals.add(unitPrice);
		totals.add(Box.createVerticalStrut(12));

		JPanel totalRow = new JPanel(new BorderLayout());

		totalRow.setBackground(GuiTheme.SOFT_MINT);

		totalRow.setBorder(GuiTheme.createPadding(8));

		totalRow.add(GuiTheme.createHeading("Item Total"), BorderLayout.WEST);

		totalRow.add(price, BorderLayout.EAST);

		totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		totals.add(totalRow);

		totals.add(Box.createVerticalStrut(5));

		totals.add(GuiTheme.createMutedLabel("Before sales tax"));

		summary.add(totals, BorderLayout.SOUTH);

		return summary;
	}

	/**
	 * Creates a read-only, wrapped product description.
	 */
	private JTextArea textArea(String text) {

		JTextArea area = new JTextArea(text);

		area.setOpaque(false);
		area.setEditable(false);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setFont(GuiTheme.SMALL_FONT);
		area.setForeground(GuiTheme.MUTED_TEXT);
		area.setColumns(22);
		area.setAlignmentX(Component.LEFT_ALIGNMENT);

		return area;
	}

	/**
	 * Updates the selected recipe and calculated product prices.
	 */
	private void updateSummary() {

		OrderItem item = currentItem();

		recipeHeading.setText(
				drafts.size() > 1 ? "Drink " + (drinkSelector.getSelectedIndex() + 1) + " Recipe" : "Current Recipe");

		recipe.setText(service.getRecipeSummary(item).replace(" · ", "\n"));

		recipe.setCaretPosition(0);

		basePrice.setText("Base price: " + money(item.getMenuItem().getBasePrice()));

		extrasPrice.setText("Customizations: " + money(item.getCustomizationTotal()));

		unitPrice.setText("Price per item: " + money(item.getUnitPrice()));

		BigDecimal total = drafts.stream().map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

		price.setText(money(total));
	}

	/**
	 * Returns confirmed product configurations to the order workspace.
	 */
	private void confirmSelection() {

		try {

			quantity.commitEdit();

			result = List.copyOf(drafts);

			dispose();

		} catch (ParseException exception) {

			JOptionPane.showMessageDialog(this, "Enter a quantity from 1 to 99.", "Invalid Quantity",
					JOptionPane.ERROR_MESSAGE);
		}
	}

	/**
	 * Formats monetary values for display.
	 */
	private static String money(BigDecimal amount) {

		return "$" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
	}
}
