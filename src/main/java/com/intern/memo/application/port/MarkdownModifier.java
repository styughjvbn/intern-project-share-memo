package com.intern.memo.application.port;

public interface MarkdownModifier {
    String applyModifyToRawText();
    void toggleTaskListItem(int taskListItemId, boolean checked) ;
    void unlinkAllInlineSpan();
}
