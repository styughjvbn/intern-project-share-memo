package com.intern.memo.adapter.markdown.testutil;

import com.intern.memo.adapter.markdown.custom.spec.InlineMentionSpec;
import com.intern.memo.adapter.markdown.custom.spec.InlineTagSpec;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineMentionSpan;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineTagSpan;

public class CustomHtmlUtil {
    private static final InlineMentionSpec inlineMentionSpec = new InlineMentionSpec();
    private static final InlineTagSpec inlineTagSpec = new InlineTagSpec();

    public static String buildExpectedMentionSpanHtml(Long id, String label, boolean isLinked) {
        return String.format(
                "<span %s %s %s>%s</span>",
                isLinked ? String.format(
                        "%s=\"%d\"",
                        InlineMentionSpan.DATA_ATTRIBUTE_KEY, id
                ) : "",
                String.format(
                        "class=\"%s\"",
                        InlineMentionSpan.HTML_CLASS_NAME
                ),
                String.format(
                        "%s=\"%s\"",
                        InlineMentionSpan.DATA_IS_LINKED_KEY,
                        isLinked
                ),
                inlineMentionSpec.getTrigger().getSymbol() + label
        );
    }
    public static String buildExpectedTagSpanHtml(Long id, String label, boolean isLinked) {
        return String.format(
                "<span %s %s %s>%s</span>",
                isLinked ? String.format(
                        "%s=\"%d\"",
                        InlineTagSpan.DATA_ATTRIBUTE_KEY, id
                ) : "",
                String.format(
                        "class=\"%s\"",
                        InlineTagSpan.HTML_CLASS_NAME
                ),
                String.format(
                        "%s=\"%s\"",
                        InlineTagSpan.DATA_IS_LINKED_KEY,
                        isLinked
                ),
                inlineTagSpec.getTrigger().getSymbol() + label
        );
    }
}
