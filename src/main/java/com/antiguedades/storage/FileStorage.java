package com.antiguedades.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface FileStorage {
    String store(MultipartFile file);

    Resource load(String path) throws IOException;
}
