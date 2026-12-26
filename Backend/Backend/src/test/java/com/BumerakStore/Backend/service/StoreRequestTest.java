package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.controller.StoreController;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.exception.GlobalExceptionHandler;
import com.BumerakStore.Backend.mapper.StoreMapper;
import com.BumerakStore.Backend.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StoreRequestTest {
    private final StoreRepository repository = mock(StoreRepository.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        StoreAccessService access = mock(StoreAccessService.class);
        when(access.getCurrentUser()).thenReturn(User.builder().id(42L).build());
        StoreGmailService gmail = mock(StoreGmailService.class);
        StoreService service = new StoreService(repository, access, new StoreMapper(), gmail);
        mvc = MockMvcBuilders.standaloneSetup(new StoreController(service, access, mock(OrderService.class), gmail))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createsPendingStoreWithCountryAndCurrency() throws Exception {
        when(repository.save(any(Store.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(post("/api/stores/request").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Mi tienda","countryCode":"PE","currencyCode":"PEN"}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.ownerId").value(42));

        ArgumentCaptor<Store> store = ArgumentCaptor.forClass(Store.class);
        verify(repository).save(store.capture());
        assertEquals("PE", store.getValue().getCountryCode());
        assertEquals("PEN", store.getValue().getCurrencyCode());
    }

    @Test
    void rejectsMissingOrUnknownCodesBeforeSaving() throws Exception {
        for (String body : new String[]{
                """
                {"name":"Mi tienda"}
                """,
                """
                {"name":"Mi tienda","countryCode":"ZZ","currencyCode":"PEN"}
                """,
                """
                {"name":"Mi tienda","countryCode":"PE","currencyCode":"ZZZ"}
                """,
                """
                {"name":"Mi tienda","countryCode":"PE","currencyCode":"EUR"}
                """
        }) {
            mvc.perform(post("/api/stores/request").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(repository);
    }
}
