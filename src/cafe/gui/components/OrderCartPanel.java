package cafe.gui.components;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import cafe.gui.GuiComponents;
import cafe.gui.GuiIcons;
import cafe.gui.GuiTheme;
import cafe.gui.MenuImages;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.services.CustomizationService;

/**
 * Displays the current order and forwards cart actions to its parent panel.
 */
public class OrderCartPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private final CustomizationService customizationService = new CustomizationService();

	private final IntConsumer onEditItem;
	private final IntConsumer onRemoveItem;
	private final Runnable onClearOrder;

	private final Runnable onSelectCustomer;
	private final Runnable onReorder;

	private final Runnable onCheckout;

	private boolean reorderAvailable;

	private Order order;

	private boolean adding;
	private boolean cartCollapsed;

	/**
	 * Initializes the shopping cart component and its actions.
	 */
	public OrderCartPanel(Order order, IntConsumer onEditItem, IntConsumer onRemoveItem, Runnable onClearOrder,
			Runnable onSelectCustomer, Runnable onReorder, Runnable onCheckout) {

		this.onEditItem = onEditItem;
		this.onRemoveItem = onRemoveItem;
		this.onClearOrder = onClearOrder;
		this.onSelectCustomer = onSelectCustomer;
		this.onReorder = onReorder;
		this.onCheckout = onCheckout;

		setLayout(new BorderLayout());
		setOpaque(false);

		refresh(order, false);
	}

	/**
	 * Updates whether the selected customer has previous orders.
	 */
	public void setReorderAvailable(boolean available) {

		reorderAvailable = available;
	}

	/**
	 * Displays the same current order maintained by CreateOrderPanel.
	 */
	public void refresh(Order order, boolean adding) {

		this.order = order;
		this.adding = adding;

		removeAll();

		setPreferredSize(new Dimension(cartCollapsed ? 105 : 340, 0));

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, 6));

		if (cartCollapsed) {

			card.setBorder(GuiTheme.createPadding(8));
		}

		JButton toggle = GuiTheme.createSecondaryButton(cartCollapsed ? "«" : "»");

		GuiComponents.styleCompactButton(toggle);

		toggle.setToolTipText(cartCollapsed ? "Expand order cart" : "Collapse order cart");

		toggle.addActionListener(_ -> {

			cartCollapsed = !cartCollapsed;

			refresh(this.order, this.adding);
		});

		if (cartCollapsed) {

			card.add(toggle, BorderLayout.NORTH);

			card.add(createCollapsedSummary(), BorderLayout.CENTER);

		} else {

			card.add(createCartHeader(toggle), BorderLayout.NORTH);
			card.add(createCartItems(), BorderLayout.CENTER);
			card.add(createCartTotals(), BorderLayout.SOUTH);
		}

		add(card, BorderLayout.CENTER);

		revalidate();
		repaint();
	}

	/**
	 * Retains the item count and total when the cart is collapsed.
	 */
	private JPanel createCollapsedSummary() {

		JPanel summary = GuiComponents.createVerticalPanel();

		JLabel icon = new JLabel(GuiIcons.createIcon(GuiIcons.Type.CREATE_ORDER, 32, GuiTheme.DEEP_TEAL));

		JLabel count = GuiTheme.createMutedLabel(itemCountText());

		JLabel label = GuiTheme.createMutedLabel("Total");

		JLabel total = new JLabel(GuiComponents.formatMoney(order.getTotalAmount()));

		total.setFont(GuiTheme.BOLD_FONT);
		total.setForeground(GuiTheme.DEEP_TEAL);

		for (JLabel component : List.of(icon, count, label, total)) {

			component.setAlignmentX(CENTER_ALIGNMENT);

			summary.add(component);
			summary.add(Box.createVerticalStrut(8));
		}

		return summary;
	}

	/**
	 * Creates the cart heading and customer information area.
	 */
	private JPanel createCartHeader(JButton toggle) {

		JPanel header = GuiComponents.createVerticalPanel();

		JPanel heading = new JPanel(new BorderLayout(8, 0));

		heading.setOpaque(false);

		JLabel title = GuiTheme.createHeading("Current Order");

		title.setIcon(GuiIcons.createIcon(GuiIcons.Type.CREATE_ORDER, 20, GuiTheme.DEEP_TEAL));

		heading.add(title, BorderLayout.CENTER);
		heading.add(toggle, BorderLayout.EAST);

		heading.setAlignmentX(LEFT_ALIGNMENT);

		header.add(heading);
		header.add(Box.createVerticalStrut(5));

		JPanel customer = GuiComponents.createVerticalPanel();

		customer.setOpaque(true);
		customer.setBackground(GuiTheme.PALE_TEAL);
		customer.setBorder(GuiTheme.createPadding(6));

		JLabel customerLabel = GuiTheme.createMutedLabel("Customer");

		customerLabel.setAlignmentX(LEFT_ALIGNMENT);

		customer.add(customerLabel);

		JPanel row = new JPanel(new BorderLayout(8, 0));

		row.setOpaque(false);

		JLabel customerName = GuiTheme.createHeading(order.getCustomerName());

		customerName.setToolTipText(order.getCustomerName());

		row.add(customerName, BorderLayout.CENTER);

		JButton select = GuiTheme.createSecondaryButton(order.isGuest() ? "Select Customer" : "Change");

		GuiComponents.styleCompactButton(select);

		select.setToolTipText(order.isGuest() ? "Select a customer" : "Change customer: " + order.getCustomerName());

		select.setEnabled(!adding);

		select.addActionListener(_ -> onSelectCustomer.run());

		row.add(select, BorderLayout.EAST);

		row.setAlignmentX(LEFT_ALIGNMENT);

		customer.add(row);
		customer.add(Box.createVerticalStrut(4));

		JButton reorder = GuiTheme.createSecondaryButton("Reorder Previous Order");

		GuiComponents.styleCompactButton(reorder);

		reorder.setEnabled(!adding && !order.isGuest() && reorderAvailable);

		reorder.addActionListener(_ -> onReorder.run());

		customer.add(fullWidth(reorder));

		customer.setAlignmentX(LEFT_ALIGNMENT);

		header.add(customer);
		header.add(Box.createVerticalStrut(5));

		JPanel items = new JPanel(new BorderLayout());

		items.setOpaque(false);

		items.add(GuiTheme.createHeading("Order Items"), BorderLayout.WEST);

		items.add(GuiTheme.createMutedLabel(itemCountText()), BorderLayout.EAST);

		items.setAlignmentX(LEFT_ALIGNMENT);

		header.add(items);

		return header;
	}

	/**
	 * Displays the current items or an empty-cart message.
	 */
	private JComponent createCartItems() {

		if (order.isEmpty()) {

			JLabel empty = GuiTheme.createMutedLabel("Your cart is empty.");

			empty.setHorizontalAlignment(SwingConstants.CENTER);

			return empty;
		}

		JPanel items = GuiComponents.createVerticalPanel();

		for (int index = 0; index < order.getItems().size(); index++) {

			int lineNumber = index + 1;

			OrderItem item = order.getItems().get(index);

			items.add(createCartItem(item, lineNumber));
		}

		return GuiComponents.createVerticalScrollPane(items);
	}

	/**
	 * Creates an individual order line with edit and remove controls.
	 */
	private JPanel createCartItem(OrderItem item, int lineNumber) {

		JPanel line = GuiComponents.createVerticalPanel();

		line.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, GuiTheme.BORDER_COLOR), GuiTheme.createPadding(8)));

		JPanel heading = new JPanel(new BorderLayout(8, 0));

		heading.setOpaque(false);

		heading.add(new JLabel(GuiComponents.wrapText(item.getQuantity() + " × " + item.getMenuItem().getName(), 140)),
				BorderLayout.CENTER);

		heading.add(GuiTheme.createHeading(GuiComponents.formatMoney(item.getLineTotal())), BorderLayout.EAST);

		heading.setAlignmentX(LEFT_ALIGNMENT);

		line.add(heading);
		line.add(Box.createVerticalStrut(6));

		// Display the product thumbnail and selected recipe.

		JPanel details = new JPanel(new BorderLayout(8, 0));

		details.setOpaque(false);

		JLabel thumbnail = new JLabel(MenuImages.getProductImage(item.getMenuItem(), 56));

		thumbnail.setBackground(GuiTheme.SOFT_MINT);
		thumbnail.setOpaque(true);

		thumbnail.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));

		// Keep the thumbnail square, even for longer recipes.

		JPanel thumbnailHolder = new JPanel(new BorderLayout());

		thumbnailHolder.setOpaque(false);

		thumbnailHolder.add(thumbnail, BorderLayout.NORTH);

		details.add(thumbnailHolder, BorderLayout.WEST);

		String summary = customizationService.getRecipeSummary(item);

		if (!summary.isBlank()) {

			String escaped = summary.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");

			JLabel recipe = GuiTheme.createMutedLabel("<html><div style='width:155px;'>" + escaped + "</div></html>");

			details.add(recipe, BorderLayout.CENTER);
		}

		details.setAlignmentX(Component.LEFT_ALIGNMENT);

		details.setMaximumSize(new Dimension(Integer.MAX_VALUE, details.getPreferredSize().height));

		line.add(details);

		line.add(Box.createVerticalStrut(8));

		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

		buttons.setOpaque(false);

		JButton edit = GuiTheme.createSecondaryButton("Edit");

		JButton remove = GuiTheme.createSecondaryButton("Remove", GuiTheme.DANGER);

		GuiComponents.styleCompactButton(edit);
		GuiComponents.styleCompactButton(remove);

		edit.addActionListener(_ -> onEditItem.accept(lineNumber));

		remove.addActionListener(_ -> onRemoveItem.accept(lineNumber));

		buttons.add(edit);
		buttons.add(remove);

		buttons.setAlignmentX(LEFT_ALIGNMENT);

		line.add(buttons);

		line.setAlignmentX(LEFT_ALIGNMENT);

		line.setMaximumSize(new Dimension(Integer.MAX_VALUE, line.getPreferredSize().height));

		return line;
	}

	/**
	 * Creates the financial summary and order actions.
	 */
	private JPanel createCartTotals() {

		JPanel totals = GuiComponents.createVerticalPanel();

		totals.add(totalRow("Subtotal", order.getSubtotal(), false));

		totals.add(Box.createVerticalStrut(3));

		String taxRate = order.getTaxRate().movePointRight(2).stripTrailingZeros().toPlainString();

		totals.add(totalRow("Sales Tax (" + taxRate + "%)", order.getTaxAmount(), false));

		totals.add(Box.createVerticalStrut(4));

		totals.add(totalRow("Total", order.getTotalAmount(), true));

		totals.add(Box.createVerticalStrut(6));

		JButton checkout = GuiTheme.createPrimaryButton("Continue to Checkout");

		GuiComponents.styleCompactButton(checkout);

		checkout.setEnabled(!order.isEmpty() && !adding);

		checkout.addActionListener(_ -> onCheckout.run());

		totals.add(fullWidth(checkout));

		totals.add(Box.createVerticalStrut(3));

		JButton clear = GuiTheme.createSecondaryButton("Clear Order", GuiTheme.DANGER);

		GuiComponents.styleCompactButton(clear);

		clear.setEnabled(!order.isEmpty() && !adding);

		clear.addActionListener(_ -> onClearOrder.run());

		totals.add(fullWidth(clear));

		return totals;
	}

	/**
	 * Creates a label and value row in the financial summary.
	 */
	private JPanel totalRow(String title, BigDecimal amount, boolean highlighted) {

		JPanel row = new JPanel(new BorderLayout(8, 0));

		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setOpaque(highlighted);

		if (highlighted) {

			row.setBackground(GuiTheme.SOFT_MINT);
			row.setBorder(GuiTheme.createPadding(6));
		}

		String value = GuiComponents.formatMoney(amount);

		row.add(highlighted ? GuiTheme.createHeading(title) : new JLabel(title), BorderLayout.WEST);

		row.add(highlighted ? GuiTheme.createHeading(value) : new JLabel(value), BorderLayout.EAST);

		return row;
	}

	/**
	 * Creates a full-width cart action button row.
	 */
	private JPanel fullWidth(JButton button) {

		JPanel row = new JPanel(new BorderLayout());

		row.setOpaque(false);

		row.add(button, BorderLayout.CENTER);

		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));

		row.setAlignmentX(LEFT_ALIGNMENT);

		return row;
	}

	/**
	 * Formats the cart quantity using singular or plural wording.
	 */
	private String itemCountText() {

		int quantity = order.getTotalQuantity();

		return quantity + (quantity == 1 ? " item" : " items");
	}
}
