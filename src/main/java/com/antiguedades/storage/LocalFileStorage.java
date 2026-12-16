package com.antiguedades.storage;

import com.antiguedades.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class LocalFileStorage implements FileStorage {
    private static final String UPLOAD_URL_PREFIX = "/uploads/";
    private static final Pattern UPLOAD_PATH = Pattern.compile(
        "(?:[0-9]{4}/[0-9]{2}/[0-9]{2}/)?[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}(?:\\.[a-zA-Z0-9]+)?");

    private final Path uploadDir;

    public LocalFileStorage(@Value("${app.upload.dir}") String uploadDirPath) {
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new RuntimeException("No se pudo crear el directorio de uploads: " + this.uploadDir, e);
        }
    }

    @Override
    public String store(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException("El archivo supera el tamaño máximo de 2 MB");
        }
        try {
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            Path dir = this.uploadDir.resolve(datePath);
            Files.createDirectories(dir);

            String ext = "";
            String originalName = file.getOriginalFilename();
            if (originalName != null && originalName.contains(".")) {
                ext = originalName.substring(originalName.lastIndexOf("."));
            }
            String filename = UUID.randomUUID().toString() + ext;
            Files.copy(file.getInputStream(), dir.resolve(filename));

            return UPLOAD_URL_PREFIX + datePath + "/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("Error al guardar el archivo", e);
        }
    }

    @Override
    public Resource load(String path) throws IOException {
        if (!path.startsWith(UPLOAD_URL_PREFIX)) {
            throw new ResourceNotFoundException("Imagen no encontrada");
        }
        String relativePath = path.substring(UPLOAD_URL_PREFIX.length());
        if (!UPLOAD_PATH.matcher(relativePath).matches()) {
            throw new ResourceNotFoundException("Imagen no encontrada");
        }

        try {
            Path root = uploadDir.toRealPath();
            Path file = root.resolve(relativePath).toRealPath();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                throw new ResourceNotFoundException("Imagen no encontrada");
            }
            return new FileSystemResource(file);
        } catch (NoSuchFileException e) {
            throw new ResourceNotFoundException("Imagen no encontrada");
        }
    }
}
