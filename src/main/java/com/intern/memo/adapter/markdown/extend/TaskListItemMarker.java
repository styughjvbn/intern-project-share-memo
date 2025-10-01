package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Delegate;
import org.commonmark.node.CustomNode;

@Getter
@AllArgsConstructor
public class TaskListItemMarker extends CustomNode {
    public static final String DATA_ATTRIBUTE_KEY = "data-task-list-item-id";

    private final int idx;
    private final boolean checked;
    @Delegate
    private final PositionInRawText position;
}