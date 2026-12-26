package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.entity.OrderItem;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Currency;

@Service
public class PdfService {
    private static final Color NAVY = new Color(12, 43, 82);
    private static final Color BLUE = new Color(0, 91, 211);
    private static final Color ORANGE = new Color(255, 138, 0);
    private static final Color MUTED = new Color(100, 123, 153);
    private static final Color LIGHT = new Color(240, 246, 254);
    private static final Color BORDER = new Color(219, 229, 243);
    private static final Locale SPANISH = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm", SPANISH);

    public byte[] generateInvoice(Order order) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 44, 44, 42, 62);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            boolean cart = order.getId() == null;
            String reference = cart ? "Carrito" : String.format(Locale.ROOT, "PF-%06d", order.getId());
            writer.setPageEvent(new Footer(reference));
            document.addTitle("Proforma " + reference + " | Bumerak");
            document.addAuthor("Bumerak");
            document.addSubject("Resumen de productos e importes del pedido");
            document.open();

            PdfPTable header = table(2, 58, 42);
            PdfPCell brand = cell(NAVY, 22);
            brand.addElement(text("Bumerak", 29, true, Color.WHITE));
            brand.addElement(text("TU MARKETPLACE DE CONFIANZA", 8, false, new Color(187, 214, 248)));
            header.addCell(brand);
            PdfPCell documentInfo = cell(NAVY, 22);
            Paragraph title = text("PROFORMA", 19, true, Color.WHITE);
            title.setAlignment(Element.ALIGN_RIGHT);
            documentInfo.addElement(title);
            Paragraph ref = text(reference, 11, false, new Color(187, 214, 248));
            ref.setAlignment(Element.ALIGN_RIGHT);
            documentInfo.addElement(ref);
            header.addCell(documentInfo);
            header.setSpacingAfter(0);
            document.add(header);
            PdfPTable accent = table(1, 1);
            PdfPCell line = cell(ORANGE, 0);
            line.setFixedHeight(4);
            accent.addCell(line);
            accent.setSpacingAfter(24);
            document.add(accent);

            PdfPTable metadata = table(3, 35, 40, 25);
            metadata.addCell(info(cart ? "ORIGEN" : "PEDIDO", cart ? "Carrito" : "#" + order.getId()));
            metadata.addCell(info("FECHA DE EMISIÓN", order.getCreatedAt() == null ? "No disponible" : DATE.format(order.getCreatedAt())));
            Currency orderCurrency = Currency.getInstance(order.getCurrencyCode());
            metadata.addCell(info("MONEDA", orderCurrency.getCurrencyCode() + " · " + orderCurrency.getDisplayName(SPANISH)));
            metadata.setSpacingAfter(22);
            document.add(metadata);

            PdfPTable parties = table(2, 1, 1);
            PdfPCell seller = cell(LIGHT, 17);
            seller.addElement(text("TIENDA", 8, true, BLUE));
            seller.addElement(text(order.getStore() == null ? "Tienda no disponible" : order.getStore().getName(), 13, true, NAVY));
            seller.addElement(text("Venta a través de Bumerak", 9, false, MUTED));
            seller.setPaddingRight(22);
            parties.addCell(seller);
            PdfPCell customer = cell(LIGHT, 17);
            customer.addElement(text("CLIENTE", 8, true, BLUE));
            boolean guest = order.getGuestEmail() != null && !order.getGuestEmail().isBlank();
            String email = guest ? order.getGuestEmail() : order.getUser() == null ? "No disponible" : order.getUser().getEmail();
            String name = guest ? (cart ? "Invitado" : "Compra como invitado")
                    : order.getUser() == null ? "Cliente" : order.getUser().getNombre();
            customer.addElement(text(name, 13, true, NAVY));
            customer.addElement(text(email, 9, false, MUTED));
            parties.addCell(customer);
            parties.setSpacingAfter(25);
            document.add(parties);

            Paragraph heading = text(cart ? "Detalle del carrito" : "Detalle del pedido", 15, true, NAVY);
            heading.setSpacingAfter(12);
            document.add(heading);
            PdfPTable products = table(4, 49, 12, 19, 20);
            products.setHeaderRows(1);
            products.setSplitLate(false);
            String[] headings = {"PRODUCTO", "UDS.", "PRECIO / UD.", "IMPORTE"};
            for (int i = 0; i < headings.length; i++) {
                products.addCell(value(headings[i], NAVY, Color.WHITE, true, i == 0 ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT));
            }
            int row = 0;
            for (OrderItem item : order.getItems()) {
                Color background = row++ % 2 == 0 ? Color.WHITE : LIGHT;
                products.addCell(value(item.getProduct() == null ? "Producto no disponible" : item.getProduct().getName(), background, NAVY, false, Element.ALIGN_LEFT));
                products.addCell(value(String.valueOf(item.getCantidad()), background, NAVY, false, Element.ALIGN_RIGHT));
                products.addCell(value(money(item.getUnitPrice(), orderCurrency), background, MUTED, false, Element.ALIGN_RIGHT));
                products.addCell(value(money(item.getSubtotal(), orderCurrency), background, NAVY, true, Element.ALIGN_RIGHT));
            }
            products.setSpacingAfter(22);
            document.add(products);

            PdfPTable summary = table(2, 53, 47);
            summary.setKeepTogether(true);
            PdfPCell note = cell(Color.WHITE, 0);
            note.setPaddingRight(25);
            note.addElement(text("Gracias por elegir Bumerak.", 11, true, NAVY));
            note.addElement(text(cart ? "Consulta los precios y la disponibilidad al crear el pedido."
                    : "Conserva esta proforma como referencia de los productos e importes de tu pedido.", 9, false, MUTED));
            summary.addCell(note);
            PdfPTable total = table(2, 43, 57);
            total.addCell(value("TOTAL", BLUE, Color.WHITE, true, Element.ALIGN_LEFT));
            PdfPCell totalAmount = value(money(order.getTotal(), orderCurrency), BLUE, Color.WHITE, true, Element.ALIGN_RIGHT);
            totalAmount.setPhrase(new Phrase(money(order.getTotal(), orderCurrency), font(16, true, Color.WHITE)));
            total.addCell(totalAmount);
            PdfPCell totalContainer = cell(Color.WHITE, 0);
            totalContainer.addElement(total);
            Paragraph currency = text("Moneda: " + orderCurrency.getCurrencyCode(), 8, false, MUTED);
            currency.setAlignment(Element.ALIGN_RIGHT);
            totalContainer.addElement(currency);
            summary.addCell(totalContainer);
            summary.setSpacingAfter(28);
            document.add(summary);

            PdfPTable disclaimer = table(1, 1);
            PdfPCell disclaimerCell = cell(LIGHT, 14);
            disclaimerCell.addElement(text("DOCUMENTO PROFORMA", 8, true, BLUE));
            disclaimerCell.addElement(text(cart ? "Proforma del carrito sin pedido asociado. No acredita un pago."
                    : "Documento informativo del pedido. No sustituye a una factura ni acredita el pago.", 9, false, MUTED));
            disclaimer.addCell(disclaimerCell);
            disclaimer.setKeepTogether(true);
            document.add(disclaimer);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Error al generar la proforma PDF", e);
        }
    }

    private static String money(BigDecimal amount, Currency currency) {
        NumberFormat format = NumberFormat.getCurrencyInstance(SPANISH);
        format.setCurrency(currency);
        format.setMinimumFractionDigits(currency.getDefaultFractionDigits());
        format.setMaximumFractionDigits(currency.getDefaultFractionDigits());
        return amount == null ? "—" : format.format(amount);
    }

    private static Font font(float size, boolean bold, Color color) {
        return FontFactory.getFont(bold ? FontFactory.HELVETICA_BOLD : FontFactory.HELVETICA, size, color);
    }

    private static Paragraph text(String value, float size, boolean bold, Color color) {
        Paragraph paragraph = new Paragraph(value == null || value.isBlank() ? "No disponible" : value, font(size, bold, color));
        paragraph.setLeading(size * 1.5f);
        paragraph.setSpacingAfter(4);
        return paragraph;
    }

    private static PdfPTable table(int columns, float... widths) throws com.lowagie.text.DocumentException {
        PdfPTable table = new PdfPTable(columns);
        table.setWidthPercentage(100);
        table.setWidths(widths);
        return table;
    }

    private static PdfPCell cell(Color background, float padding) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBackgroundColor(background);
        cell.setPadding(padding);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        return cell;
    }

    private static PdfPCell info(String label, String value) {
        PdfPCell cell = cell(Color.WHITE, 0);
        cell.addElement(text(label, 8, true, MUTED));
        cell.addElement(text(value, 11, true, NAVY));
        return cell;
    }

    private static PdfPCell value(String content, Color background, Color color, boolean bold, int alignment) {
        PdfPCell cell = cell(background, 12);
        cell.setPhrase(new Phrase(content, font(9, bold, color)));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(BORDER);
        cell.setBorderWidth(0.5f);
        return cell;
    }

    private static class Footer extends PdfPageEventHelper {
        private final String reference;
        private Footer(String reference) { this.reference = reference; }
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            canvas.setColorStroke(BORDER);
            canvas.moveTo(document.left(), 44);
            canvas.lineTo(document.right(), 44);
            canvas.stroke();
            com.lowagie.text.pdf.ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase("Bumerak  ·  " + reference, font(8, false, MUTED)), document.left(), 30, 0);
            com.lowagie.text.pdf.ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), font(8, false, MUTED)), document.right(), 30, 0);
        }
    }
}
