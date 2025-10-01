package com.intern.memo.adapter.markdown;


import com.intern.memo.adapter.markdown.custom.CustomInlineNode;
import com.intern.memo.adapter.markdown.custom.spec.span.CustomInlineSpan;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineMentionSpan;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineTagSpan;
import com.intern.memo.adapter.markdown.extend.TaskListItemMarker;
import com.intern.memo.application.dto.MarkdownContext;
import com.intern.memo.adapter.markdown.custom.spec.span.BaseInlineSpan;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.commonmark.node.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@AllArgsConstructor
public class CommonMarkContext extends AbstractVisitor implements MarkdownContext {
    @Getter
    private final String rawText;
    @Getter
    private final String renderedHtml;
    @Getter(AccessLevel.PROTECTED)
    private final List<InlineTagSpan> tagNodes = new ArrayList<>();
    @Getter(AccessLevel.PROTECTED)
    private final List<InlineMentionSpan> mentionNodes = new ArrayList<>();
    @Getter(AccessLevel.PROTECTED)
    private final Map<Integer, TaskListItemMarker> taskCompletionStates = new HashMap<>();
    private boolean hasTaskList;
    private boolean hasCodeBlock;
    private boolean hasLink;

    protected CommonMarkContext(String rawText, String renderedHtml) {
        this.rawText = rawText;
        this.renderedHtml = renderedHtml;
    }

    @Override
    public List<Long> getLinkedInlineTagIds() {
        return tagNodes.stream()
                .filter(BaseInlineSpan::isLinked)
                .map(InlineTagSpan::getTagId)
                .toList();
    }

    @Override
    public List<Long> getLinkedInlineMentionTargetIds() {
        return mentionNodes.stream()
                .filter(BaseInlineSpan::isLinked)
                .map(InlineMentionSpan::getTargetId)
                .toList();
    }

    @Override
    public Boolean isTaskListAllCompleted() {
        if (taskCompletionStates.isEmpty()) {
            return null;
        }
        return taskCompletionStates.values().stream()
                .allMatch(TaskListItemMarker::isChecked);
    }

    @Override
    public boolean hasTaskList() {
        return hasTaskList;
    }

    @Override
    public boolean hasCodeBlock() {
        return hasCodeBlock;
    }

    @Override
    public boolean hasLink() {
        return hasLink;
    }

    @Override
    public void visit(FencedCodeBlock fencedCodeBlock) {
        hasCodeBlock = true;
        visitChildren(fencedCodeBlock);
    }

    @Override
    public void visit(IndentedCodeBlock indentedCodeBlock) {
        hasCodeBlock = true;
        visitChildren(indentedCodeBlock);
    }

    @Override
    public void visit(Link link) {
        hasLink = true;
        visitChildren(link);
    }

    @Override
    public void visit(CustomNode customNode) {
        if (customNode instanceof TaskListItemMarker customTaskMarker) {
            hasTaskList = true;
            taskCompletionStates.put(customTaskMarker.getIdx(), customTaskMarker);
        }

        if (customNode instanceof CustomInlineNode customInlineNode) {

            CustomInlineSpan inlineNode = customInlineNode.getCustomInlineSpan();
            if (customInlineNode.getCustomInlineSpan() instanceof InlineTagSpan inlineTagNode) {
                tagNodes.add(inlineTagNode);
            } else if (inlineNode instanceof InlineMentionSpan inlineMentionNode) {
                mentionNodes.add(inlineMentionNode);
            }
            visitChildren(customNode);
        }
    }
}
