package com.intern.memo.adapter.markdown.custom.spec.span;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.custom.spec.CustomInlineSpec;
import lombok.AllArgsConstructor;
import lombok.experimental.Delegate;

import java.util.HashMap;
import java.util.Map;

@AllArgsConstructor
public abstract class BaseInlineSpan {
    public static final String DATA_IS_LINKED_KEY = "data-is-linked";
    static final String HTML_CLASS = "class";
    final CustomInlineSpec<?> spec;
    final boolean isLinked;
    final String htmlClassName;
    @Delegate
    final PositionInRawText position;

    public Map<String, String> getHtmlDataAttributeWithCommon(Map<String, String> htmlDataAttriuteMap) {
        Map<String, String> mutableMap = new HashMap<>(htmlDataAttriuteMap);
        mutableMap.put(DATA_IS_LINKED_KEY, Boolean.toString(isLinked));
        mutableMap.put(HTML_CLASS, htmlClassName);
        return Map.copyOf(mutableMap);
    }

    public boolean isLinked() {
        return isLinked;
    }
}
