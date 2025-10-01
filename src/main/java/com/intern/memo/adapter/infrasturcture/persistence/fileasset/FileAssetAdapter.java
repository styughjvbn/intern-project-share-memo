package com.intern.memo.adapter.infrasturcture.persistence.fileasset;


import com.intern.memo.adapter.infrasturcture.persistence.fileasset.entity.FileAssetEntity;
import com.intern.memo.application.port.FileAssetPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class FileAssetAdapter implements FileAssetPort {
    private final FileAssetJpaRepository fileAssetJpaRepository;

    @Override
    public List<FileAsset> loadAll(List<Long> fileAssetIds) {

        return fileAssetJpaRepository.findAllById(fileAssetIds).stream().map(this::mapToDomain).toList();
    }

    @Override
    public Map<Long, List<FileAsset>> loadAllInMemos(List<Long> memoIds) {
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, List<FileAsset>> result = memoIds.stream().collect(Collectors.toMap(memoId -> memoId, memoId -> new ArrayList<>()));
        fileAssetJpaRepository.findAllByMemoIdIn(memoIds).stream()
                .filter(entity -> entity.getMemoId() != null)
                .forEach(fileAssetEntity -> {
                    result.get(fileAssetEntity.getMemoId()).add(mapToDomain(fileAssetEntity));
                });
        return result;
    }

    @Override
    public List<FileAsset> loadAllByMemoId(Long memoId) {
        return loadAllInMemos(List.of(memoId)).get(memoId);
    }

    @Override
    public FileAsset save(FileAsset fileAsset) {
        FileAssetEntity entityToSave = FileAssetEntity.from(fileAsset);
        FileAssetEntity fileAssetEntity = fileAssetJpaRepository.save(entityToSave);
        return mapToDomain(fileAssetEntity);
    }

    @Override
    public List<FileAsset> saveAll(List<FileAsset> fileAssets) {
        List<FileAssetEntity> fileAssetEntities = fileAssetJpaRepository.saveAll(
                fileAssets.stream()
                        .map(FileAssetEntity::from)
                        .toList()
        );

        return fileAssetEntities.stream().map(this::mapToDomain).toList();
    }

    @Override
    public List<FileAsset> loadAllByUserNo(OfficeUser officeUser) {
        List<FileAssetEntity> fileAssetEntities = fileAssetJpaRepository.findByOwnerUserNo(officeUser.userNo());
        return fileAssetEntities.stream().map(this::mapToDomain).toList();
    }

    @Override
    public List<FileAsset> loadAllDetachedByUserNo(OfficeUser officeUser) {
        List<FileAssetEntity> fileAssetEntities = fileAssetJpaRepository.findByOwnerUserNoAndMemoIdIsNull(officeUser.userNo());
        return fileAssetEntities.stream().map(this::mapToDomain).toList();
    }

    @Override
    public FileAsset load(Long fileAssetId) {
        FileAssetEntity fileAssetEntity = fileAssetJpaRepository.findById(fileAssetId).orElseThrow();
        return mapToDomain(fileAssetEntity);
    }

    private FileAsset mapToDomain(FileAssetEntity fileAssetEntity) {
        return FileAsset.withId(
                fileAssetEntity.getId(),
                fileAssetEntity.getOwnerUserNo(),
                fileAssetEntity.getOfficeNo(),
                fileAssetEntity.getFileName(),
                fileAssetEntity.getFileSize(),
                fileAssetEntity.getMimeType(),
                fileAssetEntity.getCreatedAt(),
                fileAssetEntity.getMemoId(),
                fileAssetEntity.getStoragePath(),
                fileAssetEntity.getIsDeleted()
        );
    }
}
