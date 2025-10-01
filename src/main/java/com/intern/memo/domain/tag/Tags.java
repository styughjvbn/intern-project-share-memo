package com.intern.memo.domain.tag;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record Tags (
        Set<Tag> tags
){
    public static Tags from(List<Tag> tagList) {
        return new Tags(Set.copyOf(tagList));
    }

    public void verifyAllExist(List<Long> expectedTagIds) {
        Set<Long> existingTagIds = this.tags.stream()
                .map(Tag::getId)
                .collect(Collectors.toSet());

        List<Long> notFoundIds = expectedTagIds.stream()
                .filter(id -> !existingTagIds.contains(id))
                .toList();

        if (!notFoundIds.isEmpty()) {
            throw new IllegalArgumentException("다음 ID에 해당하는 태그가 존재하지 않습니다: " + notFoundIds);
        }
    }

    public void verifyOwner(Long userNo){
        List<Long> notOwnTagIds = this.tags.stream()
                .filter(tag -> !tag.isOwner(userNo))
                .map(Tag::getId)
                .toList();
        if (!notOwnTagIds.isEmpty()) {
            throw new IllegalArgumentException("다음 ID에 해당하는 태그의 소유자가 다릅니다: " + notOwnTagIds);
        }
    }

    public List<Long> getTagIds(){
        return tags.stream().map(Tag::getId).collect(Collectors.toList());
    }
    public List<Tag> getTags(){
        return List.copyOf(tags);
    }
}