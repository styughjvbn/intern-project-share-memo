package com.intern.memo.adapter.markdown.custom.spec.span;


import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.custom.spec.CustomInlineSpec;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public class InlineMentionSpan extends BaseInlineSpan implements CustomInlineSpan {
    public static final String DATA_ATTRIBUTE_KEY = "data-inline-mention-target-id";
    public static final String HTML_CLASS_NAME = "inline-mention";

    private final String targetName;
    private final Long targetId;

    public InlineMentionSpan(CustomInlineSpec<InlineMentionSpan> spec, boolean isLinked, PositionInRawText positionInRawText, String targetName, Long targetId) {
        super(spec, isLinked, HTML_CLASS_NAME, positionInRawText);
        this.targetName = targetName;
        this.targetId = targetId;
    }

    @Override
    public String getDisplayText() {
        return spec.getTrigger().getSymbol() + targetName;
    }

    @Override
    public Map<String, String> getHtmlDataAttribute() {
        Map<String, String> specificAttributes = new HashMap<>();
        if (targetId != null) {
            specificAttributes.put(DATA_ATTRIBUTE_KEY, targetId.toString());
        }
        return getHtmlDataAttributeWithCommon(specificAttributes);
    }

    @Override
    public String getUnlinkedRawText() {
        return String.format("%c%c%s%c%c%s%c",
                spec.getTrigger().getSymbol(),
                spec.getLabelOpener().getSymbol(),
                targetName,
                spec.getLabelCloser().getSymbol(),
                spec.getMetaInfoOpener().getSymbol(),
                CustomInlineSpec.META_INFO_PLACEHOLDER_FOR_UNLINKED.getSymbol(),
                spec.getMetaInfoCloser().getSymbol()
        );
    }
}