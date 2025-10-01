package com.intern.memo.adapter.markdown.custom.spec;


import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.common.Punctuation;
import com.intern.memo.adapter.markdown.common.StringValidateUtil;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineMentionSpan;
import com.intern.memo.adapter.markdown.exception.MarkdownException;
import lombok.Getter;

@Getter
public class InlineMentionSpec extends CustomInlineSpec<InlineMentionSpan> {
    public InlineMentionSpec() {
        super(
                Punctuation.AT,
                Punctuation.LEFT_BRACKET,
                Punctuation.RIGHT_BRACKET,
                Punctuation.LEFT_PARENTHESIS,
                Punctuation.RIGHT_PARENTHESIS
        );
    }

    public void validateTargetName(String label) {
        if (StringValidateUtil.isEmpty(label)) {
            throw new MarkdownException(getClass().getSimpleName() + ": targetName cannot be empty.");
        }
    }

    public void validateTargetId(String metaInfo) {
        if (!StringValidateUtil.isPositiveInteger(metaInfo)) {
            throw new MarkdownException(getClass().getSimpleName() + ": targetId must be a positive Integer.");
        }
    }

    @Override
    public InlineMentionSpan createNode(String label, String metaInfo, PositionInRawText positionInRawText) {
        validateTargetName(label);
        if (isUnlinked(metaInfo)) {
            return new InlineMentionSpan(this, false, positionInRawText, label, null);
        }
        validateTargetId(metaInfo);
        Long targetId = Long.parseLong(metaInfo);
        return new InlineMentionSpan(this, true, positionInRawText, label, targetId);
    }
}