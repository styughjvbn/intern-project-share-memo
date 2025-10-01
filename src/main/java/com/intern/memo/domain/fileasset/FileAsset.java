package com.intern.memo.domain.fileasset;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@ToString
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode(of = {"id"})
public class FileAsset {
    private final Long id;
    private final Long ownerUserNo;
    private final Long officeNo;
    private final String fileName;
    private final Long fileSize;
    private final FileType fileType;
    private final String mimeType;
    private final LocalDateTime createdAt;
    private Long memoId;
    private String storagePath;
    private Boolean isDeleted;

    public static FileAsset withoutId(Long ownerUserNo, Long officeNo, String fileName, Long fileSize, String mimeType, Long memoId, String storagePath) {
        return FileAsset.builder()
                .ownerUserNo(ownerUserNo)
                .officeNo(officeNo)
                .fileName(fileName)
                .fileSize(fileSize)
                .fileType(FileType.from(mimeType))
                .mimeType(mimeType)
                .memoId(memoId)
                .storagePath(storagePath)
                .isDeleted(false).build();
    }

    public static FileAsset withId(Long id, Long ownerUserNo, Long officeNo, String fileName, Long fileSize, String mimeType, LocalDateTime createdAt, Long memoId, String storagePath, Boolean isDeleted) {
        return FileAsset.builder()
                .id(id)
                .ownerUserNo(ownerUserNo)
                .officeNo(officeNo)
                .fileName(fileName)
                .fileSize(fileSize)
                .fileType(FileType.from(mimeType))
                .mimeType(mimeType)
                .createdAt(createdAt)
                .memoId(memoId)
                .storagePath(storagePath)
                .isDeleted(isDeleted).build();
    }

    public void attachToMemo(Long userNo, Long memoId) {
        if (isAttached()){
            throw new IllegalStateException("이미 메모에 첨부된 파일입니다.");
        }
        if (!isOwner(userNo)) {
            throw new IllegalStateException("파일 소유자가 아닙니다.");
        }
        this.memoId = memoId;
    }

    public boolean isAttached() {
        return this.memoId != null;
    }

    public boolean isOwner(Long userNo) {
        return ownerUserNo.equals(userNo);
    }

    public void detach() {
        this.memoId = null;
    }

    public void delete() {
        this.isDeleted = true;
    }
}