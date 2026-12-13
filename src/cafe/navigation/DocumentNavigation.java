package cafe.navigation;

import java.awt.print.PrinterException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

import cafe.services.PdfService;

/**
 * Provides reusable document navigation for reports and receipts. Supports
 * temporary previews, permanent exports, and printing.
 */
public class DocumentNavigation {

	private final PdfService pdfService = new PdfService();

	private static final Path EXPORT_DIRECTORY = Path.of("exports");

	private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

	/**
	 * Defines a document generation operation that accepts a destination path.
	 */
	@FunctionalInterface
	public interface DocumentGenerator {

		Path generate(Path destination) throws IOException;
	}

	/**
	 * Displays document options and processes employee selections.
	 */
	public void start(Scanner scanner, String documentType, String returnLabel, String exportFolder, String filePrefix,
			DocumentGenerator generator) {

		ConsoleNav navigation = new ConsoleNav(documentType.toUpperCase() + " OPTIONS", null, returnLabel, "View PDF",
				"Save PDF", "Print " + documentType);

		Path temporaryFile = null;
		Path savedFile = null;

		navigation.display();

		String choice;

		do {

			choice = navigation.getSelection(scanner);

			if (choice.equals("0")) {
				break;
			}

			try {

				// Generate the document only when requested.
				if (temporaryFile == null || !Files.exists(temporaryFile)) {

					temporaryFile = createTemporaryPdf(filePrefix, generator);
				}

				switch (choice) {

				case "1":

					pdfService.openPdf(temporaryFile);

					System.out.println("Opening PDF preview...");

					break;

				case "2":

					// Avoid creating duplicate permanent exports.
					if (savedFile == null || !Files.exists(savedFile)) {

						savedFile = savePdf(temporaryFile, exportFolder, filePrefix);

						System.out.println("PDF saved successfully.");

					} else {

						System.out.println("PDF has already been saved.");
					}

					System.out.println("File: " + savedFile);

					break;

				case "3":

					if (pdfService.printPdf(temporaryFile)) {

						System.out.println("Document submitted for printing.");

					} else {

						System.out.println("Printing cancelled.");
					}

					break;
				}

			} catch (IOException | PrinterException e) {

				System.out.println("Unable to process document: " + e.getMessage());
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Creates a temporary PDF for viewing or printing. Temporary files are
	 * scheduled for deletion when Java exits.
	 */
	private Path createTemporaryPdf(String filePrefix, DocumentGenerator generator) throws IOException {

		Path temporaryFile = Files.createTempFile(filePrefix + "_", ".pdf");

		temporaryFile.toFile().deleteOnExit();

		return generator.generate(temporaryFile);
	}

	/**
	 * Copies the generated PDF into the permanent export directory. Uses a
	 * timestamp to prevent overwriting existing documents.
	 */
	private Path savePdf(Path source, String exportFolder, String filePrefix) throws IOException {

		Path directory = EXPORT_DIRECTORY.resolve(exportFolder).toAbsolutePath();

		Files.createDirectories(directory);

		String timestamp = LocalDateTime.now().format(FILE_DATE_FORMAT);

		String fileName = filePrefix + "_" + timestamp;

		Path destination = directory.resolve(fileName + ".pdf");

		int duplicateNumber = 1;

		while (Files.exists(destination)) {

			destination = directory.resolve(fileName + "_" + duplicateNumber + ".pdf");

			duplicateNumber++;
		}

		return Files.copy(source, destination);
	}
}
