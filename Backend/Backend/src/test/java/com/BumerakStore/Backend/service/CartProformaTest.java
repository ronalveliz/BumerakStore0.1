package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.controller.CartController;
import com.BumerakStore.Backend.domain.entity.CartItem;
import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.StoreStatus;
import com.BumerakStore.Backend.exception.GlobalExceptionHandler;
import com.BumerakStore.Backend.exception.StoreSenderNotConfiguredException;
import com.BumerakStore.Backend.mapper.CartMapper;
import com.BumerakStore.Backend.repository.CartItemRepository;
import com.BumerakStore.Backend.repository.ProductRepository;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CartProformaTest {
    @Test
    void usesTheSenderAuthorizedForTheStore() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        MockEnvironment environment = new MockEnvironment().withProperty("SMTP_STORE_FROM_2", "ventas@example.test");
        EmailService email = new EmailService(sender, environment, mock(StoreGmailService.class));
        ReflectionTestUtils.setField(email, "from", "proformas@example.test");

        email.sendCartProforma("cliente@example.test", 2L, "ventas@example.test", new byte[]{1});

        assertEquals("ventas@example.test", message.getFrom()[0].toString());
        assertEquals("ventas@example.test", message.getReplyTo()[0].toString());
        verify(sender).createMimeMessage();
        verify(sender).send(message);
        assertThrows(StoreSenderNotConfiguredException.class,
                () -> email.sendCartProforma("cliente@example.test", 3L, "ventas@example.test", new byte[]{1}));
        verifyNoMoreInteractions(sender);
    }

    @Test
    void quotesGuestProductsInTheirStoreCurrenciesAndLimitsRepeatEmails() throws Exception {
        Store peru = Store.builder().id(1L).currencyCode("PEN").status(StoreStatus.ACTIVE)
                .contactEmail("peru@example.test").build();
        Store mexico = Store.builder().id(2L).currencyCode("MXN").status(StoreStatus.ACTIVE)
                .contactEmail("mexico@example.test").build();
        Product first = Product.builder().id(11L).store(peru).currencyCode("PEN").precio(new BigDecimal("10.00")).build();
        Product second = Product.builder().id(22L).store(mexico).currencyCode("MXN").precio(new BigDecimal("50.00")).build();
        ProductRepository products = mock(ProductRepository.class);
        when(products.findAllById(any())).thenReturn(List.of(first, second));
        ShoppingCartRepository carts = mock(ShoppingCartRepository.class);
        StoreAccessService access = mock(StoreAccessService.class);
        PdfService pdf = mock(PdfService.class);
        byte[] pen = {1};
        byte[] mxn = {2};
        when(pdf.generateInvoice(any(Order.class))).thenReturn(pen, mxn);
        CartService service = new CartService(carts, products, mock(CartItemRepository.class),
                access, new CartMapper(), pdf);
        EmailService email = mock(EmailService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new CartController(service, email, new GuestProformaRateLimit()))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String body = """
                {"email":"invitado@example.test","items":[{"productId":11,"cantidad":2},{"productId":22,"cantidad":1}]}
                """;

        mvc.perform(post("/api/cart/guest/proforma").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/cart/guest/proforma").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isTooManyRequests());

        ArgumentCaptor<Order> previews = ArgumentCaptor.forClass(Order.class);
        verify(pdf, times(2)).generateInvoice(previews.capture());
        assertEquals(List.of("PEN", "MXN"), previews.getAllValues().stream().map(Order::getCurrencyCode).toList());
        assertEquals(List.of(new BigDecimal("20.00"), new BigDecimal("50.00")),
                previews.getAllValues().stream().map(Order::getTotal).toList());
        verify(email).sendCartProforma("invitado@example.test", peru.getId(), peru.getContactEmail(), pen);
        verify(email).sendCartProforma("invitado@example.test", mexico.getId(), mexico.getContactEmail(), mxn);
        verifyNoMoreInteractions(email);
        verifyNoInteractions(carts, access);
    }

    @Test
    void sendsCartPdfToAccountEmailAndReportsSmtpFailure() throws Exception {
        User user = User.builder().id(1L).email("cliente@example.test").build();
        Store store = Store.builder().id(2L).currencyCode("PEN").contactEmail("tienda@example.test").build();
        Product product = Product.builder().store(store).currencyCode("PEN")
                .precio(new BigDecimal("12.50")).build();
        ShoppingCart cart = ShoppingCart.builder().items(List.of(
                CartItem.builder().product(product).cantidad(2).build())).build();
        ShoppingCartRepository carts = mock(ShoppingCartRepository.class);
        when(carts.findByUserId(user.getId())).thenReturn(Optional.of(cart));
        StoreAccessService access = mock(StoreAccessService.class);
        when(access.getCurrentUser()).thenReturn(user);
        PdfService pdf = mock(PdfService.class);
        byte[] attachment = {1, 2, 3};
        when(pdf.generateInvoice(any(Order.class))).thenReturn(attachment);
        ProductRepository products = mock(ProductRepository.class);
        CartItemRepository cartItems = mock(CartItemRepository.class);
        CartService service = new CartService(carts, products, cartItems, access, new CartMapper(), pdf);
        EmailService email = mock(EmailService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new CartController(service, email, new GuestProformaRateLimit()))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        mvc.perform(post("/api/cart/proforma")).andExpect(status().isNoContent());
        verify(email).sendCartProforma(user.getEmail(), store.getId(), store.getContactEmail(), attachment);
        ArgumentCaptor<Order> preview = ArgumentCaptor.forClass(Order.class);
        verify(pdf).generateInvoice(preview.capture());
        assertNull(preview.getValue().getId());
        assertEquals("PEN", preview.getValue().getCurrencyCode());
        assertEquals(new BigDecimal("25.00"), preview.getValue().getTotal());
        verify(carts).findByUserId(user.getId());
        verifyNoMoreInteractions(carts);
        verifyNoInteractions(products, cartItems);

        doThrow(new MailAuthenticationException("fixture")).when(email)
                .sendCartProforma(user.getEmail(), store.getId(), store.getContactEmail(), attachment);
        mvc.perform(post("/api/cart/proforma")).andExpect(status().isServiceUnavailable());
    }
}
