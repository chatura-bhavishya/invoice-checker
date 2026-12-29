package com.chatura.invoicechecker.checks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class PhotoQualityTest {

    private static byte[] sample(String name) throws IOException {
        return Files.readAllBytes(Path.of("sample-invoices", name));
    }

    @Test
    void blurryScanIsCaught() throws IOException {
        assertTrue(PhotoQuality.isBlurry(sample("03-blurry-stained-scan.jpg")));
    }

    @Test
    void clearButTiltedPhotoIsFine() throws IOException {
        assertFalse(PhotoQuality.isBlurry(sample("02-tilted-phone-photo.jpg")));
    }

    @Test
    void unreadableFileNeedsALook() {
        assertTrue(PhotoQuality.isBlurry(new byte[] {1, 2, 3}));
    }
}
