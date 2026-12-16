package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.rendering.PDFRenderer;

import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.services.PdfService;
import cafe.services.ReceiptDocumentService;

/**
 * Shared PDF preview, export, and printing dialog for receipts and reports.
 */
public class DocumentOptionsDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

	private static final int PREVIEW_WIDTH = 660;
	private static final float PREVIEW_SCALE = 2.0f;

	private final PdfService pdfService = new PdfService();
	private final DocumentGenerator generator;
	private final String exportFolder;
	private final String filePrefix;

	private Path temporaryPdf;
	private Path savedPdf;

	private final JPanel previewPanel = new JPanel();

	private final JButton viewButton = GuiTheme.createPrimaryButton("View PDF");
	private final JButton saveButton = GuiTheme.createSecondaryButton("Save PDF");
	private final JButton printButton;
	private final JButton closeButton = GuiTheme.createSecondaryButton("Close");
	private final JLabel statusLabel = GuiTheme.createMutedLabel(" ");

	@FunctionalInterface
	public interface DocumentGenerator {

		Path generate(Path destination) throws IOException, SQLException;
	}

	private enum DocumentAction {
		VIEW, SAVE, PRINT
	}

	private DocumentOptionsDialog(Window owner, String documentType, String description, String exportFolder,
			String filePrefix, DocumentGenerator generator) {

		super(owner, documentType + " Preview", ModalityType.APPLICATION_MODAL);

		this.exportFolder = exportFolder;
		this.filePrefix = filePrefix;
		this.generator = generator;

		printButton = GuiTheme.createSecondaryButton("Print " + documentType);

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		JPanel content = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));
		content.setBackground(GuiTheme.PALE_TEAL);
		content.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));
		content.setPreferredSize(new Dimension(780, 730));

		content.add(GuiComponents.createPageHeading(documentType + " Preview", description), BorderLayout.NORTH);

		previewPanel.setLayout(new BoxLayout(previewPanel, BoxLayout.Y_AXIS));
		previewPanel.setBackground(GuiTheme.SOFT_MINT);
		previewPanel.setBorder(GuiTheme.createPadding(GuiTheme.MEDIUM_SPACING));

		JScrollPane scrollPane = new JScrollPane(previewPanel);
		scrollPane.setBorder(BorderFactory.createLineBorder(GuiTheme.BORDER_COLOR));
		scrollPane.getVerticalScrollBar().setUnitIncrement(24);
		scrollPane.getHorizontalScrollBar().setUnitIncrement(24);

		content.add(scrollPane, BorderLayout.CENTER);

		JPanel footer = new JPanel(new BorderLayout(0, GuiTheme.SMALL_SPACING));
		footer.setOpaque(false);
		footer.add(statusLabel, BorderLayout.NORTH);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));
		actions.setOpaque(false);

		actions.add(viewButton);
		actions.add(saveButton);
		actions.add(printButton);
		actions.add(closeButton);

		footer.add(actions, BorderLayout.SOUTH);
		content.add(footer, BorderLayout.SOUTH);

		viewButton.addActionListener(_ -> performAction(DocumentAction.VIEW));
		saveButton.addActionListener(_ -> performAction(DocumentAction.SAVE));
		printButton.addActionListener(_ -> performAction(DocumentAction.PRINT));
		closeButton.addActionListener(_ -> dispose());

		setContentPane(content);
		pack();
		setMinimumSize(new Dimension(600, 450));
		setLocationRelativeTo(owner);

		loadPreview();
	}

	/**
	 * Opens document options for an existing saved order.
	 */
	public static void showReceipt(Window owner, int orderId) {

		ReceiptDocumentService receiptService = new ReceiptDocumentService();

		showDialog(owner, "Receipt", "Review, save, or print the receipt for order #" + orderId + ".", "receipts",
				"Receipt_Order_" + orderId, destination -> receiptService.exportReceipt(orderId, destination));
	}

	/**
	 * Opens document options using a supplied PDF generator.
	 */
	public static void showDialog(Window owner, String documentType, String description, String exportFolder,
			String filePrefix, DocumentGenerator generator) {

		DocumentOptionsDialog dialog = new DocumentOptionsDialog(owner, documentType, description, exportFolder,
				filePrefix, generator);

		dialog.setVisible(true);
	}

	/**
	 * Generates the document and loads its preview in the background.
	 */
	private void loadPreview() {

		setBusy(true);
		statusLabel.setText("Generating PDF preview...");
		showPreviewMessage("Loading document...");

		SwingWorker<List<BufferedImage>, Void> worker = new SwingWorker<>() {

			@Override
			protected List<BufferedImage> doInBackground() throws Exception {

				return renderPages(getDocument());
			}

			@Override
			protected void done() {

				setBusy(false);

				try {

					List<BufferedImage> pages = get();

					displayPages(pages);

					statusLabel.setText(pages.size() + (pages.size() == 1 ? " page" : " pages"));

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					showPreviewMessage("Unable to load preview.");
					showError("The preview operation was interrupted.");

				} catch (ExecutionException exception) {

					showPreviewMessage("Preview unavailable. Try opening the PDF externally.");
					showError(exception.getCause().getMessage());
				}
			}
		};

		worker.execute();
	}

	/**
	 * Renders every PDF page at a consistent width, including landscape pages.
	 */
	private static List<BufferedImage> renderPages(Path file) throws IOException {

		List<BufferedImage> pages = new ArrayList<>();

		try (PDDocument document = Loader.loadPDF(file.toFile())) {

			PDFRenderer renderer = new PDFRenderer(document);

			for (int index = 0; index < document.getNumberOfPages(); index++) {

				PDPage page = document.getPage(index);

				boolean rotated = page.getRotation() == 90 || page.getRotation() == 270;

				float pageWidth = rotated ? page.getCropBox().getHeight() : page.getCropBox().getWidth();

				float scale = (PREVIEW_WIDTH * PREVIEW_SCALE) / pageWidth;

				pages.add(renderer.renderImage(index, scale));
			}
		}

		return pages;
	}

	/**
	 * Displays all rendered pages in a vertically scrollable preview.
	 */
	private void displayPages(List<BufferedImage> pages) {

		previewPanel.removeAll();

		for (BufferedImage page : pages) {

			if (previewPanel.getComponentCount() > 0) {

				previewPanel.add(Box.createVerticalStrut(GuiTheme.MEDIUM_SPACING));
			}

			JLabel pageLabel = new JLabel(createPreviewIcon(page));
			pageLabel.setAlignmentX(CENTER_ALIGNMENT);
			pageLabel.setBorder(BorderFactory.createLineBorder(GuiTheme.BORDER_COLOR));

			previewPanel.add(pageLabel);
		}

		previewPanel.revalidate();
		previewPanel.repaint();
	}

	/**
	 * Displays a high-resolution page at its original preview size.
	 */
	private static Icon createPreviewIcon(BufferedImage page) {

		int width = Math.round(page.getWidth() / PREVIEW_SCALE);
		int height = Math.round(page.getHeight() / PREVIEW_SCALE);

		return new Icon() {

			@Override
			public int getIconWidth() {
				return width;
			}

			@Override
			public int getIconHeight() {
				return height;
			}

			@Override
			public void paintIcon(Component component, Graphics graphics, int x, int y) {

				Graphics2D graphics2D = (Graphics2D) graphics.create();

				try {

					graphics2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
							RenderingHints.VALUE_INTERPOLATION_BICUBIC);

					graphics2D.drawImage(page, x, y, width, height, null);

				} finally {

					graphics2D.dispose();
				}
			}
		};
	}

	/**
	 * Displays loading or error information in the preview area.
	 */
	private void showPreviewMessage(String message) {

		previewPanel.removeAll();

		JLabel label = GuiTheme.createMutedLabel(message);
		label.setAlignmentX(CENTER_ALIGNMENT);
		previewPanel.add(label);

		previewPanel.revalidate();
		previewPanel.repaint();
	}

	/**
	 * Generates the PDF once per dialog session.
	 */
	private Path getDocument() throws IOException, SQLException {

		if (temporaryPdf != null && Files.isRegularFile(temporaryPdf) && Files.size(temporaryPdf) > 0) {

			return temporaryPdf;
		}

		Path destination = Files.createTempFile(filePrefix + "_", ".pdf");
		destination.toFile().deleteOnExit();

		try {

			Path generated = generator.generate(destination);

			if (generated == null || !Files.isRegularFile(generated) || Files.size(generated) == 0) {

				throw new IOException("The PDF could not be generated.");
			}

			temporaryPdf = generated;
			return temporaryPdf;

		} catch (IOException | SQLException | RuntimeException exception) {

			Files.deleteIfExists(destination);
			throw exception;
		}
	}

	/**
	 * Saves the PDF in the designated export folder using an automatic filename.
	 */
	private static Path savePdf(Path document, String exportFolder, String filePrefix) throws IOException {

		Path directory = Path.of("exports", exportFolder).toAbsolutePath();

		Files.createDirectories(directory);

		String fileName = filePrefix + "_" + LocalDateTime.now().format(FILE_DATE);

		Path destination = directory.resolve(fileName + ".pdf");

		int duplicateNumber = 1;

		while (true) {

			try {

				return Files.copy(document, destination);

			} catch (FileAlreadyExistsException exception) {

				destination = directory.resolve(fileName + "_" + duplicateNumber + ".pdf");
				duplicateNumber++;
			}
		}
	}

	/**
	 * Opens, saves, or prints the PDF without blocking the GUI.
	 */
	private void performAction(DocumentAction action) {

		if (action == DocumentAction.SAVE && (savedPdf == null || !Files.isRegularFile(savedPdf))) {

			int confirmation = JOptionPane.showConfirmDialog(this,
					"Save this PDF to the application's " + exportFolder + " folder?\n"
							+ "A filename will be assigned automatically.",
					"Confirm Save", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

			if (confirmation != JOptionPane.YES_OPTION) {

				return;
			}
		}

		setBusy(true);
		statusLabel.setForeground(GuiTheme.MUTED_TEXT);
		statusLabel.setText("Preparing document...");

		SwingWorker<String, Void> worker = new SwingWorker<>() {

			@Override
			protected String doInBackground() throws Exception {

				Path document = getDocument();

				return switch (action) {

				case VIEW -> {

					pdfService.openPdf(document);
					yield "PDF opened in external viewer.";
				}

				case SAVE -> {

					if (savedPdf != null && Files.isRegularFile(savedPdf)) {

						yield "PDF has already been saved.";
					}

					savedPdf = savePdf(document, exportFolder, filePrefix);

					yield "PDF saved successfully.";
				}

				case PRINT -> pdfService.printPdf(document) ? "Document sent to printer." : "Printing cancelled.";
				};
			}

			@Override
			protected void done() {

				setBusy(false);

				try {

					String result = get();

					statusLabel.setText(result);

					if (action == DocumentAction.SAVE) {

						JOptionPane.showMessageDialog(DocumentOptionsDialog.this, result + "\n\nFile:\n" + savedPdf,
								"PDF Saved", JOptionPane.INFORMATION_MESSAGE);
					}

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					showError("The document operation was interrupted.");

				} catch (ExecutionException exception) {

					showError(exception.getCause().getMessage());
				}
			}
		};

		worker.execute();
	}

	/**
	 * Prevents duplicate actions while document processing is in progress.
	 */
	private void setBusy(boolean busy) {

		viewButton.setEnabled(!busy);
		saveButton.setEnabled(!busy);
		printButton.setEnabled(!busy);
		closeButton.setEnabled(!busy);

		setDefaultCloseOperation(busy ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
	}

	private void showError(String message) {

		statusLabel.setForeground(GuiTheme.DANGER);
		statusLabel.setText("Unable to process document.");

		JOptionPane.showMessageDialog(this, message == null || message.isBlank() ? "Please try again." : message,
				"Document Error", JOptionPane.ERROR_MESSAGE);
	}
}
