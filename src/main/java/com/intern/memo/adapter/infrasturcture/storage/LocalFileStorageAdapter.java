package com.intern.memo.adapter.infrasturcture.storage;

import com.intern.memo.application.port.StoragePort;
import com.intern.memo.common.OfficeUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Component
public class LocalFileStorageAdapter implements StoragePort {
    @Value("${file.storage.base-path}")
    private String storageBasePath;

    private Path rootLocation;

    @PostConstruct
    public void init() {
        try {
            rootLocation = Paths.get(storageBasePath).toAbsolutePath().normalize();
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize storage location", e);
        }
    }
    
    @Override
    public String store(InputStream inputStream, String originalFilename, OfficeUser uploader) throws IOException {
        String cleanFilename = StringUtils.cleanPath(originalFilename);

        // 고유 파일 이름 생성
        String extension = StringUtils.getFilenameExtension(cleanFilename);
        String storedFilename = UUID.randomUUID() + (extension != null ? "." + extension : "");

        // 상대 경로 생성 (officeNo)
        Path relativeDirectory = Paths.get(String.valueOf(uploader.officeNo()));
        Path targetDirectory = rootLocation.resolve(relativeDirectory).normalize();
        Path targetPath = targetDirectory.resolve(storedFilename).normalize();

        try {
            Files.createDirectories(targetDirectory);
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            // 상대 경로 반환
            return relativeDirectory.resolve(storedFilename).toString().replace("\\", "/"); // OS 독립적 경로 구분자
        } catch (IOException e) {
            throw new IOException("Failed to store file " + cleanFilename, e);
        }
    }

    @Override
    public void delete(String relativeStoragePath) throws IOException {
        if (relativeStoragePath == null || relativeStoragePath.isBlank()) {
            return;
        }
        Path filePath = rootLocation.resolve(relativeStoragePath).normalize();

        if(Files.exists(filePath)) {
            Files.delete(filePath);
        }
    }
    
    @Override
    public Resource load(String storagePath) throws IOException {
        try {
            if (storagePath == null || storagePath.isBlank()) {
                throw new FileNotFoundException("File path must not be null or blank.");
            }
            Path filePath = rootLocation.resolve(storagePath).normalize();

            return new UrlResource(filePath.toUri());
        } catch (MalformedURLException e) {
            throw new FileNotFoundException("Could not read file (malformed URL): " + storagePath);
        }
    }
}
