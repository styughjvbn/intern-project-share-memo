package com.intern.memo.domain.memo;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Getter
@ToString
@Builder(access = AccessLevel.PRIVATE)
public class Memo {
    private final Long id;
    private final Long officeNo;
    private final Long ownerUserNo;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private MarkdownFeatures markdownFeatures;
    private ShareRangeType shareRangeType;
    private ReplyInfo replyInfo;
    private Boolean isDeleted;
    private Boolean isArchived;
    private Boolean hasFile;
    private List<Long> referencingMemoIds;
    private List<Long> attachedFileAssetIds;
    private List<Long> mentionIds;
    private List<Long> tagIds;

    public static Memo withoutId(@NotNull Long ownerUserNo, @NotNull Long officeNo, @NotNull MarkdownFeatures markdownFeatures,
                                 @NotNull ShareRangeType shareRangeType, @NotNull List<Long> referencingMemoIds,
                                 @NotNull List<Long> attachedFileAssetIds, @NotNull List<Long> tagIds) {
        return Memo.builder()
                .ownerUserNo(ownerUserNo)
                .officeNo(officeNo)
                .markdownFeatures(markdownFeatures)
                .shareRangeType(shareRangeType)
                .replyInfo(ReplyInfo.createRootMemo())
                .isDeleted(false)
                .isArchived(false)
                .referencingMemoIds(referencingMemoIds)
                .hasFile(!attachedFileAssetIds.isEmpty())
                .attachedFileAssetIds(attachedFileAssetIds)
                .mentionIds(Collections.emptyList())
                .tagIds(tagIds)
                .build();
    }

    public static Memo withId(@NotNull Long id, @NotNull Long ownerUserNo, @NotNull Long officeNo, @NotNull LocalDateTime createdAt,
                              @NotNull LocalDateTime updatedAt, @NotNull MarkdownFeatures markdownFeatures, @NotNull ShareRangeType shareRangeType,
                              @NotNull ReplyInfo replyInfo, @NotNull Boolean isDeleted, @NotNull Boolean isArchived, @NotNull List<Long> referencingMemoIds,
                              @NotNull List<Long> attachedFileAssetIds, @NotNull List<Long> mentionIds, @NotNull List<Long> tagIds) {
        return Memo.builder()
                .id(id)
                .ownerUserNo(ownerUserNo)
                .officeNo(officeNo)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .markdownFeatures(markdownFeatures)
                .shareRangeType(shareRangeType)
                .replyInfo(replyInfo)
                .referencingMemoIds(referencingMemoIds)
                .isDeleted(isDeleted)
                .isArchived(isArchived)
                .hasFile(!attachedFileAssetIds.isEmpty())
                .attachedFileAssetIds(attachedFileAssetIds)
                .mentionIds(mentionIds)
                .tagIds(tagIds)
                .build();
    }

    public boolean isOwner(Long userNo) {
        return ownerUserNo.equals(userNo);
    }

    public void updateMentions(List<Long> mentionIds) {
        this.mentionIds = mentionIds;
    }

    public void updateMarkdownFeatures(MarkdownFeatures markdownFeatures) {
        this.markdownFeatures = markdownFeatures;
    }

    public void update(MarkdownFeatures markdownFeatures, ShareRangeType shareRangeType, List<Long> referencingMemoIds, List<Long> attachedFileAssetIds, List<Long> mentionIds, List<Long> tagIds) {
        if (isDeleted) {
            throw new IllegalStateException("삭제된 메모는 수정할 수 없습니다.");
        }
        if (isArchived) {
            throw new IllegalStateException("보관된 메모는 수정할 수 없습니다.");
        }
        updateMarkdownFeatures(markdownFeatures);
        this.shareRangeType = shareRangeType;
        this.referencingMemoIds = referencingMemoIds;
        this.attachedFileAssetIds = attachedFileAssetIds;
        this.hasFile = !this.attachedFileAssetIds.isEmpty();
        updateMentions(mentionIds);
        this.tagIds = tagIds;
    }

    public void delete() {
        if (!referencingMemoIds.isEmpty()) {
            throw new IllegalStateException("메모 삭제 전 모든 메모 참조 제거가 필요합니다.");
        }
        if (!tagIds.isEmpty()) {
            throw new IllegalStateException("메모 삭제 전 모든 인라인 태그 제거가 필요합니다.");
        }
        if (!mentionIds.isEmpty()) {
            throw new IllegalStateException("메모 삭제 전 모든 인라인 멘션 제거가 필요합니다.");
        }
        if (this.isDeleted){
            throw new IllegalStateException("이미 삭제된 메모입니다.");
        }
        this.isDeleted = true;
        //TODO: 리플이 존재할 시에 삭제 불가
    }

    public void archive() {
        if (this.isDeleted){
            throw new IllegalStateException("삭제된 메모는 보관할 수 없습니다.");
        }
        if (this.isArchived){
            throw new IllegalStateException("이미 보관된 메모입니다.");
        }
        this.isArchived = true;
    }

    public void unArchive(){
        if (!this.isArchived){
            throw new IllegalStateException("이미 보관해제된 메모입니다.");
        }
        this.isArchived = false;
    }

    public void ensureReaction(){
        if (this.isDeleted){
            throw new IllegalStateException("삭제된 메모는 반응을 업데이트할 수 없습니다.");
        }
        if (this.isArchived){
            throw new IllegalStateException("보관된 메모는 반응을 업데이트 할 수 없습니다.");
        }
    }
}
