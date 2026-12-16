package cafe.gui.components;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

import cafe.gui.GuiTheme;

/**
 * Provides reusable table components and consistent table styling throughout
 * the Sweet Cream Cafe graphical interface.
 */
public final class GuiTable {

	private GuiTable() {
	}

	/**
	 * Creates a styled table using the supplied table model.
	 */
	public static JTable createTable(TableModel model) {

		JTable table = new JTable(model);

		table.setFont(GuiTheme.BODY_FONT);
		table.setBackground(GuiTheme.WHITE);
		table.setForeground(GuiTheme.TEXT_COLOR);

		table.setSelectionBackground(GuiTheme.SOFT_MINT);
		table.setSelectionForeground(GuiTheme.DEEP_TEAL);

		table.setRowHeight(42);

		table.setShowVerticalLines(false);
		table.setShowHorizontalLines(true);
		table.setGridColor(GuiTheme.BORDER_COLOR);

		table.setFillsViewportHeight(true);

		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

		table.setIntercellSpacing(new Dimension(0, 1));

		JTableHeader header = table.getTableHeader();

		header.setReorderingAllowed(false);
		header.setPreferredSize(new Dimension(0, 40));

		header.setDefaultRenderer(new HeaderRenderer());

		// Apply the shared renderer to every column.
		for (int column = 0; column < table.getColumnCount(); column++) {

			table.getColumnModel().getColumn(column).setCellRenderer(new CellRenderer(SwingConstants.LEFT, null, null));
		}

		return table;
	}

	/**
	 * Creates a read-only table model with configurable column types.
	 */
	public static TableModel createReadOnlyModel(String[] headings, Class<?>... columnTypes) {

		return new javax.swing.table.DefaultTableModel(headings, 0) {

			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {

				return false;
			}

			@Override
			public Class<?> getColumnClass(int column) {

				return column < columnTypes.length ? columnTypes[column] : Object.class;
			}
		};
	}

	/**
	 * Configures a column's preferred width and alignment.
	 */
	public static void configureColumn(JTable table, int columnIndex, int preferredWidth, int alignment) {

		TableColumn column = table.getColumnModel().getColumn(columnIndex);

		column.setPreferredWidth(preferredWidth);

		column.setCellRenderer(new CellRenderer(alignment, null, null));

		column.setHeaderRenderer(new HeaderRenderer(alignment));
	}

	/**
	 * Configures a column with a maximum width.
	 */
	public static void configureColumn(JTable table, int columnIndex, int preferredWidth, int maximumWidth,
			int alignment) {

		configureColumn(table, columnIndex, preferredWidth, alignment);

		table.getColumnModel().getColumn(columnIndex).setMaxWidth(maximumWidth);
	}

	/**
	 * Applies configurable text colors to status values.
	 */
	public static void configureStatusColumn(JTable table, int columnIndex, Map<String, Color> statusColors) {

		Map<String, Color> colors = new HashMap<>(statusColors);

		TableColumn column = table.getColumnModel().getColumn(columnIndex);

		column.setCellRenderer(new CellRenderer(SwingConstants.CENTER, colors, null));

		column.setHeaderRenderer(new HeaderRenderer(SwingConstants.CENTER));
	}

	/**
	 * Applies custom display formatting to a column while preserving the original
	 * values stored in the table model.
	 */
	public static void configureFormattedColumn(JTable table, int columnIndex, int alignment,
			Function<Object, String> formatter) {

		TableColumn column = table.getColumnModel().getColumn(columnIndex);

		column.setCellRenderer(new CellRenderer(alignment, null, formatter));

		column.setHeaderRenderer(new HeaderRenderer(alignment));
	}

	/**
	 * Creates a consistently styled table scroll pane.
	 */
	public static JScrollPane createScrollPane(JTable table) {

		JScrollPane scrollPane = new JScrollPane(table);

		scrollPane.setBorder(BorderFactory.createLineBorder(GuiTheme.BORDER_COLOR));

		scrollPane.getViewport().setBackground(GuiTheme.WHITE);

		return scrollPane;
	}

	/**
	 * Provides consistent table header styling.
	 */
	private static class HeaderRenderer extends DefaultTableCellRenderer {

		private static final long serialVersionUID = 1L;

		private final int alignment;

		private HeaderRenderer() {

			this(SwingConstants.LEFT);
		}

		private HeaderRenderer(int alignment) {

			this.alignment = alignment;
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
				int row, int column) {

			super.getTableCellRendererComponent(table, value, selected, focused, row, column);

			setOpaque(true);

			setBackground(GuiTheme.DEEP_TEAL);
			setForeground(GuiTheme.WHITE);

			setFont(GuiTheme.BOLD_FONT);
			setHorizontalAlignment(alignment);

			setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

			return this;
		}
	}

	/**
	 * Provides alternating row colors, selection styling, alignment, status colors,
	 * and optional value formatting.
	 */
	private static class CellRenderer extends DefaultTableCellRenderer {

		private static final long serialVersionUID = 1L;

		private final int alignment;

		private final Map<String, Color> statusColors;

		private final Function<Object, String> formatter;

		private CellRenderer(int alignment, Map<String, Color> statusColors, Function<Object, String> formatter) {

			this.alignment = alignment;
			this.statusColors = statusColors;
			this.formatter = formatter;
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
				int row, int column) {

			super.getTableCellRendererComponent(table, value, selected, focused, row, column);

			setFont(GuiTheme.BODY_FONT);

			setHorizontalAlignment(alignment);

			setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

			setBackground(selected ? GuiTheme.SOFT_MINT : row % 2 == 0 ? GuiTheme.WHITE : GuiTheme.PALE_TEAL);

			setForeground(selected ? GuiTheme.DEEP_TEAL : GuiTheme.TEXT_COLOR);

			if (statusColors != null && value != null) {

				Color statusColor = statusColors.get(value.toString());

				if (statusColor != null) {

					setFont(GuiTheme.BOLD_FONT);
					setForeground(statusColor);
				}
			}

			if (formatter != null && value != null) {

				setText(formatter.apply(value));
			}

			return this;
		}
	}
}
