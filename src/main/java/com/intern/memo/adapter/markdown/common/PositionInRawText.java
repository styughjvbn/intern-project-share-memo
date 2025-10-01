package com.intern.memo.adapter.markdown.common;

import java.util.List;

public record PositionInRawText(
        int offset,
        int length
) {
    public List<Integer> getStartEndIndex() {
        return List.of(offset, offset + length);
    }
}