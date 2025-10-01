package com.intern.memo.application.service;


import com.intern.memo.application.dto.FileAssetResource;
import com.intern.memo.application.port.FileAssetPort;
import com.intern.memo.application.port.StoragePort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileAssetService {
    private final FileAssetPort fileAssetPort;
    private final StoragePort storagePort;

    @Transactional
    public FileAsset createFileAssetWithStore(OfficeUser user, MultipartFile file) {
        String originalFilename = file.getOriginalFilename();

        // TODO: 파일 크기 제한 검사

        String storagePath = null;
        try (InputStream inputStream = file.getInputStream()) {
            storagePath = storagePort.store(inputStream, originalFilename, user);
        } catch (IOException e) {
            throw new IllegalStateException(String.format("File storage failed for file %s", originalFilename), e);
        }

        try {
            FileAsset fileAssetToSave = FileAsset.withoutId(
                    user.userNo(),
                    user.officeNo(),
                    originalFilename,
                    file.getSize(),
                    file.getContentType(),
                    null,
                    storagePath
            );
            return fileAssetPort.save(fileAssetToSave);
        } catch (Exception e) {
            try {
                storagePort.delete(storagePath);
            } catch (IOException cleanupEx) {
                throw new IllegalStateException(String.format("Failed to cleanup stored file after DB failure: %s", originalFilename), e);
            }
            throw new IllegalStateException(String.format("Failed to save FileAsset metadata for file %s", originalFilename), e);
        }
    }

    @Transactional
    public List<FileAsset> attachToMemo(OfficeUser officeUser, Long memoId, List<Long> fileAssetIds) {
        List<FileAsset> savedFileAssets = fileAssetPort.loadAll(fileAssetIds);
        Set<Long> existingFileAssetIds = savedFileAssets.stream()
                .map(FileAsset::getId)
                .collect(Collectors.toSet());

        List<Long> notFoundIds = fileAssetIds.stream()
                .filter(id -> !existingFileAssetIds.contains(id))
                .toList();

        if (!notFoundIds.isEmpty()) {
            throw new IllegalArgumentException("다음 ID에 해당하는 파일이 존재하지 않습니다: " + notFoundIds);
        }

        //파일 소유자 검증
        savedFileAssets.forEach(fileAsset -> fileAsset.attachToMemo(officeUser.userNo(), memoId));

        return fileAssetPort.saveAll(savedFileAssets);
    }

    @Transactional
    public List<FileAsset> updateAttachedFileAssets(OfficeUser officeUser, Long memoId, List<Long> fileAssetIds) {
        List<FileAsset> existingAttachedFileAssets = fileAssetPort.loadAllByMemoId(memoId);
        Set<Long> desiredFileAssetIdsSet = new HashSet<>(fileAssetIds);

        // 삭제할 파일 식별
        List<FileAsset> attachedFileAssetsToDetach = existingAttachedFileAssets.stream()
                .filter(fileAsset -> !desiredFileAssetIdsSet.contains(fileAsset.getId()))
                .toList();

        // 첨부할 파일 식별
        Set<Long> existingAttachedFileAssetIdsSet = existingAttachedFileAssets.stream()
                .map(FileAsset::getId)
                .collect(Collectors.toSet());
        List<Long> fileAssetsToAttach = desiredFileAssetIdsSet.stream()
                .filter(fileAssetId -> !existingAttachedFileAssetIdsSet.contains(fileAssetId))
                .toList();

        boolean changed = false;
        if (!attachedFileAssetsToDetach.isEmpty()) {
            attachedFileAssetsToDetach.forEach(FileAsset::detach);
            fileAssetPort.saveAll(attachedFileAssetsToDetach);
            changed = true;
        }

        if (!fileAssetsToAttach.isEmpty()) {
            attachToMemo(officeUser, memoId, fileAssetsToAttach);
            changed = true;
        }

        if (changed) {
            return fileAssetPort.loadAllByMemoId(memoId);
        } else {
            return existingAttachedFileAssets;
        }
    }

    @Transactional
    public List<FileAsset> softDeleteDetachedFileAssets(OfficeUser officeUser) {
        List<FileAsset> detachedFileAssets = fileAssetPort.loadAllDetachedByUserNo(officeUser);
        softDeleteAll(detachedFileAssets);
        return detachedFileAssets;
    }

    @Transactional
    public void softDeleteAll(List<FileAsset> fileAssets) {
        fileAssets.forEach(FileAsset::delete);
        fileAssetPort.saveAll(fileAssets);
    }

    @Transactional
    public List<FileAsset> softDeleteAttachedFileAssets(Long memoId) {
        List<FileAsset> attachedFileAssets = fileAssetPort.loadAllByMemoId(memoId);
        softDeleteAll(attachedFileAssets);
        return attachedFileAssets;
    }

    @Transactional(readOnly = true)
    public List<FileAsset> readPersonalFileAssets(OfficeUser officeUser) {
        return fileAssetPort.loadAllByUserNo(officeUser);
    }

    @Transactional(readOnly = true)
    public FileAssetResource downloadFileAsset(Long fileAssetId) {
        FileAsset fileAsset = fileAssetPort.load(fileAssetId);
        //TODO: 예외 처리
        try {
            Resource resource = storagePort.load(fileAsset.getStoragePath());
            return FileAssetResource.of(fileAsset, resource);
        } catch (Exception e) {
            return null;
        }
    }
}
