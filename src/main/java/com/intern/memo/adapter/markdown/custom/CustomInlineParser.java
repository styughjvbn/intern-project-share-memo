package com.intern.memo.adapter.markdown.custom;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.common.Punctuation;
import com.intern.memo.adapter.markdown.custom.spec.CustomInlineSpec;
import com.intern.memo.adapter.markdown.exception.MarkdownException;
import org.commonmark.node.SourceSpan;
import org.commonmark.node.Text;
import org.commonmark.parser.SourceLines;
import org.commonmark.parser.beta.*;

import java.util.Set;
import java.util.function.Predicate;

public class CustomInlineParser implements InlineContentParser {
    private final CustomInlineSpec<?> spec;

    public CustomInlineParser(CustomInlineSpec<?> spec) {
        this.spec = spec;
    }

    @Override
    public ParsedInline tryParse(InlineParserState state) {
        Scanner scanner = state.scanner();

        Position start = scanner.position();
        scanner.next();//트리거 구두점 소비

        String parsedLabel = parseArea(
                scanner,
                spec::isLabelAreaStart,
                spec::isLabelAreaEnd
        );
        if (parsedLabel == null) return ParsedInline.none();

        String parsedMetaInfo = parseArea(
                scanner,
                spec::isMetaInfoStart,
                spec::isMetaInfoEnd
        );
        if (parsedMetaInfo == null) return ParsedInline.none();

        Position end = scanner.position();

        SourceLines sourceLines = scanner.getSource(start, end);
        if(sourceLines.getSourceSpans() == null || sourceLines.getSourceSpans().isEmpty()) {
            throw new MarkdownException("The position of the span cannot be determined. Please enable the IncludeSourceSpans.BLOCKS_AND_INLINES option in the parser configuration.");
        }

        SourceSpan sourceSpan = sourceLines.getSourceSpans().get(0);
        PositionInRawText positionInRawText = new PositionInRawText(sourceSpan.getInputIndex(), sourceSpan.getLength());

        CustomInlineNode node = new CustomInlineNode(
                spec.createNode(parsedLabel, parsedMetaInfo, positionInRawText)
        );

        Text textNode =new Text(node.getDisplayText());
        node.appendChild(textNode);

        return ParsedInline.of(node, scanner.position());
    }

    private String parseArea(
            Scanner scanner,
            Predicate<Character> isStart,
            Predicate<Character> isEnd
    ) {
        if (!isStart.test(scanner.peek())) {
            return null;
        }
        scanner.next(); // 시작 구두점 소비

        StringBuilder content = new StringBuilder();

        while (scanner.hasNext()) {
            char current = scanner.peek();

            if (current == '\n')
                return null;

            if (current == '\\') {
                if (!processEscapeSequence(scanner, content)) {
                    return null; // escape 처리 실패
                }
                continue;
            }

            if (isEnd.test(current)) {
                scanner.next(); // 종료 구두점 소비
                return content.toString();
            }

            content.append(current);
            scanner.next();
        }

        return null; // 종료 구두점을 만나지 못하고 종료
    }

    private boolean processEscapeSequence(Scanner scanner, StringBuilder content) {
        scanner.next(); // '\' 소비

        if (!scanner.hasNext()) {
            return false; // escape 문자 뒤에 아무것도 없음
        }

        char escaped = scanner.peek();

        if (!Punctuation.isPunctuation(escaped)) {
            content.append('\\'); // 유효하지 않은 escape 문자이므로 '\'도 함께 출력
        }

        content.append(escaped);
        scanner.next();
        return true;
    }

    public static class Factory implements InlineContentParserFactory {
        private final CustomInlineSpec<?> spec;

        public Factory(CustomInlineSpec<?> spec) {
            this.spec = spec;
        }

        @Override
        public Set<Character> getTriggerCharacters() {
            Punctuation trigger = this.spec.getTrigger();
            validateTriggerPunctuation(trigger);
            return Set.of(trigger.getSymbol());
        }

        @Override
        public InlineContentParser create() {
            return new CustomInlineParser(this.spec);
        }

        private void validateTriggerPunctuation(Punctuation triggerPunctuation) {
            if (Punctuation.isRestrictedTrigger(triggerPunctuation)){
                throw new MarkdownException(triggerPunctuation + " is restricted trigger");
            }
        }
    }
}