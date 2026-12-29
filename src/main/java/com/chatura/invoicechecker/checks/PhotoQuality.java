package com.chatura.invoicechecker.checks;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;

import javax.imageio.ImageIO;

/**
 * Tells whether a photo is too blurry to trust.
 * Idea: in a sharp photo, the brightness jumps suddenly from white paper to black ink.
 * In a blurry photo, it changes slowly. So we look for the biggest jumps between neighbours.
 */
public final class PhotoQuality {

    /** Chosen from my test photos: the blurry scan scored 20, the clear ones 64 or more. */
    static final int MIN_SHARPNESS = 40;

    /** Every photo is resized to this width first, so the scores can be compared. */
    private static final int WIDTH = 1000;

    private PhotoQuality() { }

    /** A photo that can't be opened also counts as blurry, so that a person looks at it. */
    public static boolean isBlurry(byte[] photo) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(photo));
            return image == null || sharpness(image) < MIN_SHARPNESS;
        } catch (IOException e) {
            return true;
        }
    }

    /** From 0 (no edges at all) to 255 (pure black next to pure white). */
    static int sharpness(BufferedImage image) {
        int[][] grey = removeSpeckles(toGrey(image));
        int[] howMany = new int[256]; // howMany[40] = number of places where brightness jumps by 40
        int total = 0;
        for (int y = 1; y < grey.length - 2; y++) { // the outermost pixels are skipped, see removeSpeckles
            for (int x = 1; x < grey[0].length - 2; x++) {
                int right = Math.abs(grey[y][x] - grey[y][x + 1]);
                int down = Math.abs(grey[y][x] - grey[y + 1][x]);
                howMany[Math.max(right, down)]++;
                total++;
            }
        }
        // Most of a page is empty paper, so only the strongest 0.5% of the jumps matter.
        if (total == 0) return 0; // too thin to be a page
        int counted = 0;
        for (int jump = 255; jump > 0; jump--) {
            counted += howMany[jump];
            if (counted >= total * 0.005) return jump;
        }
        return 0;
    }

    /** Resizes the photo and turns it into brightness values: 0 is black, 255 is white. */
    private static int[][] toGrey(BufferedImage image) {
        int height = Math.max(1, image.getHeight() * WIDTH / image.getWidth());
        BufferedImage small = new BufferedImage(WIDTH, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, WIDTH, height, null);
        g.dispose();
        int[][] grey = new int[height][WIDTH];
        for (int y = 0; y < height; y++) small.getRaster().getSamples(0, y, WIDTH, 1, 0, grey[y]);
        return grey;
    }

    /** Replaces each pixel with the middle value of its 3 x 3 square. A lone speckle disappears, a real edge stays.
     * The outermost pixels have no full square around them, so they are left at 0. */
    private static int[][] removeSpeckles(int[][] grey) {
        int[][] clean = new int[grey.length][grey[0].length];
        int[] square = new int[9];
        for (int y = 1; y < grey.length - 1; y++) {
            for (int x = 1; x < grey[0].length - 1; x++) {
                int n = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) square[n++] = grey[y + dy][x + dx];
                }
                Arrays.sort(square);
                clean[y][x] = square[4];
            }
        }
        return clean;
    }
}
