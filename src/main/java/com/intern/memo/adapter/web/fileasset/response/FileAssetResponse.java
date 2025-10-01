package com.intern.memo.adapter.web.fileasset.response;


import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.fileasset.FileType;

import java.time.LocalDateTime;

public record FileAssetResponse(
        Long id,
        Long ownerUserNo,
        String fileName,
        Long fileSize,
        FileType fileType,
        String mimeType,
        LocalDateTime createdAt,
        Long memoId
) {
    public static FileAssetResponse from(FileAsset fileAsset) {
        return new FileAssetResponse(
                fileAsset.getId(),
                fileAsset.getOwnerUserNo(),
                fileAsset.getFileName(),
                fileAsset.getFileSize(),
                fileAsset.getFileType(),
                fileAsset.getMimeType(),
                fileAsset.getCreatedAt(),
                fileAsset.getMemoId()
        );
    }
}