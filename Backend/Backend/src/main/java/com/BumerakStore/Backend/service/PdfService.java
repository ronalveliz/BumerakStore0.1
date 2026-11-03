package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Order;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;

@Service
public class PdfService {
    public byte[] generateInvoice(Order order) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            // Título
            Font fontTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
            Paragraph title = new Paragraph("PROFORMA DE VENTA", fontTitle);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph(" ")); // Espacio

            // Datos del pedido
            document.add(new Paragraph("Pedido #: " + order.getId()));
            document.add(new Paragraph("Cliente: " + (order.getGuestEmail() != null ? order.getGuestEmail() : order.getUser().getEmail())));
            document.add(new Paragraph("Fecha: " + order.getCreatedAt()));
            document.add(new Paragraph(" "));

            // Tabla de productos
            Table table = new Table(3);
            table.addCell("Producto");
            table.addCell("Cantidad");
            table.addCell("Subtotal");

            order.getItems().forEach(item -> {
                table.addCell(item.getProduct().getName());
                table.addCell(String.valueOf(item.getCantidad()));
                table.addCell("€" + item.getSubtotal());
            });

            document.add(table);
            document.add(new Paragraph(" "));

            // Total
            Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
            Paragraph total = new Paragraph("TOTAL: €" + order.getTotal(), fontBold);
            total.setAlignment(Element.ALIGN_RIGHT);
            document.add(total);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar PDF", e);
        }
    }
}