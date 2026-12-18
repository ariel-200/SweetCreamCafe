package cafe.gui.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import cafe.database.MenuItemDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiIcons;
import cafe.gui.GuiTheme;
import cafe.gui.MenuImages;
import cafe.logging.ApplicationLogger;
import cafe.models.MenuItem;

/**
 * Displays available menu categories and products for order creation.
 */
public class MenuBrowserPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final List<String> CATEGORIES = List.of("Coffee", "Tea", "Refreshers", "Bakery", "Holiday");

	private static final int GAP = 12;

	private final MenuItemDAO menuItemDAO = new MenuItemDAO();

	private final Consumer<MenuItem> onProductSelected;

	private List<MenuItem> menuItems = List.of();

	private String selectedCategory;
	private boolean loading;

	private final JLabel menuHeading = GuiTheme.createHeading("Menu Categories");

	private final JLabel menuDescription = GuiTheme.createMutedLabel("Choose a category to view available products.");

	private final JButton backButton = GuiTheme.createSecondaryButton("← Back to Categories");

	private final JButton refreshButton = GuiTheme.createSecondaryButton("Refresh");

	private final JPanel productGrid = new JPanel(new GridLayout(0, 3, GAP, GAP));

	private final JPanel categoryNavigation = new JPanel(new GridLayout(1, 0, 6, 0));

	private final JScrollPane menuScroll;

	/**
	 * Initializes the menu browsing component.
	 */
	public MenuBrowserPanel(Consumer<MenuItem> onProductSelected) {

		this.onProductSelected = onProductSelected;

		setLayout(new BorderLayout());
		setOpaque(false);

		productGrid.setOpaque(false);

		productGrid.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));

		menuScroll = GuiComponents.createVerticalScrollPane(productGrid);

		add(createMenuPanel(), BorderLayout.CENTER);

		configureListeners();
		displayMenu();
	}

	/**
	 * Creates the menu header, category navigation, and product grid.
	 */
	private JPanel createMenuPanel() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel header = new JPanel(new BorderLayout(GAP, 0));

		header.setOpaque(false);

		JPanel titles = GuiComponents.createVerticalPanel();

		titles.add(menuHeading);
		titles.add(Box.createVerticalStrut(4));
		titles.add(menuDescription);

		header.add(titles, BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

		actions.setOpaque(false);

		GuiComponents.addButtonIcon(refreshButton, GuiIcons.Type.REFRESH);

		actions.add(refreshButton);
		actions.add(backButton);

		header.add(actions, BorderLayout.EAST);

		JPanel navigationHeader = new JPanel(new BorderLayout(0, 8));

		navigationHeader.setOpaque(false);

		categoryNavigation.setOpaque(false);
		categoryNavigation.setVisible(false);

		navigationHeader.add(header, BorderLayout.NORTH);

		navigationHeader.add(categoryNavigation, BorderLayout.CENTER);

		card.add(navigationHeader, BorderLayout.NORTH);
		card.add(menuScroll, BorderLayout.CENTER);

		return card;
	}

	/**
	 * Configures menu navigation and responsive sizing.
	 */
	private void configureListeners() {

		backButton.addActionListener(_ -> {

			selectedCategory = null;
			displayMenu();
		});

		refreshButton.addActionListener(_ -> refreshMenu());

		menuScroll.getViewport().addComponentListener(new ComponentAdapter() {

			@Override
			public void componentResized(ComponentEvent event) {

				updateGridColumns();
			}
		});
	}

	/**
	 * Retrieves active and available products without blocking Swing.
	 */
	public void refreshMenu() {

		if (loading) {

			return;
		}

		loading = true;

		menuDescription.setText("Loading available products...");

		refreshButton.setEnabled(false);
		backButton.setEnabled(false);
		categoryNavigation.setVisible(false);

		productGrid.removeAll();
		productGrid.revalidate();
		productGrid.repaint();

		new SwingWorker<List<MenuItem>, Void>() {

			@Override
			protected List<MenuItem> doInBackground() throws SQLException {

				return menuItemDAO.getMenuItems(null, null, null, true, true);
			}

			@Override
			protected void done() {

				loading = false;

				refreshButton.setEnabled(true);
				backButton.setEnabled(true);

				try {

					menuItems = get();

					displayMenu();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					showMenuError();

				} catch (ExecutionException exception) {

					ApplicationLogger.severe("Unable to retrieve available products: " + exception.getCause());

					showMenuError();
				}
			}

		}.execute();
	}

	/**
	 * Displays feedback when menu retrieval fails.
	 */
	private void showMenuError() {

		menuItems = List.of();

		displayMenu();

		menuDescription.setText("Unable to load products. Select Refresh to try again.");
	}

	/**
	 * Displays categories or the products in the selected category.
	 */
	private void displayMenu() {

		productGrid.removeAll();

		backButton.setVisible(selectedCategory != null);

		updateCategoryNavigation();

		if (selectedCategory == null) {

			menuHeading.setText("Menu Categories");

			menuDescription.setText("Choose a category to view available products.");

			for (String category : CATEGORIES) {

				long count = menuItems.stream().filter(item -> category.equals(item.getCategory())).count();

				productGrid.add(createCategoryCard(category, count));
			}

		} else {

			List<MenuItem> products = menuItems.stream().filter(item -> selectedCategory.equals(item.getCategory()))
					.toList();

			menuHeading.setText(selectedCategory);

			menuDescription.setText(products.size() + " available product" + (products.size() == 1 ? "" : "s"));

			for (MenuItem item : products) {

				productGrid.add(createProductCard(item));
			}

			if (products.isEmpty()) {

				productGrid.add(GuiTheme.createMutedLabel("No available products in this category."));
			}
		}

		updateGridColumns();

		revalidate();
		repaint();

		// Reset scrolling after the refreshed grid has been laid out.
		menuScroll.getVerticalScrollBar().setValue(0);

		SwingUtilities.invokeLater(() -> menuScroll.getVerticalScrollBar().setValue(0));
	}

	/**
	 * Highlights the active category and provides quick category switching.
	 */
	private void updateCategoryNavigation() {

		categoryNavigation.removeAll();

		categoryNavigation.setVisible(selectedCategory != null && !loading);

		if (selectedCategory != null && !loading) {

			for (String category : CATEGORIES) {

				JButton button = category.equals(selectedCategory) ? GuiTheme.createPrimaryButton(category)
						: GuiTheme.createSecondaryButton(category);

				GuiComponents.styleCompactButton(button);

				button.addActionListener(_ -> {

					if (!loading) {

						selectedCategory = category;

						displayMenu();
					}
				});

				categoryNavigation.add(button);
			}
		}

		categoryNavigation.revalidate();
		categoryNavigation.repaint();
	}

	/**
	 * Adjusts the grid whenever the available menu space changes.
	 */
	private void updateGridColumns() {

		int width = menuScroll.getViewport().getExtentSize().width;

		int maxColumns = selectedCategory == null ? 3 : 5;
		int minWidth = selectedCategory == null ? 205 : 202;

		int columns = Math.max(1, Math.min(maxColumns, (width + GAP) / (minWidth + GAP)));

		GridLayout layout = (GridLayout) productGrid.getLayout();

		if (layout.getColumns() != columns) {

			layout.setColumns(columns);
		}

		productGrid.revalidate();
		productGrid.repaint();
	}

	/**
	 * Creates an illustrated category card.
	 */
	private JButton createCategoryCard(String category, long count) {

		JButton card = createCardButton(new Dimension(205, 222));

		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

		JLabel image = createImageArea(MenuImages.getCategoryImage(category, 148), 154);

		JLabel title = GuiTheme.createHeading(category);

		JLabel description = GuiTheme.createMutedLabel(count + " product" + (count == 1 ? "" : "s"));

		image.setAlignmentX(CENTER_ALIGNMENT);
		title.setAlignmentX(CENTER_ALIGNMENT);
		description.setAlignmentX(CENTER_ALIGNMENT);

		card.add(Box.createVerticalGlue());
		card.add(image);
		card.add(title);
		card.add(Box.createVerticalStrut(5));
		card.add(description);
		card.add(Box.createVerticalGlue());

		card.getAccessibleContext().setAccessibleName(category);

		card.addActionListener(_ -> {

			if (!loading) {

				selectedCategory = category;
				displayMenu();
			}
		});

		return card;
	}

	/**
	 * Creates an illustrated product card with its starting or fixed price.
	 */
	private JButton createProductCard(MenuItem item) {

		JButton card = createCardButton(new Dimension(202, 250));

		card.setLayout(new BorderLayout(0, 5));

		JLabel image = createImageArea(MenuImages.getProductImage(item, 135), 140);

		card.add(image, BorderLayout.NORTH);

		JLabel title = new JLabel(GuiComponents.wrapText(shorten(item.getName(), 46), 140));

		title.setFont(GuiTheme.BOLD_FONT);
		title.setForeground(GuiTheme.DEEP_TEAL);
		title.setVerticalAlignment(SwingConstants.TOP);

		card.add(title, BorderLayout.CENTER);

		JPanel footer = new JPanel(new BorderLayout());

		footer.setOpaque(false);

		String price = "Bakery".equals(item.getCategory()) ? GuiComponents.formatMoney(item.getBasePrice())
				: "From " + GuiComponents.formatMoney(item.getBasePrice());

		footer.add(GuiTheme.createHeading(price), BorderLayout.WEST);

		JLabel plus = new JLabel("+", SwingConstants.CENTER);

		plus.setOpaque(true);
		plus.setBackground(GuiTheme.PRIMARY_TEAL);
		plus.setForeground(GuiTheme.WHITE);
		plus.setFont(GuiTheme.HEADING_FONT);
		plus.setPreferredSize(new Dimension(32, 26));

		footer.add(plus, BorderLayout.EAST);

		card.add(footer, BorderLayout.SOUTH);

		card.setToolTipText(item.getName() + " — " + item.getDescription());

		card.getAccessibleContext().setAccessibleName("Add " + item.getName());

		card.addActionListener(_ -> {

			if (!loading) {

				onProductSelected.accept(item);
			}
		});

		return card;
	}

	/**
	 * Creates the rounded mint illustration background.
	 */
	private JLabel createImageArea(Icon icon, int height) {

		JLabel image = new JLabel(icon, SwingConstants.CENTER) {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics graphics) {

				Graphics2D g = (Graphics2D) graphics.create();

				try {

					g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

					g.setColor(GuiTheme.SOFT_MINT);

					g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

				} finally {

					g.dispose();
				}

				super.paintComponent(graphics);
			}
		};

		image.setOpaque(false);

		image.setPreferredSize(new Dimension(0, height));
		image.setMinimumSize(new Dimension(0, height));

		image.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));

		return image;
	}

	/**
	 * Creates rounded, clickable menu cards with hover and focus feedback.
	 */
	private JButton createCardButton(Dimension size) {

		JButton button = new JButton() {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics graphics) {

				Graphics2D g = (Graphics2D) graphics.create();

				try {

					g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

					Color fill = getModel().isPressed() ? GuiTheme.SOFT_MINT : GuiTheme.WHITE;

					g.setColor(fill);

					g.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);

					g.setColor(
							getModel().isRollover() || isFocusOwner() ? GuiTheme.PRIMARY_TEAL : GuiTheme.BORDER_COLOR);

					g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);

				} finally {

					g.dispose();
				}

				super.paintComponent(graphics);
			}
		};

		button.setOpaque(false);
		button.setContentAreaFilled(false);
		button.setBorderPainted(false);
		button.setFocusPainted(false);
		button.setRolloverEnabled(true);

		button.setBorder(GuiTheme.createPadding(10));

		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		button.setPreferredSize(size);

		return button;
	}

	/**
	 * Shortens exceptionally long product names for card display.
	 */
	private static String shorten(String text, int maxLength) {

		return text.length() <= maxLength ? text : text.substring(0, maxLength - 1) + "…";
	}
}
