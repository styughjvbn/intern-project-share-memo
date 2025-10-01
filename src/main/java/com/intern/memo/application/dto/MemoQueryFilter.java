package com.intern.memo.application.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MemoQueryFilter (
        String keyword,
        Boolean isTaskAllCompleted,
        Boolean hasTaskList,
        Boolean hasCodeBlock,
        Boolean hasLink,
        LocalDateTime startCreateDate,
        LocalDateTime endCreateDate,
        List<Long> tagIds,
        List<Long> mentionedTargetUserNos
){
}