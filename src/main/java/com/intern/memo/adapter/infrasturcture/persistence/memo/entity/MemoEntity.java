package com.intern.memo.adapter.infrasturcture.persistence.memo.entity;

import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.ShareRangeType;
import lombok.*;
import org.hibernate.annotations.Where;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Builder(access = AccessLevel.PRIVATE)
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "memo")
@Where(clause = "is_deleted = false")
public class MemoEntity {
    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    @NotNull
    private Long officeNo;

    @Column
    @NotNull
    private Long ownerUserNo;

    @Column(columnDefinition = "TEXT")
    @NotNull
    private String rawText;

    @Column(columnDefinition = "TEXT")
    private String htmlText;

    @Column
    @NotNull
    private ShareRangeType shareRangeType;

    @Column
    private Long parentMemoId;

    @Column
    @NotNull
    private Boolean hasAttachments;

    @Column
    @NotNull
    private Boolean hasCodeBlock;

    @Column
    @NotNull
    private Boolean hasLink;

    @Column
    @NotNull
    private Boolean hasTaskList;

    @Column
    private Boolean isTaskAllCompleted;

    @Column
    @NotNull
    private Boolean isDeleted;

    @Column
    @NotNull
    private Boolean isArchived;

    @Column
    @NotNull
    @CreatedDate
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column
    @NotNull
    @LastModifiedDate
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    public static MemoEntity from(Memo memo) {
        return MemoEntity.builder()
                .id(memo.getId())
                .ownerUserNo(memo.getOwnerUserNo())
                .officeNo(memo.getOfficeNo())
                .rawText(memo.getMarkdownFeatures().rawText())
                .shareRangeType(memo.getShareRangeType())
                .parentMemoId(memo.getReplyInfo().getParentMemoId())
                .hasAttachments(memo.getHasFile())
                .hasCodeBlock(memo.getMarkdownFeatures().hasCodeBlock())
                .hasLink(memo.getMarkdownFeatures().hasLink())
                .hasTaskList(memo.getMarkdownFeatures().hasTaskList())
                .isTaskAllCompleted(memo.getMarkdownFeatures().isTaskAllCompleted())
                .isDeleted(memo.getIsDeleted())
                .isArchived(memo.getIsArchived())
                .build();
    }

    public static MemoEntity of(Memo memo, String htmlText) {
        return MemoEntity.builder()
                .id(memo.getId())
                .ownerUserNo(memo.getOwnerUserNo())
                .officeNo(memo.getOfficeNo())
                .rawText(memo.getMarkdownFeatures().rawText())
                .htmlText(htmlText)
                .shareRangeType(memo.getShareRangeType())
                .parentMemoId(memo.getReplyInfo().getParentMemoId())
                .hasAttachments(memo.getHasFile())
                .hasCodeBlock(memo.getMarkdownFeatures().hasCodeBlock())
                .hasLink(memo.getMarkdownFeatures().hasLink())
                .hasTaskList(memo.getMarkdownFeatures().hasTaskList())
                .isTaskAllCompleted(memo.getMarkdownFeatures().isTaskAllCompleted())
                .isDeleted(memo.getIsDeleted())
                .isArchived(memo.getIsArchived())
                .build();
    }
}
