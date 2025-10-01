package com.intern.memo.adapter.markdown.custom.spec.span;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.custom.spec.CustomInlineSpec;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public class InlineTagSpan extends BaseInlineSpan implements CustomInlineSpan {
    public static final String DATA_ATTRIBUTE_KEY = "data-inline-tag-id";
    public static final String HTML_CLASS_NAME = "inline-tag";

    private final String tagName;
    private final Long tagId;

    public InlineTagSpan(CustomInlineSpec<InlineTagSpan> spec, boolean isLinked, PositionInRawText positionInRawText, String tagName, Long tagId) {
        super(spec, isLinked, "inline-tag",positionInRawText);
        this.tagName = tagName;
        this.tagId = tagId;
    }

    @Override
    public String getDisplayText() {
        return spec.getTrigger().getSymbol() + tagName;
    }

    @Override
    public Map<String, String> getHtmlDataAttribute() {
        Map<String, String> specificAttributes = new HashMap<>();
        if (tagId != null) {
            specificAttributes.put(DATA_ATTRIBUTE_KEY, tagId.toString());
        }
        return getHtmlDataAttributeWithCommon(specificAttributes);
    }

    @Override
    public String getUnlinkedRawText() {
        return String.format("%c%c%s%c%c%s%c",
                spec.getTrigger().getSymbol(),
                spec.getLabelOpener().getSymbol(),
                tagName,
                spec.getLabelCloser().getSymbol(),
                spec.getMetaInfoOpener().getSymbol(),
                CustomInlineSpec.META_INFO_PLACEHOLDER_FOR_UNLINKED.getSymbol(),
                spec.getMetaInfoCloser().getSymbol()
        );
    }
}