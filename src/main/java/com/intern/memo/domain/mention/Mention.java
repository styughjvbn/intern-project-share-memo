package com.intern.memo.domain.mention;

import lombok.*;

import java.time.LocalDateTime;
@Getter
@ToString
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode(of = {"memoId", "targetId", "mentionType"})
public class Mention {
    private final Long id;
    private final Long memoId;
    private final Long mentionedBy;
    private final Long targetId;
    private final MentionType mentionType;
    private final LocalDateTime createdAt;

    public static Mention withoutId(Long memoId, Long mentionedBy, Long targetId, MentionType mentionType) {
        return Mention.builder()
                .memoId(memoId)
                .mentionedBy(mentionedBy)
                .targetId(targetId)
                .mentionType(mentionType)
                .build();
    }
    
    public static Mention withId(Long id, Long memoId, Long mentionedBy, Long targetId, MentionType mentionType) {
        return Mention.builder()
                .id(id)
                .memoId(memoId)
                .mentionedBy(mentionedBy)
                .targetId(targetId)
                .mentionType(mentionType)
                .build();
    }
}