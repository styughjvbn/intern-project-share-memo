package com.intern.memo.domain.memo;

import lombok.*;

@Getter
@ToString
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode(of = {"memoId","userNo","emoji"})
public class Reaction {
    private final Long memoId;
    private final Long userNo;
    private final String emoji;

    public static Reaction from(Long memoId, Long userNo, String emoji) {
        return Reaction.builder()
                .memoId(memoId)
                .userNo(userNo)
                .emoji(emoji).build();
    }
}
