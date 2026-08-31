package com.example.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class LogoImageTest {

    @Test
    void loadsBundledLogo() {
        LogoImage logo = LogoImage.load();
        assertEquals(1182, logo.getWidth());
        assertEquals(250, logo.getHeight());
    }

    @Test
    void opacityGridSeparatesOpaqueFromTransparent() {
        // 4x4 image, left half fully opaque white, right half fully transparent.
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 2; x++) {
                image.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        float[][] grid = new LogoImage(image).opacityGrid(2, 2);
        assertEquals(1f, grid[0][0]);
        assertEquals(0f, grid[0][1]);
        assertEquals(1f, grid[1][0]);
        assertEquals(0f, grid[1][1]);
    }

    @Test
    void opacityGridAveragesMixedCells() {
        // 2x2 image with a single opaque pixel, downscaled to a 1x1 grid.
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xFFFFFFFF);
        float[][] grid = new LogoImage(image).opacityGrid(1, 1);
        assertEquals(0.25f, grid[0][0], 0.001f);
    }

    @Test
    void bundledLogoValuesStayInRange() {
        float[][] grid = LogoImage.load().opacityGrid(80, 11);
        assertNotNull(grid);
        assertEquals(11, grid.length);
        for (float[] row : grid) {
            assertEquals(80, row.length);
            for (float value : row) {
                assertTrue(value >= 0f && value <= 1f, "Opacity out of range: " + value);
            }
        }
    }
}
