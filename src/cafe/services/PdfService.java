package cafe.services;

import java.awt.Color;
import java.awt.Desktop;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.printing.PDFPageable;
import org.apache.pdfbox.util.Matrix;

import cafe.utils.CafeLogo;

/**
 * Provides reusable PDF formatting, generation, preview, and printing
 * functionality for reports and customer receipts.
 */
public class PdfService {

	// Shared document color scheme.
	private static final Color DEEP_TEAL = Color.decode("#174E58");
	private static final Color PRIMARY_TEAL = Color.decode("#197D83");
	private static final Color SOFT_MINT = Color.decode("#D5EEEB");
	private static final Color PALE_TEAL = Color.decode("#F0F7F7");
	private static final Color TEXT_COLOR = Color.decode("#263238");

	// Shared document fonts.
	private static final PDFont TITLE_FONT = new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD);

	private static final PDFont BODY_FONT = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

	private static final PDFont BOLD_FONT = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

	private static final float MARGIN = 36;
	private static final float ROW_HEIGHT = 24;
	private static final float BODY_SIZE = 12;

	private static final float HEADER_LOGO_SIZE = 64;
	private static final float FOOTER_LOGO_SIZE = 24;

	/**
	 * Defines a table column, proportional width, alignment, and optional order
	 * status formatting.
	 */
	public record Column(String heading, float widthWeight, boolean rightAligned, boolean statusColumn) {

		public Column(String heading, float widthWeight, boolean rightAligned) {

			this(heading, widthWeight, rightAligned, false);
		}
	}

	/**
	 * Defines a table row with optional emphasis or compact customization detail
	 * formatting.
	 */
	public record TableRow(List<String> values, boolean highlighted, boolean detailRow) {

		public TableRow(List<String> values, boolean highlighted) {

			this(values, highlighted, false);
		}

		public TableRow {

			values = List.copyOf(values);
		}
	}

	/**
	 * Defines a document section containing a heading, table columns, rows, and
	 * optional column headings.
	 */
	public record Section(String heading, List<Column> columns, List<TableRow> rows, boolean showColumnHeadings) {

		public Section(String heading, List<Column> columns, List<TableRow> rows) {

			this(heading, columns, rows, true);
		}

		public Section {

			columns = List.copyOf(columns);
			rows = List.copyOf(rows);

			if (columns.isEmpty()) {

				throw new IllegalArgumentException("A section must contain at least one column.");
			}

			for (Column column : columns) {

				if (!Float.isFinite(column.widthWeight()) || column.widthWeight() <= 0) {

					throw new IllegalArgumentException("Column widths must be positive.");
				}
			}

			for (TableRow row : rows) {

				if (row.values().size() != columns.size()) {

					throw new IllegalArgumentException("Row values must match the table columns.");
				}
			}
		}
	}

	/**
	 * Defines the background and text colors of an order status.
	 */
	private record StatusStyle(Color background, Color foreground) {
	}

	private static final StatusStyle PENDING_STYLE = new StatusStyle(Color.decode("#FFF0CF"), Color.decode("#916312"));

	private static final StatusStyle PREPARING_STYLE = new StatusStyle(Color.decode("#DDEDFC"),
			Color.decode("#245E98"));

	private static final StatusStyle COMPLETED_STYLE = new StatusStyle(Color.decode("#DDF2E5"),
			Color.decode("#28734A"));

	private static final StatusStyle CANCELLED_STYLE = new StatusStyle(Color.decode("#FBE0E0"),
			Color.decode("#A33838"));

	private static final StatusStyle REFUNDED_STYLE = new StatusStyle(Color.decode("#EEE2FA"), Color.decode("#7743A1"));

	/**
	 * Returns the visual style associated with an order status.
	 */
	private static StatusStyle getStatusStyle(String status) {

		return switch (status) {
		case "Pending" -> PENDING_STYLE;
		case "Preparing" -> PREPARING_STYLE;
		case "Completed" -> COMPLETED_STYLE;
		case "Cancelled" -> CANCELLED_STYLE;
		case "Refunded" -> REFUNDED_STYLE;
		default -> null;
		};
	}

	/**
	 * Generates a branded PDF report with reusable table sections.
	 */
	public Path generatePdf(Path destination, String title, String subtitle, List<Section> sections, boolean landscape)
			throws IOException {

		return generateDocument(destination, title, subtitle, sections, landscape, false);
	}

	/**
	 * Generates a branded customer receipt.
	 */
	public Path generateReceipt(Path destination, String title, String subtitle, List<Section> sections)
			throws IOException {

		return generateDocument(destination, title, subtitle, sections, false, true);
	}

	/**
	 * Provides the shared document generation process for reports and customer
	 * receipts.
	 */
	private Path generateDocument(Path destination, String title, String subtitle, List<Section> sections,
			boolean landscape, boolean receipt) throws IOException {

		Path output = destination.toAbsolutePath();

		Files.createDirectories(output.getParent());

		PDRectangle pageSize = landscape
				? new PDRectangle(PDRectangle.LETTER.getHeight(), PDRectangle.LETTER.getWidth())
				: PDRectangle.LETTER;

		try (PDDocument document = new PDDocument()) {

			document.getDocumentInformation().setTitle(title);

			document.getDocumentInformation().setAuthor("Sweet Cream Café");

			try (DocumentLayout layout = new DocumentLayout(document, pageSize, title, subtitle, receipt)) {

				layout.startPage();

				for (Section section : sections) {

					layout.writeSection(section);
				}

				if (receipt) {

					layout.writeThankYouMessage();
				}
			}

			addFooters(document);

			document.save(output.toFile());
		}

		return output;
	}

	/**
	 * Manages page creation, table formatting, and pagination.
	 */
	private static class DocumentLayout implements AutoCloseable {

		private final PDDocument document;
		private final PDRectangle pageSize;
		private final String title;
		private final String subtitle;
		private final boolean receipt;

		private PDPageContentStream content;
		private float y;

		private DocumentLayout(PDDocument document, PDRectangle pageSize, String title, String subtitle,
				boolean receipt) {

			this.document = document;
			this.pageSize = pageSize;
			this.title = title;
			this.subtitle = subtitle;
			this.receipt = receipt;
		}

		/**
		 * Creates a new page using the appropriate document header.
		 */
		private void startPage() throws IOException {

			close();

			PDPage page = new PDPage(pageSize);

			document.addPage(page);

			content = new PDPageContentStream(document, page);

			if (receipt) {

				writeReceiptHeader();

			} else {

				writeReportHeader();
			}
		}

		/**
		 * Displays the standard report header.
		 */
		private void writeReportHeader() throws IOException {

			float width = pageSize.getWidth();
			float height = pageSize.getHeight();

			fillRectangle(content, DEEP_TEAL, 0, height - 90, width, 90);

			drawCafeLogo(content, MARGIN, height - 77, HEADER_LOGO_SIZE, Color.WHITE, SOFT_MINT);

			float titleX = MARGIN + HEADER_LOGO_SIZE + 14;

			writeText(content, TITLE_FONT, 27, Color.WHITE, titleX, height - 35, "Sweet Cream Café");

			writeText(content, BODY_FONT, 16, Color.WHITE, titleX, height - 63, title);

			fillRectangle(content, PRIMARY_TEAL, 0, height - 94, width, 4);

			writeText(content, BOLD_FONT, 11, TEXT_COLOR, MARGIN, height - 118, subtitle);

			y = height - 140;
		}

		/**
		 * Displays a compact, centered customer receipt header.
		 */
		private void writeReceiptHeader() throws IOException {

			float width = pageSize.getWidth();
			float height = pageSize.getHeight();

			float headerHeight = 115;
			float logoSize = 46;

			fillRectangle(content, DEEP_TEAL, 0, height - headerHeight, width, headerHeight);

			drawCafeLogo(content, (width - logoSize) / 2, height - 55, logoSize, Color.WHITE, SOFT_MINT);

			writeCenteredText(content, TITLE_FONT, 24, Color.WHITE, width, height - 78, "Sweet Cream Café");

			writeCenteredText(content, BODY_FONT, 14, Color.WHITE, width, height - 100, title);

			fillRectangle(content, PRIMARY_TEAL, 0, height - headerHeight - 4, width, 4);

			writeCenteredText(content, BOLD_FONT, 11, TEXT_COLOR, width, height - 137, subtitle);

			y = height - 152;
		}

		/**
		 * Returns the standard row height for the document type.
		 */
		private float getRowHeight() {

			return receipt ? 20 : ROW_HEIGHT;
		}

		/**
		 * Returns the section heading height for the document type.
		 */
		private float getSectionHeadingHeight() {

			return receipt ? 22 : 26;
		}

		/**
		 * Writes a section and repeats its headings when a new page is required.
		 */
		private void writeSection(Section section) throws IOException {

			float[] widths = calculateWidths(section.columns());

			float minimumHeight = getSectionHeadingHeight() + getRowHeight();

			if (section.showColumnHeadings()) {

				minimumHeight += getRowHeight();
			}

			if (y - minimumHeight < 65) {

				startPage();
			}

			writeSectionHeading(section.heading());

			if (section.showColumnHeadings()) {

				writeTableHeader(section.columns(), widths);
			}

			int rowNumber = 0;

			for (TableRow row : section.rows()) {

				float rowHeight = row.detailRow() ? 15 : getRowHeight();

				if (y - rowHeight < 65) {

					startPage();

					writeSectionHeading(section.heading() + " (continued)");

					if (section.showColumnHeadings()) {

						writeTableHeader(section.columns(), widths);
					}
				}

				if (row.detailRow()) {

					writeDetailRow(row, rowHeight);

				} else {

					Color background = row.highlighted() ? SOFT_MINT : rowNumber % 2 == 0 ? Color.WHITE : PALE_TEAL;

					fillRectangle(content, background, MARGIN, y - rowHeight, availableWidth(), rowHeight);

					float x = MARGIN;

					for (int i = 0; i < section.columns().size(); i++) {

						Column column = section.columns().get(i);
						String value = row.values().get(i);

						StatusStyle statusStyle = column.statusColumn() ? getStatusStyle(value) : null;

						if (statusStyle != null) {

							writeStatusCell(value, statusStyle, x, widths[i]);

						} else {

							writeCell(value, row.highlighted() ? BOLD_FONT : BODY_FONT, TEXT_COLOR, x, widths[i],
									column.rightAligned());
						}

						x += widths[i];
					}

					rowNumber++;
				}

				y -= rowHeight;
			}

			y -= receipt ? 12 : 20;
		}

		/**
		 * Displays compact customization details across the full width of a purchased
		 * items table.
		 */
		private void writeDetailRow(TableRow row, float rowHeight) throws IOException {

			fillRectangle(content, PALE_TEAL, MARGIN, y - rowHeight, availableWidth(), rowHeight);

			String value = row.values().get(0);

			float fontSize = fitFontSize(BODY_FONT, value, 10, availableWidth() - 32);

			writeText(content, BODY_FONT, fontSize, TEXT_COLOR, MARGIN + 20, y - 11, value);
		}

		/**
		 * Displays a dark teal section heading.
		 */
		private void writeSectionHeading(String heading) throws IOException {

			float height = getSectionHeadingHeight();

			fillRectangle(content, DEEP_TEAL, MARGIN, y - height, availableWidth(), height);

			writeText(content, BOLD_FONT, 12, Color.WHITE, MARGIN + 9, y - (receipt ? 15 : 17), heading);

			y -= height;
		}

		/**
		 * Displays the column headings.
		 */
		private void writeTableHeader(List<Column> columns, float[] widths) throws IOException {

			float rowHeight = getRowHeight();

			fillRectangle(content, SOFT_MINT, MARGIN, y - rowHeight, availableWidth(), rowHeight);

			float x = MARGIN;

			for (int i = 0; i < columns.size(); i++) {

				Column column = columns.get(i);

				writeCell(column.heading(), BOLD_FONT, DEEP_TEAL, x, widths[i], column.rightAligned());

				x += widths[i];
			}

			y -= rowHeight;
		}

		/**
		 * Displays a table cell with appropriate alignment and document-specific
		 * spacing.
		 */
		private void writeCell(String value, PDFont font, Color color, float x, float width, boolean rightAligned)
				throws IOException {

			float fontSize = fitFontSize(font, value, receipt ? 11 : BODY_SIZE, width - 16);

			float textWidth = font.getStringWidth(value) / 1000 * fontSize;

			float textX = rightAligned ? x + width - textWidth - 8 : x + 8;

			writeText(content, font, fontSize, color, textX, y - (receipt ? 14 : 16), value);
		}

		/**
		 * Displays a color-coded order status label.
		 */
		private void writeStatusCell(String value, StatusStyle style, float x, float width) throws IOException {

			// Fall back to normal text for very narrow columns.
			if (width <= 28) {

				writeCell(value, BOLD_FONT, style.foreground(), x, width, false);

				return;
			}

			float fontSize = fitFontSize(BOLD_FONT, value, receipt ? 10 : 11, width - 28);

			float textWidth = BOLD_FONT.getStringWidth(value) / 1000 * fontSize;

			float labelWidth = textWidth + 12;
			float labelHeight = receipt ? 16 : 18;

			float labelX = x + 8;
			float labelY = y - (getRowHeight() + labelHeight) / 2;

			fillRectangle(content, style.background(), labelX, labelY, labelWidth, labelHeight);

			writeText(content, BOLD_FONT, fontSize, style.foreground(), labelX + 6,
					labelY + (labelHeight - fontSize) / 2 + 2, value);
		}

		/**
		 * Displays a compact decorative thank-you message at the end of a customer
		 * receipt.
		 */
		private void writeThankYouMessage() throws IOException {

			// Ensure enough space remains above the footer.
			if (y - 65 < 65) {

				startPage();
			}

			float width = pageSize.getWidth();
			float heartSize = 16;

			// Draw a subtle divider.
			fillRectangle(content, SOFT_MINT, MARGIN, y, availableWidth(), 1);

			y -= 8;

			// Draw the decorative heart.
			drawHeart(content, (width - heartSize) / 2, y - heartSize, heartSize, PRIMARY_TEAL);

			y -= 30;

			writeCenteredText(content, BOLD_FONT, 12, DEEP_TEAL, width, y, "Thank you for choosing Sweet Cream Café!");

			y -= 15;

			writeCenteredText(content, BODY_FONT, 10, TEXT_COLOR, width, y, "We hope to see you again soon.");

			y -= 12;
		}

		/**
		 * Calculates column widths using their proportional weights.
		 */
		private float[] calculateWidths(List<Column> columns) {

			float totalWeight = 0;

			for (Column column : columns) {

				totalWeight += column.widthWeight();
			}

			float[] widths = new float[columns.size()];

			for (int i = 0; i < columns.size(); i++) {

				widths[i] = availableWidth() * columns.get(i).widthWeight() / totalWeight;
			}

			return widths;
		}

		/**
		 * Returns the usable page width inside the margins.
		 */
		private float availableWidth() {

			return pageSize.getWidth() - (MARGIN * 2);
		}

		@Override
		public void close() throws IOException {

			if (content != null) {

				content.close();

				content = null;
			}
		}
	}

	/**
	 * Adds consistent branding and page numbers after pagination.
	 */
	private void addFooters(PDDocument document) throws IOException {

		int totalPages = document.getNumberOfPages();

		for (int i = 0; i < totalPages; i++) {

			PDPage page = document.getPage(i);

			float width = page.getMediaBox().getWidth();

			try (PDPageContentStream content = new PDPageContentStream(document, page,
					PDPageContentStream.AppendMode.APPEND, true, true)) {

				fillRectangle(content, PRIMARY_TEAL, MARGIN, 52, width - (MARGIN * 2), 2);

				// Draw a smaller version of the café logo.
				drawCafeLogo(content, MARGIN, 25, FOOTER_LOGO_SIZE, DEEP_TEAL, PRIMARY_TEAL);

				writeText(content, TITLE_FONT, 12, DEEP_TEAL, MARGIN + FOOTER_LOGO_SIZE + 7, 34, "Sweet Cream Café");

				String pageLabel = "Page " + (i + 1) + " of " + totalPages;

				float labelWidth = BODY_FONT.getStringWidth(pageLabel) / 1000 * 9;

				writeText(content, BODY_FONT, 9, TEXT_COLOR, width - MARGIN - labelWidth, 34, pageLabel);
			}
		}
	}

	/**
	 * Draws the shared café logo at the requested position and size.
	 */
	private static void drawCafeLogo(PDPageContentStream content, float x, float y, float size, Color outlineColor,
			Color heartColor) throws IOException {

		float scale = size / CafeLogo.DESIGN_SIZE;

		content.saveGraphicsState();

		try {

			// Convert Java's downward Y-axis to PDF coordinates.
			content.transform(new Matrix(scale, 0, 0, -scale, x, y + size));

			// Configure the shared outline styling.
			content.setStrokingColor(outlineColor);
			content.setLineWidth(CafeLogo.STROKE_WIDTH);
			content.setLineCapStyle(1);
			content.setLineJoinStyle(1);

			// Fill and outline the sweet cream layer.
			content.setNonStrokingColor(CafeLogo.CREAM_COLOR);

			appendVectorPath(content, CafeLogo.getCream());

			content.fillAndStroke();

			// Draw the coffee cup outline.
			appendVectorPath(content, CafeLogo.getOutline());

			content.stroke();

			// Fill the decorative heart.
			content.setNonStrokingColor(heartColor);

			appendVectorPath(content, CafeLogo.getHeart());

			content.fill();

		} finally {

			content.restoreGraphicsState();
		}
	}

	/**
	 * Draws the decorative heart from the shared café logo.
	 */
	private static void drawHeart(PDPageContentStream content, float x, float y, float size, Color color)
			throws IOException {

		Path2D heart = CafeLogo.getHeart();

		var bounds = heart.getBounds2D();

		float scale = size / (float) Math.max(bounds.getWidth(), bounds.getHeight());

		float offsetX = x + (size - (float) bounds.getWidth() * scale) / 2 - (float) bounds.getX() * scale;

		float offsetY = y + (size - (float) bounds.getHeight() * scale) / 2 + (float) bounds.getMaxY() * scale;

		content.saveGraphicsState();

		try {

			content.transform(new Matrix(scale, 0, 0, -scale, offsetX, offsetY));

			content.setNonStrokingColor(color);

			appendVectorPath(content, heart);

			content.fill();

		} finally {

			content.restoreGraphicsState();
		}
	}

	/**
	 * Writes horizontally centered text.
	 */
	private static void writeCenteredText(PDPageContentStream content, PDFont font, float fontSize, Color color,
			float pageWidth, float y, String text) throws IOException {

		fontSize = fitFontSize(font, text, fontSize, pageWidth - MARGIN * 2);

		float textWidth = font.getStringWidth(text) / 1000 * fontSize;

		float x = (pageWidth - textWidth) / 2;

		writeText(content, font, fontSize, color, x, y, text);
	}

	/**
	 * Converts Java vector paths into PDFBox drawing commands. Supports lines,
	 * quadratic curves, cubic curves, and closed paths.
	 */
	private static void appendVectorPath(PDPageContentStream content, Path2D path) throws IOException {

		PathIterator iterator = path.getPathIterator(null);

		float[] coordinates = new float[6];

		float currentX = 0;
		float currentY = 0;

		float startX = 0;
		float startY = 0;

		while (!iterator.isDone()) {

			int segment = iterator.currentSegment(coordinates);

			switch (segment) {

			case PathIterator.SEG_MOVETO -> {

				currentX = coordinates[0];
				currentY = coordinates[1];

				startX = currentX;
				startY = currentY;

				content.moveTo(currentX, currentY);
			}

			case PathIterator.SEG_LINETO -> {

				currentX = coordinates[0];
				currentY = coordinates[1];

				content.lineTo(currentX, currentY);
			}

			case PathIterator.SEG_QUADTO -> {

				// Convert a quadratic curve into a cubic curve.
				float controlX = coordinates[0];
				float controlY = coordinates[1];

				float endX = coordinates[2];
				float endY = coordinates[3];

				float control1X = currentX + (2f / 3f) * (controlX - currentX);

				float control1Y = currentY + (2f / 3f) * (controlY - currentY);

				float control2X = endX + (2f / 3f) * (controlX - endX);

				float control2Y = endY + (2f / 3f) * (controlY - endY);

				content.curveTo(control1X, control1Y, control2X, control2Y, endX, endY);

				currentX = endX;
				currentY = endY;
			}

			case PathIterator.SEG_CUBICTO -> {

				content.curveTo(coordinates[0], coordinates[1], coordinates[2], coordinates[3], coordinates[4],
						coordinates[5]);

				currentX = coordinates[4];
				currentY = coordinates[5];
			}

			case PathIterator.SEG_CLOSE -> {

				content.closePath();

				currentX = startX;
				currentY = startY;
			}

			default -> throw new IllegalArgumentException("Unsupported vector path segment.");
			}

			iterator.next();
		}
	}

	/**
	 * Reduces the font size when necessary to fit available space.
	 */
	private static float fitFontSize(PDFont font, String text, float fontSize, float availableWidth)
			throws IOException {

		float textWidth = font.getStringWidth(text) / 1000 * fontSize;

		if (textWidth > availableWidth && textWidth > 0) {

			return fontSize * Math.max(1, availableWidth) / textWidth;
		}

		return fontSize;
	}

	/**
	 * Draws a filled rectangle using the requested color.
	 */
	private static void fillRectangle(PDPageContentStream content, Color color, float x, float y, float width,
			float height) throws IOException {

		content.setNonStrokingColor(color);

		content.addRect(x, y, width, height);

		content.fill();
	}

	/**
	 * Writes formatted text at the requested page coordinates.
	 */
	private static void writeText(PDPageContentStream content, PDFont font, float fontSize, Color color, float x,
			float y, String text) throws IOException {

		content.setNonStrokingColor(color);

		content.beginText();

		content.setFont(font, fontSize);

		content.newLineAtOffset(x, y);

		content.showText(text);

		content.endText();
	}

	/**
	 * Opens a PDF using the system's default PDF viewer.
	 */
	public void openPdf(Path file) throws IOException {

		if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {

			throw new IOException("Opening PDF documents is not supported.");
		}

		Desktop.getDesktop().open(file.toFile());
	}

	/**
	 * Displays the printer dialog and prints the selected PDF. Returns false when
	 * the employee cancels printing.
	 */
	public boolean printPdf(Path file) throws IOException, PrinterException {

		try (PDDocument document = Loader.loadPDF(file.toFile())) {

			PrinterJob printerJob = PrinterJob.getPrinterJob();

			printerJob.setJobName(file.getFileName().toString());

			printerJob.setPageable(new PDFPageable(document));

			if (!printerJob.printDialog()) {

				return false;
			}

			printerJob.print();

			return true;
		}
	}
}
