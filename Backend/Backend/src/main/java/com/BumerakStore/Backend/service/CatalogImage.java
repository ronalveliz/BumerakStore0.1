package com.BumerakStore.Backend.service;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

record CatalogImage(String extension, byte[] bytes) {
    static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 12_500_000;

    static CatalogImage read(InputStream source) throws IOException {
        byte[] data = source.readNBytes(MAX_BYTES + 1);
        if (data.length > MAX_BYTES) throw new IOException("Imagen demasiado grande");
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Imagen desconocida");
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                boolean jpeg = "JPEG".equalsIgnoreCase(format);
                if (!jpeg && !"PNG".equalsIgnoreCase(format)) throw new IOException("Formato no permitido");
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_PIXELS) {
                    throw new IOException("Dimensiones no permitidas");
                }
                boolean[] warning = {false};
                reader.addIIOReadWarningListener((r, message) -> warning[0] = true);
                BufferedImage image = reader.read(0);
                if (warning[0]) throw new IOException("Imagen dañada");
                // Encode pixels only. Never copy the uploaded metadata or trailing bytes.
                var output = new ByteArrayOutputStream();
                if (!ImageIO.write(image, format, output) || output.size() > MAX_BYTES) {
                    throw new IOException("No se pudo normalizar la imagen dentro del límite");
                }
                return new CatalogImage(jpeg ? "jpg" : "png", output.toByteArray());
            } finally {
                reader.dispose();
            }
        } catch (RuntimeException ex) {
            throw new IOException("Imagen no válida", ex);
        }
    }
}
