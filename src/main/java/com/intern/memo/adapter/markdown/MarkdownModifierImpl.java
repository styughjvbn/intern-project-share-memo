package com.intern.memo.adapter.markdown;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineMentionSpan;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineTagSpan;
import com.intern.memo.adapter.markdown.exception.MarkdownException;
import com.intern.memo.adapter.markdown.extend.TaskListItemMarker;
import com.intern.memo.application.port.MarkdownModifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class MarkdownModifierImpl implements MarkdownModifier {
    CommonMarkContext commonMarkContext;
    List<StartEnd> changeLogs = new ArrayList<>();

    record StartEnd(
            int start, int end, String newText) implements Comparable<StartEnd> {
        @Override
        public int compareTo(StartEnd other) {
            return Integer.compare(this.start, other.start);
        }
    }

    public MarkdownModifierImpl(CommonMarkContext commonMarkContext) {
        this.commonMarkContext = commonMarkContext;
    }

    private void changeRawText(int start, int end, String newText) {
        if (start < 0 || end < start) {
            throw new MarkdownException("Invalid start/end indices: start=" + start + ", end=" + end);
        }
        changeLogs.add(new StartEnd(start, end, newText));
    }

    @Override
    public void toggleTaskListItem(int taskListItemId, boolean checked) {
        Map<Integer, TaskListItemMarker> taskCompletionStates = commonMarkContext.getTaskCompletionStates();
        TaskListItemMarker taskListItemMarker = taskCompletionStates.get(taskListItemId);
        if (taskListItemMarker == null) {
            return;
        }
        PositionInRawText positionInRawText = taskListItemMarker.getPosition();
        int startIndex = positionInRawText.offset();
        int endIndex = startIndex + positionInRawText.length();

        String newText = checked ? "[x]" : "[ ]";

        changeRawText(startIndex, endIndex, newText);
    }

    @Override
    public void unlinkAllInlineSpan() {
        List<InlineTagSpan> inlineTagSpans = commonMarkContext.getTagNodes();
        for (InlineTagSpan inlineTagSpan : inlineTagSpans) {
            int start = inlineTagSpan.offset();
            int end = start + inlineTagSpan.length();
            changeRawText(start, end, inlineTagSpan.getUnlinkedRawText());
        }
        List<InlineMentionSpan> inlineMentionSpans = commonMarkContext.getMentionNodes();
        for (InlineMentionSpan inlineMentionSpan : inlineMentionSpans) {
            int start = inlineMentionSpan.offset();
            int end = start + inlineMentionSpan.length();
            changeRawText(start, end, inlineMentionSpan.getUnlinkedRawText());
        }
    }

    @Override
    public String applyModifyToRawText() {
        if (changeLogs.isEmpty()) {
            return null;
        }

        Collections.sort(changeLogs);

        String rawText = commonMarkContext.getRawText();
        StringBuilder newText = new StringBuilder(rawText.length());
        int lastIndex = 0;
        
        for (StartEnd changeLog : changeLogs) {
            if (changeLog.start > lastIndex) {
                newText.append(rawText, lastIndex, changeLog.start);
            }
            newText.append(changeLog.newText);

            lastIndex = changeLog.end; 
        }
        
        if (lastIndex < rawText.length()) {
            newText.append(rawText, lastIndex, rawText.length());
        }
        return newText.toString();
    }
}