package com.intern.memo.application.dto;

import java.util.List;

public interface MarkdownContext {
    List<Long> getLinkedInlineTagIds();

    List<Long> getLinkedInlineMentionTargetIds();

    Boolean isTaskListAllCompleted();

    String getRawText();

    String getRenderedHtml();

    boolean hasTaskList();

    boolean hasCodeBlock();

    boolean hasLink();
}