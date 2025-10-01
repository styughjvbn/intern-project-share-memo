package com.intern.memo.adapter.web.tag.response;

import com.intern.memo.application.dto.TagDetail;

public record TagDetailResponse(
        Long id,
        Long ownerUserNo,
        String tagName,
        Long memoCount
        
) {
    public static TagDetailResponse from(TagDetail tagDetail) {
        return new TagDetailResponse(
                tagDetail.id(),
                tagDetail.ownerUserNo(),
                tagDetail.tagName(),
                tagDetail.memoCount()
        );
    }
}
