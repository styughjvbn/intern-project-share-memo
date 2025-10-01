package com.intern.memo.adapter.markdown.common;

import lombok.Getter;
import lombok.ToString;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
@ToString
public enum Punctuation {
    EXCLAMATION_MARK('!'),
    DOUBLE_QUOTE('"'),
    HASH('#'),
    DOLLAR('$'),
    PERCENT('%'),
    AMPERSAND('&'),
    SINGLE_QUOTE('\''),
    LEFT_PARENTHESIS('('),
    RIGHT_PARENTHESIS(')'),
    ASTERISK('*'),
    PLUS('+'),
    COMMA(','),
    MINUS('-'),
    PERIOD('.'),
    SLASH('/'),
    COLON(':'),
    SEMICOLON(';'),
    LESS_THAN('<'),
    EQUALS('='),
    GREATER_THAN('>'),
    QUESTION_MARK('?'),
    AT('@'),
    LEFT_BRACKET('['),
    BACKSLASH('\\'),
    RIGHT_BRACKET(']'),
    CARET('^'),
    UNDERSCORE('_'),
    BACKTICK('`'),
    LEFT_BRACE('{'),
    PIPE('|'),
    RIGHT_BRACE('}'),
    TILDE('~');

    private final char symbol;

    Punctuation(char symbol) {
        this.symbol = symbol;
    }

    public boolean equalSymbol(char c) {
        return symbol == c;
    }

    private static final Set<Character> SYMBOL_SET = Set.copyOf(
            Arrays.stream(values())
                    .map(Punctuation::getSymbol)
                    .collect(Collectors.toSet())
    );

    public static boolean isPunctuation(char c) {
        return SYMBOL_SET.contains(c);
    }

    private static final Set<Punctuation> RESTRICTED_TRIGGER_PUNCTUATIONS = Set.copyOf(
            Set.of(Punctuation.ASTERISK, Punctuation.UNDERSCORE, Punctuation.BACKTICK, Punctuation.EXCLAMATION_MARK)
    );

    /**
     * 마크다운의 기본 문법과 충돌 가능성이 있어 트리거 문자로 사용할 수 없는 구두점(Punctuation) 목록입니다.
     *
     * <ul>
     *     <li><b>* (ASTERISK)</b>, <b>_ (UNDERSCORE)</b>: 강조(emphasis) 및 굵게(strong emphasis) 문법에 사용됩니다.
     *         <ul>
     *             <li>예: <code>*italic*</code>, <code>**bold**</code>, <code>_italic_</code>, <code>__bold__</code></li>
     *         </ul>
     *     </li>
     *     <li><b>` (BACKTICK)</b>: 인라인 코드 블록(inline code span)을 표현할 때 사용됩니다.
     *         <ul>
     *             <li>예: <code>`code`</code></li>
     *         </ul>
     *     </li>
     *     <li><b>! (EXCLAMATION_MARK)</b>: 이미지 삽입 구문에서 사용됩니다.
     *         <ul>
     *             <li>예: <code>![alt text](image_url)</code></li>
     *         </ul>
     *     </li>
     * </ul>
     *
     * 이 목록에 포함된 구두점은 커스텀 인라인 문법의 트리거로 사용할 경우,
     * Markdown의 표준 문법과의 충돌 및 파싱 모호성을 유발할 수 있으므로 제한됩니다.
     */
    public static boolean isRestrictedTrigger(Punctuation punctuation) {
        return RESTRICTED_TRIGGER_PUNCTUATIONS.contains(punctuation);
    }
}