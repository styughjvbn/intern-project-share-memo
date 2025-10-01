package com.intern.memo.adapter.infrasturcture.persistence.fileasset.entity;

import com.intern.memo.domain.fileasset.FileAsset;
import lombok.*;
import org.hibernate.annotations.Where;
import org.springframework.data.annotation.CreatedDate;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Builder(access = AccessLevel.PRIVATE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "file_asset")
@Where(clause = "is_deleted = false")
public class FileAssetEntity {
    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    @NotNull
    private Long ownerUserNo;

    @Column
    @NotNull
    private Long officeNo;

    @Column
    @NotNull
    private Long fileSize;

    @Column
    @NotNull
    private String fileName;

    @Column
    @NotNull
    private String mimeType;

    @Column
    @NotNull
    private Boolean isDeleted;

    @Column
    private Long memoId;

    @Column
    @NotNull
    private String storagePath;
    
    @Column
    @NotNull
    @CreatedDate
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column
    private LocalDateTime deletedAt;

    public static FileAssetEntity from(FileAsset fileAsset){
        return FileAssetEntity.builder()
                .id(fileAsset.getId())
                .ownerUserNo(fileAsset.getOwnerUserNo())
                .officeNo(fileAsset.getOfficeNo())
                .fileSize(fileAsset.getFileSize())
                .fileName(fileAsset.getFileName())
                .mimeType(fileAsset.getMimeType())
                .isDeleted(fileAsset.getIsDeleted())
                .memoId(fileAsset.getMemoId())
                .storagePath(fileAsset.getStoragePath())
                .deletedAt(fileAsset.getIsDeleted()?LocalDateTime.now():null)
                .build();
    }
}
