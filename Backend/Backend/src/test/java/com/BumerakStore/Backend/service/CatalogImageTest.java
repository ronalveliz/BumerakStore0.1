package com.BumerakStore.Backend.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

class CatalogImageTest {
    private byte[] sample(String format, int width, int height) throws IOException {
        var output = new ByteArrayOutputStream();
        var image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY);
        if (!ImageIO.write(image, format, output)) throw new AssertionError(format);
        return output.toByteArray();
    }

    private void reject(byte[] data) throws IOException {
        try {
            CatalogImage.read(new ByteArrayInputStream(data));
            throw new AssertionError("Se aceptó una entrada inválida");
        } catch (IOException expected) {
            // Expected validation failure.
        }
    }

    @Test
    void acceptsPhotosAndDropsTrailingData() throws IOException {
        for (String format : new String[]{"jpg", "png"}) {
            byte[] data = sample(format, 5, 3);
            var result = CatalogImage.read(new ByteArrayInputStream(Arrays.copyOf(data, data.length + 4096)));
            if (!format.equals(result.extension()) || result.bytes().length >= data.length + 4096
                    || ImageIO.read(new ByteArrayInputStream(result.bytes())).getWidth() != 5) {
                throw new AssertionError(format);
            }
        }
    }

    @Test
    void rejectsInvalidContent() throws IOException {
        reject(new byte[0]);
        reject("texto".getBytes());
        reject(sample("gif", 5, 3));
        reject(Arrays.copyOf(sample("png", 5, 3), 24));
    }

    @Test
    void enforcesLimits() throws IOException {
        reject(Arrays.copyOf(sample("png", 5, 3), CatalogImage.MAX_BYTES + 1));
        reject(sample("png", 5000, 2501));
    }
}
