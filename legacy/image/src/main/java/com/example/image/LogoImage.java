package com.example.image;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/**
 * Provides pixel-level access to the bundled Gradle logo, exposing its alpha
 * channel as a downscaled opacity grid.
 */
public final class LogoImage {

    private static final String RESOURCE = "/gradle-logo.png";

    private final BufferedImage image;

    public LogoImage(BufferedImage image) {
        this.image = image;
    }

    /**
     * Loads the Gradle logo bundled with this library.
     */
    public static LogoImage load() {
        try (InputStream in = LogoImage.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing bundled resource " + RESOURCE);
            }
            return new LogoImage(ImageIO.read(in));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + RESOURCE, e);
        }
    }

    public int getWidth() {
        return image.getWidth();
    }

    public int getHeight() {
        return image.getHeight();
    }

    /**
     * Downscales the image's alpha channel to a {@code rows x cols} grid by
     * box-averaging, returning opacity values in {@code [0, 1]}.
     */
    public float[][] opacityGrid(int cols, int rows) {
        if (cols <= 0 || rows <= 0) {
            throw new IllegalArgumentException("Grid dimensions must be positive: " + cols + "x" + rows);
        }
        int width = image.getWidth();
        int height = image.getHeight();
        float[][] grid = new float[rows][cols];
        for (int r = 0; r < rows; r++) {
            int y0 = r * height / rows;
            int y1 = Math.max(y0 + 1, (r + 1) * height / rows);
            for (int c = 0; c < cols; c++) {
                int x0 = c * width / cols;
                int x1 = Math.max(x0 + 1, (c + 1) * width / cols);
                long sum = 0;
                for (int y = y0; y < y1 && y < height; y++) {
                    for (int x = x0; x < x1 && x < width; x++) {
                        sum += image.getRGB(x, y) >>> 24;
                    }
                }
                int samples = (Math.min(y1, height) - y0) * (Math.min(x1, width) - x0);
                grid[r][c] = samples == 0 ? 0f : sum / (samples * 255f);
            }
        }
        return grid;
    }
}
