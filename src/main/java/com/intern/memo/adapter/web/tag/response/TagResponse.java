package com.intern.memo.adapter.web.tag.response;

import com.intern.memo.domain.tag.Tag;

public record TagResponse(
        Long id,
        Long ownerUserNo,
        String tagName
        
) {
    public static TagResponse from(Tag tag) {
        return new TagResponse(
                tag.getId(),
                tag.getOwnerUserNo(),
                tag.getTagName()
        );
    }
}
