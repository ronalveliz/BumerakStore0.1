package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.entity.OrderItem;
import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PdfServiceTest {
    private final PdfService service = new PdfService();

    @Test
    void generatesGuestProformaWithOrderAmountsAndSpanishFormatting() throws Exception {
        Order order = example();
        byte[] bytes = service.generateInvoice(order);
        Files.createDirectories(Path.of("target"));
        Files.write(Path.of("target/proforma-ejemplo.pdf"), bytes);
        PdfReader reader = new PdfReader(bytes);
        try {
            assertEquals(1, reader.getNumberOfPages());
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(text.contains("PF-000008"));
            assertTrue(text.contains("17/11/2026"));
            assertTrue(text.contains("03:08"));
            assertFalse(text.contains("2026-11-17T"));
            assertTrue(text.contains("cliente@example.com"));
            assertTrue(text.contains("Bumerak Essentials"));
            assertTrue(text.contains("139,84"));
            assertTrue(text.contains("29,99"));
            assertTrue(text.contains("No sustituye a una factura"));
            assertTrue(text.contains("Página 1"));
        } finally { reader.close(); }
    }

    @Test
    void showsRegisteredCustomerAndPreservesTheHistoricalUnitPrice() throws Exception {
        Order order = example();
        order.setGuestEmail(null);
        order.setUser(User.builder().nombre("Lucía Pérez").email("lucia@example.com").build());
        order.getItems().getFirst().getProduct().setPrecio(new BigDecimal("999.99"));
        PdfReader reader = new PdfReader(service.generateInvoice(order));
        try {
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(text.contains("Lucía Pérez"));
            assertTrue(text.contains("lucia@example.com"));
            assertTrue(text.contains("29,99"));
            assertFalse(text.contains("999,99"));
        } finally { reader.close(); }
    }

    @Test
    void repeatsColumnHeadingsAndFootersAcrossLongOrders() throws Exception {
        Order order = example();
        for (int i = 0; i < 100; i++) {
            order.getItems().add(OrderItem.builder()
                    .product(Product.builder().name("Producto de catálogo número " + i + " con descripción larga para comprobar los saltos de línea").build())
                    .cantidad(2).unitPrice(new BigDecimal("10.00")).subtotal(new BigDecimal("20.00")).build());
        }
        order.setTotal(new BigDecimal("2139.84"));
        byte[] bytes = service.generateInvoice(order);
        Files.write(Path.of("target/proforma-ejemplo-multipagina.pdf"), bytes);
        PdfReader reader = new PdfReader(bytes);
        try {
            assertTrue(reader.getNumberOfPages() > 2);
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                String text = extractor.getTextFromPage(page);
                assertTrue(text.contains("PF-000008"));
                assertTrue(text.contains("Página " + page));
            }
            assertTrue(extractor.getTextFromPage(2).contains("PRECIO / UD."));
            assertTrue(extractor.getTextFromPage(reader.getNumberOfPages()).contains("2.139,84"));
        } finally { reader.close(); }
    }

    private Order example() {
        Order order = Order.builder().id(8L).guestEmail("cliente@example.com")
                .currencyCode("EUR")
                .createdAt(LocalDateTime.of(2026, 11, 17, 3, 8))
                .store(Store.builder().name("Bumerak Essentials").build())
                .total(new BigDecimal("139.84")).build();
        String[] names = {"Auriculares Bluetooth", "Smartwatch Deportivo", "Zapatillas Urbanas"};
        String[] prices = {"29.99", "59.90", "49.95"};
        for (int i = 0; i < names.length; i++) {
            order.getItems().add(OrderItem.builder().product(Product.builder().name(names[i]).build())
                    .cantidad(1).unitPrice(new BigDecimal(prices[i])).subtotal(new BigDecimal(prices[i])).build());
        }
        return order;
    }
}
