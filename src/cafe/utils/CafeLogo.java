package cafe.utils;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.Icon;

/**
 * Defines the shared Sweet Cream Café vector logo for PDF documents and
 * graphical user interfaces.
 */
public final class CafeLogo {

	public static final float DESIGN_SIZE = 110f;
	public static final float STROKE_WIDTH = 2.8f;

	public static final Color CREAM_COLOR = new Color(0xD5EEEB);

	private static final Path2D.Float OUTLINE = createOutline();
	private static final Path2D.Float HEART = createHeart();
	private static final Path2D.Float CREAM = createCream();

	private CafeLogo() {
		// Utility class.
	}

	/**
	 * Creates the coffee cup, handle, saucer, and steam.
	 */
	private static Path2D.Float createOutline() {

		Path2D.Float path = new Path2D.Float();

		// Coffee cup.
		path.moveTo(23, 44);
		path.lineTo(76, 44);
		path.lineTo(76, 64);
		path.curveTo(76, 95, 23, 95, 23, 64);
		path.closePath();

		// Cup handle.
		path.moveTo(76, 49);
		path.lineTo(83, 49);
		path.curveTo(102, 49, 99, 75, 75, 75);

		// Saucer.
		path.moveTo(15, 94);
		path.quadTo(50, 104, 88, 94);

		// Shortened steam above the sweet cream.
		for (int x = 35; x <= 65; x += 15) {

			path.moveTo(x, 20);
			path.curveTo(x - 9, 14, x + 9, 10, x, 3);
		}

		return path;
	}

	/**
	 * Creates a low, softly rounded layer of sweet cream.
	 */
	private static Path2D.Float createCream() {

		Path2D.Float path = new Path2D.Float();

		path.moveTo(23, 44);

		// Left rounded cream layer.
		path.curveTo(20, 37, 27, 31, 35, 33);

		// Soft central peak.
		path.curveTo(40, 22, 55, 22, 61, 32);

		// Right rounded cream layer.
		path.curveTo(69, 28, 80, 35, 76, 44);

		path.closePath();

		return path;
	}

	/**
	 * Creates the decorative heart inside the cup.
	 */
	private static Path2D.Float createHeart() {

		Path2D.Float path = new Path2D.Float();

		path.moveTo(50, 75);
		path.curveTo(44, 70, 34, 63, 40, 57);
		path.quadTo(45, 52, 50, 60);
		path.quadTo(55, 52, 60, 57);
		path.curveTo(66, 63, 56, 70, 50, 75);
		path.closePath();

		return path;
	}

	/**
	 * Returns a copy of the logo outline for external rendering.
	 */
	public static Path2D getOutline() {

		return (Path2D) OUTLINE.clone();
	}

	/**
	 * Returns a copy of the decorative heart.
	 */
	public static Path2D getHeart() {

		return (Path2D) HEART.clone();
	}

	/**
	 * Returns a copy of the sweet cream layer.
	 */
	public static Path2D getCream() {

		return (Path2D) CREAM.clone();
	}

	/**
	 * Draws the vector logo using Java's graphics system.
	 */
	public static void draw(Graphics2D graphics, float x, float y, float size, Color outlineColor, Color heartColor) {

		Graphics2D canvas = (Graphics2D) graphics.create();

		try {

			// Enable smooth rendering.
			canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			// Position and scale the shared vector design.
			canvas.translate(x, y);

			float scale = size / DESIGN_SIZE;

			canvas.scale(scale, scale);

			canvas.setStroke(new BasicStroke(STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

			// Fill the sweet cream layer.
			canvas.setColor(CREAM_COLOR);
			canvas.fill(CREAM);

			// Draw the cream and coffee cup outlines.
			canvas.setColor(outlineColor);
			canvas.draw(CREAM);
			canvas.draw(OUTLINE);

			// Fill the decorative heart.
			canvas.setColor(heartColor);
			canvas.fill(HEART);

		} finally {

			canvas.dispose();
		}
	}

	/**
	 * Creates a scalable Swing icon for graphical components.
	 */
	public static Icon createIcon(int size, Color outlineColor, Color heartColor) {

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

				CafeLogo.draw((Graphics2D) graphics, x, y, size, outlineColor, heartColor);
			}
		};
	}
}
