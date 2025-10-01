package com.intern.memo.domain.memo;

public record MarkdownFeatures (
    String rawText,
    Boolean isTaskAllCompleted,
    Boolean hasTaskList,
    Boolean hasCodeBlock,
    Boolean hasLink
){
}