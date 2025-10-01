package com.intern.memo.adapter.markdown.custom;

import com.intern.memo.adapter.markdown.custom.spec.span.CustomInlineSpan;
import lombok.Getter;
import lombok.experimental.Delegate;
import org.commonmark.node.CustomNode;

@Getter
public class CustomInlineNode extends CustomNode {
    @Delegate
    private final CustomInlineSpan customInlineSpan;

    public CustomInlineNode(CustomInlineSpan customInlineSpan) {
        this.customInlineSpan = customInlineSpan;
    }
}
