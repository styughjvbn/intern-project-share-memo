package com.intern.memo.adapter.markdown.custom.spec.span;

import java.util.Map;

public interface CustomInlineSpan {
    String getDisplayText();
    Map<String, String> getHtmlDataAttribute();
    String getUnlinkedRawText();
}