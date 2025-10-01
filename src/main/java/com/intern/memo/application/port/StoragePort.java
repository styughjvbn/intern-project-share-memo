package com.intern.memo.application.port;

import com.intern.memo.common.OfficeUser;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;

public interface StoragePort {
    String store(InputStream inputStream, String originalFilename, OfficeUser uploader) throws IOException;

    void delete(String relativeStoragePath) throws IOException;

    Resource load(String storagePath) throws IOException;
}
