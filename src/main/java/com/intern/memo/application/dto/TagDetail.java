package com.intern.memo.application.dto;

import com.intern.memo.domain.tag.Tag;
import lombok.AccessLevel;
import lombok.Builder;

@Builder(access = AccessLevel.PRIVATE)
public record TagDetail (
        Long id,
        Long ownerUserNo,
        Long officeNo,
        String tagName,
        Long memoCount
){
    public static TagDetail of(Tag tag, Long memoCount){
        return TagDetail.builder()
                .id(tag.getId())
                .ownerUserNo(tag.getOwnerUserNo())
                .officeNo(tag.getOfficeNo())
                .tagName(tag.getTagName())
                .memoCount(memoCount).build();
    }
}
