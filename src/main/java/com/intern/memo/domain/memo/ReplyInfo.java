package com.intern.memo.domain.memo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.List;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ReplyInfo {
    private Boolean isRootMemo;
    private Long depth;
    private Long parentMemoId;
    private List<Long> childMemoIds;
    
    public static ReplyInfo createRootMemo() {
        return new ReplyInfo(true, 0L, null, null);
    }
}