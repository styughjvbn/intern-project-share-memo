package com.intern.memo.adapter.markdown.custom.spec;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.common.Punctuation;
import com.intern.memo.adapter.markdown.common.StringValidateUtil;
import com.intern.memo.adapter.markdown.custom.spec.span.InlineTagSpan;
import com.intern.memo.adapter.markdown.exception.MarkdownException;
import lombok.Getter;

@Getter
public class InlineTagSpec extends CustomInlineSpec<InlineTagSpan> {
    public InlineTagSpec() {
        super(
                Punctuation.HASH,
                Punctuation.LEFT_BRACKET,
                Punctuation.RIGHT_BRACKET,
                Punctuation.LEFT_PARENTHESIS,
                Punctuation.RIGHT_PARENTHESIS
        );
    }

    public void validateTagName(String label) {
        if (StringValidateUtil.isEmpty(label)) {
            throw new MarkdownException(getClass().getSimpleName() + ": tagName cannot be empty.");
        }
    }

    public void validateTagId(String metaInfo) {
        if (!StringValidateUtil.isPositiveInteger(metaInfo)) {
            throw new MarkdownException(getClass().getSimpleName() + ": tagId must be a positive Integer.");
        }
    }

    @Override
    public InlineTagSpan createNode(String label, String metaInfo, PositionInRawText positionInRawText) {
        validateTagName(label);
        if (isUnlinked(metaInfo)) {
            return new InlineTagSpan(this, false, positionInRawText, label, null);
        }
        validateTagId(metaInfo);
        Long tagId = Long.parseLong(metaInfo);
        return new InlineTagSpan(this, true, positionInRawText, label, tagId);
    }
}