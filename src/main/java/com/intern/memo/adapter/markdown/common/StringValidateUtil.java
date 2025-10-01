package com.intern.memo.adapter.markdown.common;

import lombok.experimental.UtilityClass;

@UtilityClass
public final class StringValidateUtil {
    public static boolean isEmpty(String text) {
        return text.trim().isEmpty();
    }

    public static boolean isPositiveInteger(String text) {
        return text.trim().matches("^[1-9]\\d*$");
    }
}
