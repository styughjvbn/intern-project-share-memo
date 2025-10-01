package com.intern.memo.adapter.web.memo.response;

import com.intern.memo.application.dto.MemoDetail;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.memo.MarkdownFeatures;
import com.intern.memo.domain.memo.Reaction;
import com.intern.memo.domain.memo.ReplyInfo;
import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.tag.Tag;

import java.time.LocalDateTime;
import java.util.List;

//TODO: FileAsset, Mention, Tag, Reaction 객체 적당한 Response 객체로 변환
public record MemoDetailResponse(
        Long id,
        Long ownerUserNo,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        MarkdownFeatures markdownFeatures,
        ShareRangeType shareRangeType,
        ReplyInfo replyInfo,
        Boolean isArchived,
        Boolean hasFile,
        List<Long> referencingMemoIds,
        List<Long> referencedByMemoIds,
        List<FileAsset> attachedFileAssets,
        List<Mention> mentions,
        List<Tag> tags,
        List<Reaction> reactions,
        String html
) {
    public static MemoDetailResponse from(MemoDetail memoDetail) {
        return new MemoDetailResponse(
                memoDetail.id(),
                memoDetail.ownerUserNo(),
                memoDetail.createdAt(),
                memoDetail.updatedAt(),
                memoDetail.markdownFeatures(),
                memoDetail.shareRangeType(),
                memoDetail.replyInfo(),
                memoDetail.isArchived(),
                memoDetail.hasFile(),
                memoDetail.referencingMemoIds(),
                memoDetail.referencedByMemoIds(),
                memoDetail.attachedFileAssets(),
                memoDetail.mentions(),
                memoDetail.tags(),
                memoDetail.reactions(),
                memoDetail.htmlText()
        );
    }
}
