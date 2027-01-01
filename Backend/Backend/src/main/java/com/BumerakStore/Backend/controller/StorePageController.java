package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.response.StoreResponse;
import com.BumerakStore.Backend.service.FileService;
import com.BumerakStore.Backend.service.StoreAccessService;
import com.BumerakStore.Backend.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stores")
public class StorePageController {
    private final StoreService stores;
    private final StoreAccessService access;
    private final FileService files;

    @GetMapping("/public/{slug}")
    public StoreResponse page(@PathVariable String slug) {
        return stores.publicPage(slug);
    }

    @PostMapping("/{id}/settings/image")
    public java.util.Map<String, String> image(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        access.assertOwnerOrAdmin(id);
        return java.util.Map.of("url", "/files/" + files.store(file));
    }
}
