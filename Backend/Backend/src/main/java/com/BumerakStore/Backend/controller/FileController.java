package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @GetMapping("/{name:.+}")
    public ResponseEntity<Resource> getFile(@PathVariable String name) {
        Resource file = fileService.load(name);
        MediaType type = MediaTypeFactory.getMediaType(name)
                .filter(t -> t.equals(MediaType.IMAGE_JPEG) || t.equals(MediaType.IMAGE_PNG)
                        || t.equals(MediaType.IMAGE_GIF) || "image/webp".equals(t.toString()))
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(type).body(file);
    }
}