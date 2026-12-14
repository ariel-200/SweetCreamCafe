package cafe.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.Icon;

/**
 * Provides reusable, scalable outline icons for the graphical interface. Icons
 * can be displayed at different sizes and colors throughout the application
 * without requiring external image resources.
 */
public final class GuiIcons {

	private static final int DESIGN_SIZE = 24;

	private static final float STROKE_WIDTH = 1.8f;

	private GuiIcons() {
		// Utility class.
	}

	/**
	 * Identifies the available application icons.
	 */
	public enum Type {

		DASHBOARD, MENU, CUSTOMERS, CREATE_ORDER, ACTIVE_ORDERS, ORDER_HISTORY, REPORTS, SALES, RECEIPT, REFRESH,
		CONSOLE, EXIT, COLLAPSE_SIDEBAR, EXPAND_SIDEBAR
	}

	/**
	 * Creates an icon using the requested type, size, and color.
	 */
	public static Icon createIcon(Type type, int size, Color color) {

		return new Icon() {

			@Override
			public int getIconWidth() {

				return size;
			}

			@Override
			public int getIconHeight() {

				return size;
			}

			@Override
			public void paintIcon(Component component, Graphics graphics, int x, int y) {

				Graphics2D g = (Graphics2D) graphics.create();

				try {

					g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

					g.translate(x, y);

					double scale = (double) size / DESIGN_SIZE;

					g.scale(scale, scale);

					g.setColor(color);

					g.setStroke(new BasicStroke(STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

					drawIcon(g, type);

				} finally {

					g.dispose();
				}
			}
		};
	}

	/**
	 * Draws the requested icon using the shared design dimensions.
	 */
	private static void drawIcon(Graphics2D g, Type type) {

		switch (type) {

		case DASHBOARD -> drawDashboard(g);

		case MENU -> drawCoffee(g);

		case CUSTOMERS -> drawCustomers(g);

		case CREATE_ORDER -> drawCart(g);

		case ACTIVE_ORDERS -> drawClipboard(g);

		case ORDER_HISTORY -> drawHistory(g);

		case REPORTS -> drawReports(g);

		case SALES -> drawSales(g);

		case RECEIPT -> drawReceipt(g);

		case REFRESH -> drawRefresh(g);

		case CONSOLE -> drawConsole(g);

		case EXIT -> drawExit(g);

		case COLLAPSE_SIDEBAR -> drawSidebar(g, false);

		case EXPAND_SIDEBAR -> drawSidebar(g, true);
		}
	}

	/**
	 * Draws a four-panel dashboard.
	 */
	private static void drawDashboard(Graphics2D g) {

		g.drawRoundRect(3, 3, 7, 7, 2, 2);

		g.drawRoundRect(14, 3, 7, 7, 2, 2);

		g.drawRoundRect(3, 14, 7, 7, 2, 2);

		g.drawRoundRect(14, 14, 7, 7, 2, 2);
	}

	/**
	 * Draws a coffee cup with steam.
	 */
	private static void drawCoffee(Graphics2D g) {

		Path2D.Double cup = new Path2D.Double();

		cup.moveTo(3, 8);
		cup.lineTo(16, 8);
		cup.lineTo(16, 14);

		cup.curveTo(16, 21, 3, 21, 3, 14);

		cup.closePath();

		g.draw(cup);

		g.drawArc(13, 9, 8, 7, -90, 180);

		g.drawLine(2, 22, 19, 22);

		// Steam above the cup.
		for (int x = 7; x <= 12; x += 5) {

			Path2D.Double steam = new Path2D.Double();

			steam.moveTo(x, 5);

			steam.curveTo(x - 2, 3, x + 2, 3, x, 1);

			g.draw(steam);
		}
	}

	/**
	 * Draws two customer profiles.
	 */
	private static void drawCustomers(Graphics2D g) {

		g.drawOval(4, 3, 7, 7);

		g.drawOval(15, 5, 5, 5);

		g.drawArc(2, 12, 12, 14, 0, 180);

		g.drawLine(2, 19, 2, 21);

		g.drawLine(14, 19, 14, 21);

		g.drawLine(2, 21, 14, 21);

		Path2D.Double secondCustomer = new Path2D.Double();

		secondCustomer.moveTo(17, 13);

		secondCustomer.quadTo(22, 13, 22, 19);

		secondCustomer.lineTo(17, 19);

		g.draw(secondCustomer);
	}

	/**
	 * Draws a shopping cart.
	 */
	private static void drawCart(Graphics2D g) {

		drawPath(g, 2, 3, 5, 3, 8, 16, 19, 16, 22, 7, 6, 7);

		g.drawOval(8, 19, 3, 3);

		g.drawOval(17, 19, 3, 3);
	}

	/**
	 * Draws a clipboard containing an order checklist.
	 */
	private static void drawClipboard(Graphics2D g) {

		g.drawRoundRect(5, 4, 14, 18, 2, 2);

		g.drawRoundRect(9, 2, 6, 4, 2, 2);

		for (int y = 10; y <= 18; y += 4) {

			drawPath(g, 8, y, 9, y + 1, 11, y - 1);

			g.drawLine(13, y, 16, y);
		}
	}

	/**
	 * Draws a clock with a history arrow.
	 */
	private static void drawHistory(Graphics2D g) {

		g.drawArc(3, 3, 18, 18, 145, 310);

		drawPath(g, 2, 3, 2, 9, 8, 9);

		drawPath(g, 12, 7, 12, 12, 16, 14);
	}

	/**
	 * Draws a business performance bar chart.
	 */
	private static void drawReports(Graphics2D g) {

		drawPath(g, 3, 3, 3, 21, 22, 21);

		g.drawRect(6, 13, 3, 5);

		g.drawRect(12, 9, 3, 9);

		g.drawRect(18, 4, 3, 14);
	}

	/**
	 * Draws a banknote representing sales revenue.
	 */
	private static void drawSales(Graphics2D g) {

		g.drawRoundRect(2, 5, 20, 14, 3, 3);

		g.drawOval(9, 8, 6, 8);

		g.drawLine(5, 12, 6, 12);

		g.drawLine(18, 12, 19, 12);
	}

	/**
	 * Draws a customer receipt.
	 */
	private static void drawReceipt(Graphics2D g) {

		drawPath(g, 5, 3, 19, 3, 19, 21, 16, 18, 12, 21, 8, 18, 5, 21, 5, 3);

		g.drawLine(8, 7, 16, 7);

		g.drawLine(8, 11, 16, 11);

		g.drawLine(8, 15, 13, 15);
	}

	/**
	 * Draws circular refresh arrows.
	 */
	private static void drawRefresh(Graphics2D g) {

		g.drawArc(4, 4, 16, 16, 20, 150);

		g.drawArc(4, 4, 16, 16, 200, 150);

		drawPath(g, 15, 4, 20, 4, 20, 9);

		drawPath(g, 9, 20, 4, 20, 4, 15);
	}

	/**
	 * Draws a console terminal window.
	 */
	private static void drawConsole(Graphics2D g) {

		g.drawRoundRect(2, 4, 20, 16, 3, 3);

		drawPath(g, 6, 8, 10, 12, 6, 16);

		g.drawLine(13, 16, 18, 16);
	}

	/**
	 * Draws an exit door and directional arrow.
	 */
	private static void drawExit(Graphics2D g) {

		drawPath(g, 11, 3, 3, 3, 3, 21, 11, 21);

		g.drawLine(8, 12, 22, 12);

		drawPath(g, 17, 7, 22, 12, 17, 17);
	}

	/**
	 * Draws a sidebar panel with a directional arrow indicating whether navigation
	 * can expand or collapse.
	 */
	private static void drawSidebar(Graphics2D g, boolean expand) {

		// Main window outline.
		g.drawRoundRect(2, 3, 20, 18, 3, 3);

		// Sidebar divider.
		g.drawLine(8, 3, 8, 21);

		// Directional arrow.
		if (expand) {

			drawPath(g, 12, 8, 16, 12, 12, 16);

		} else {

			drawPath(g, 16, 8, 12, 12, 16, 16);
		}
	}

	/**
	 * Draws a connected series of line segments. Reduces repeated path creation
	 * code throughout the icon library.
	 */
	private static void drawPath(Graphics2D g, double... coordinates) {

		Path2D.Double path = new Path2D.Double();

		path.moveTo(coordinates[0], coordinates[1]);

		for (int i = 2; i < coordinates.length; i += 2) {

			path.lineTo(coordinates[i], coordinates[i + 1]);
		}

		g.draw(path);
	}
}
