package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.controller.ProductController;
import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.exception.GlobalExceptionHandler;
import com.BumerakStore.Backend.mapper.ProductMapper;
import com.BumerakStore.Backend.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductCreationTest {
    @Test
    void bulkAndMultipartCreationSaveTheStoreCurrency() throws Exception {
        ProductRepository repository = mock(ProductRepository.class);
        StoreAccessService access = mock(StoreAccessService.class);
        when(access.getStore(42L)).thenReturn(Store.builder().id(42L).currencyCode("PEN").build());
        when(repository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean()) {
            validator.afterPropertiesSet();
            ProductService service = new ProductService(repository, new ProductMapper(), access,
                    mock(FileService.class), validator);
            var mvc = MockMvcBuilders.standaloneSetup(new ProductController(service))
                    .setValidator(validator)
                    .setControllerAdvice(new GlobalExceptionHandler())
                    .build();

            mvc.perform(post("/api/products/bulk").contentType(MediaType.APPLICATION_JSON).content("""
                    [{"name":"Producto importado","precio":10,"stock":2,"storeId":42}]
                    """)).andExpect(status().isOk());
            mvc.perform(multipart("/api/products/upload")
                    .param("name", "Producto individual")
                    .param("description", "")
                    .param("precio", "10")
                    .param("stock", "2")
                    .param("storeId", "42")).andExpect(status().isCreated());
            mvc.perform(post("/api/products/bulk").contentType(MediaType.APPLICATION_JSON).content("""
                    [{"name":"Producto inválido","precio":-1,"stock":2,"storeId":42}]
                    """)).andExpect(status().isBadRequest());
        }

        ArgumentCaptor<Product> products = ArgumentCaptor.forClass(Product.class);
        verify(repository, times(2)).save(products.capture());
        assertEquals("PEN", products.getAllValues().get(0).getCurrencyCode());
        assertEquals("PEN", products.getAllValues().get(1).getCurrencyCode());
    }
}
