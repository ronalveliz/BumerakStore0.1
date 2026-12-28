package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.service.FileService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FileControllerTest {
    @Test
    void servesCatalogImagesWithExplicitTypeAndOriginalBytes() throws Exception {
        FileService files = mock(FileService.class);
        byte[] bytes = {1, 2, 3};
        when(files.load(anyString())).thenReturn(new ByteArrayResource(bytes));
        var mvc = MockMvcBuilders.standaloneSetup(new FileController(files)).build();
        for (String[] sample : new String[][]{
                {"bumerak-demo-1.jpg", "image/jpeg"}, {"photo.png", "image/png"},
                {"other.html", "application/octet-stream"}}) {
            mvc.perform(get("/files/" + sample[0]).accept("*/*"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(sample[1]))
                    .andExpect(content().bytes(bytes));
        }
    }
}
