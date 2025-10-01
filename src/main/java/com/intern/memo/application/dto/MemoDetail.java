package com.intern.memo.application.dto;


import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.memo.*;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.tag.Tag;
import lombok.AccessLevel;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

@Builder(access = AccessLevel.PRIVATE)
public record MemoDetail(
        Long id,
        Long officeNo,
        Long ownerUserNo,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        MarkdownFeatures markdownFeatures,
        ShareRangeType shareRangeType,
        ReplyInfo replyInfo,
        Boolean isDeleted,
        Boolean isArchived,
        Boolean hasFile,
        List<Long> referencingMemoIds,
        List<Long> referencedByMemoIds,
        List<FileAsset> attachedFileAssets,
        List<Mention> mentions,
        List<Tag> tags,
        List<Reaction> reactions,
        String htmlText
) {
    public static MemoDetail of(Memo memo, List<Long> referencedByMemoIds, List<FileAsset> attachedFileAssets, List<Mention> mentions, List<Tag> tags, List<Reaction> reactions, String htmlText){
        return MemoDetail.builder()
                .id(memo.getId())
                .officeNo(memo.getOfficeNo())
                .ownerUserNo(memo.getOwnerUserNo())
                .createdAt(memo.getCreatedAt())
                .updatedAt(memo.getUpdatedAt())
                .markdownFeatures(memo.getMarkdownFeatures())
                .shareRangeType(memo.getShareRangeType())
                .replyInfo(memo.getReplyInfo())
                .isDeleted(memo.getIsDeleted())
                .isArchived(memo.getIsArchived())
                .hasFile(memo.getHasFile())
                .referencingMemoIds(memo.getReferencingMemoIds())
                .referencedByMemoIds(referencedByMemoIds)
                .attachedFileAssets(attachedFileAssets)
                .mentions(mentions)
                .tags(tags)
                .reactions(reactions)
                .htmlText(htmlText).build();
    }
}
