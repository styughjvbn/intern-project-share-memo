package com.intern.memo.adapter.web.memo.response;

import com.intern.memo.domain.memo.MarkdownFeatures;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.ReplyInfo;
import com.intern.memo.domain.memo.ShareRangeType;

import java.time.LocalDateTime;
import java.util.List;

public record MemoResponse(
        Long id,
        Long ownerUserNo,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        MarkdownFeatures markdownFeatures,
        ShareRangeType shareRangeType,
        ReplyInfo replyInfo,
        Boolean isDeleted,
        Boolean isArchived,
        Boolean hasFile,
        List<Long> attachedFileAssetIds,
        List<Long> mentionIds,
        List<Long> tagIds
) {
    public static MemoResponse from(Memo memo){
        return new MemoResponse(
                memo.getId(),
                memo.getOwnerUserNo(),
                memo.getCreatedAt(),
                memo.getUpdatedAt(),
                memo.getMarkdownFeatures(),
                memo.getShareRangeType(),
                memo.getReplyInfo(),
                memo.getIsDeleted(),
                memo.getIsArchived(),
                memo.getHasFile(),
                memo.getAttachedFileAssetIds(),
                memo.getMentionIds(),
                memo.getTagIds()
        );
    }
}
