package cafe.gui;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.Icon;

import cafe.logging.ApplicationLogger;
import cafe.models.MenuItem;

/**
 * Loads and caches illustrated menu resources from the application classpath.
 */
public final class MenuImages {

	private static final String ROOT = "/resources/menu-images/";
	private static final Map<String, Icon> CACHE = new HashMap<>();

	private MenuImages() {
	}

	/**
	 * Retrieves the illustration associated with a menu category.
	 */
	public static Icon getCategoryImage(String category, int size) {

		String folder = toFileName(category);

		return loadImage(ROOT + folder + "/category_" + folder + ".png", size);
	}

	/**
	 * Retrieves a product illustration or its category illustration when a
	 * dedicated product image is unavailable.
	 */
	public static Icon getProductImage(MenuItem item, int size) {

		String category = toFileName(item.getCategory());
		String path = ROOT + category + "/" + toFileName(item.getName()) + ".png";

		if (MenuImages.class.getResource(path) == null) {

			return getCategoryImage(item.getCategory(), size);
		}

		return loadImage(path, size);
	}

	/**
	 * Loads, resizes, and caches an image while preserving its proportions.
	 */
	private static synchronized Icon loadImage(String path, int size) {

		String key = path + "#" + size;
		Icon cached = CACHE.get(key);

		if (cached != null) {

			return cached;
		}

		URL resource = MenuImages.class.getResource(path);

		Icon icon = GuiIcons.createIcon(GuiIcons.Type.MENU, Math.min(size, 64), GuiTheme.PRIMARY_TEAL);

		if (resource != null) {

			try {

				BufferedImage original = ImageIO.read(resource);

				if (original != null) {

					icon = new MenuImageIcon(original, size);
				}

			} catch (IOException exception) {

				ApplicationLogger.warning("Unable to load menu illustration: " + path);
			}
		}

		CACHE.put(key, icon);

		return icon;
	}

	/**
	 * Renders menu images with high-quality, display-aware scaling.
	 */
	private static final class MenuImageIcon implements Icon {

	    private final BufferedImage original;
	    private final int size;

	    private final Map<Integer, BufferedImage> scaledImages = new HashMap<>();

	    private MenuImageIcon(BufferedImage original, int size) {

	        this.original = original;
	        this.size = size;
	    }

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

	            // Account for high-resolution display scaling.
	            double scale = Math.max(
	                    Math.abs(g.getTransform().getScaleX()),
	                    Math.abs(g.getTransform().getScaleY()));

	            int pixels = Math.max(1, (int) Math.ceil(size * scale));

	            BufferedImage image = scaledImages.computeIfAbsent(
	                    pixels, this::createScaledImage);

	            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
	                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);

	            g.drawImage(image, x, y, size, size, component);

	        } finally {

	            g.dispose();
	        }
	    }

	    /**
	     * Progressively reduces image dimensions to preserve thumbnail quality.
	     */
	    private BufferedImage createScaledImage(int pixels) {

	        double ratio = Math.min(
	                (double) pixels / original.getWidth(),
	                (double) pixels / original.getHeight());

	        int targetWidth = Math.max(1,
	                (int) Math.round(original.getWidth() * ratio));

	        int targetHeight = Math.max(1,
	                (int) Math.round(original.getHeight() * ratio));

	        BufferedImage image = original;

	        while (image.getWidth() > targetWidth * 2
	                || image.getHeight() > targetHeight * 2) {

	            image = resize(image,
	                    Math.max(targetWidth, image.getWidth() / 2),
	                    Math.max(targetHeight, image.getHeight() / 2));
	        }

	        image = resize(image, targetWidth, targetHeight);

	        // Center the image while preserving its transparent background.
	        BufferedImage canvas = new BufferedImage(
	                pixels, pixels, BufferedImage.TYPE_INT_ARGB_PRE);

	        Graphics2D g = canvas.createGraphics();

	        try {

	            g.drawImage(image,
	                    (pixels - targetWidth) / 2,
	                    (pixels - targetHeight) / 2,
	                    null);

	        } finally {

	            g.dispose();
	        }

	        return canvas;
	    }

	    /**
	     * Resizes an image using high-quality interpolation.
	     */
	    private BufferedImage resize(BufferedImage source, int width, int height) {

	        BufferedImage resized = new BufferedImage(
	                width, height, BufferedImage.TYPE_INT_ARGB_PRE);

	        Graphics2D g = resized.createGraphics();

	        try {

	            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
	                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);

	            g.setRenderingHint(RenderingHints.KEY_RENDERING,
	                    RenderingHints.VALUE_RENDER_QUALITY);

	            g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
	                    RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

	            g.drawImage(source, 0, 0, width, height, null);

	        } finally {

	            g.dispose();
	        }

	        return resized;
	    }
	}

	/**
	 * Converts category and product names into resource filenames.
	 */
	private static String toFileName(String value) {

		return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
	}
}
