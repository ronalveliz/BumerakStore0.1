package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.exception.FileException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
@Slf4j
public class FileService {

    private final Path rootLocation;

    public FileService(@Value("${app.upload.dir}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        String newFileName = generateUniqueName(file);
        try {
            if (!Files.exists(rootLocation)) {
                Files.createDirectories(rootLocation);
            }
            Path filePath = resolveFile(newFileName);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            return newFileName;
        } catch (IOException e) {
            log.error("Error al leer/guardar archivo", e);
            throw new FileException("Error al guardar archivo");
        }
    }

    public Resource load(String name) {
        Path file = resolveFile(name);
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new FileException("Error al intentar cargar el archivo");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new FileException("Error al intentar cargar el archivo");
        }
    }

    private Path resolveFile(String name) {
        if (!StringUtils.hasText(name) || name.contains("/") || name.contains("\\")
                || name.equals(".") || name.equals("..")) {
            throw new FileException("Nombre de archivo no válido");
        }
        Path file = rootLocation.resolve(name).normalize();
        if (!rootLocation.equals(file.getParent())) {
            throw new FileException("Nombre de archivo no válido");
        }
        return file;
    }

    private String generateUniqueName(MultipartFile file) {
        String originalFileName = file.getOriginalFilename();
        if (!StringUtils.hasLength(originalFileName) || file.isEmpty()) {
            throw new FileException("Error al leer archivo");
        }
        String fileName = StringUtils.cleanPath(originalFileName);
        String extension = StringUtils.getFilenameExtension(fileName);
        String fileNameWithoutExt = fileName.replace("." + extension, "");
        return fileNameWithoutExt + "-" + UUID.randomUUID() + "." + extension;
    }
}
