package com.intern.memo.adapter.markdown.custom;

import com.intern.memo.adapter.markdown.exception.MarkdownException;
import com.intern.memo.adapter.markdown.testutil.CustomHtmlUtil;
import com.intern.memo.adapter.markdown.testutil.HtmlComparisonUtil;
import org.commonmark.Extension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CustomInlineTagTest {
    private final List<Extension> extensions = List.of(
            InlineTagExtension.create()
    );

    private final Parser markdownParser = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();

    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder()
            .extensions(extensions)
            .build();

    @Test
    @DisplayName("단독으로 사용된 커스텀 태그 문법이 올바르게 렌더링되어야 한다")
    public void testStandaloneInlineTag() {
        String rawText = "#[item](123)";
        String expectedHtml = String.format(
                "<p>%s</p>\n",
                CustomHtmlUtil.buildExpectedTagSpanHtml(123L, "item", true)
        );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("연결해제된 커스텀 태그 문법이 올바르게 렌더링되어야 한다")
    public void testUnlinkedStandaloneInlineTag() {
        String rawText = "#[item](-)";
        String expectedHtml = String.format(
                "<p>%s</p>\n",
                CustomHtmlUtil.buildExpectedTagSpanHtml(null, "item", false)
        );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("하나의 문장 내에 여러 개의 커스텀 태그 문법이 올바르게 렌더링되어야 한다")
    public void testMultipleStandaloneInlineTags() {
        String rawText = "Look at #[productA](789) and #[productB](1011).";
        String expectedHtml = String.format(
                "<p>Look at %s and %s.</p>\n",
                CustomHtmlUtil.buildExpectedTagSpanHtml(789L, "productA", true),
                CustomHtmlUtil.buildExpectedTagSpanHtml(1011L, "productB", true)
        );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("이스케이프된 대괄호가 포함된 커스텀 태그 문법이 올바르게 파싱되어야 한다")
    public void testInlineTagInParagraphWithEscape() {
        String rawText = "#[la\\[label](789)";
        String expectedHtml = String.format(
                "<p>%s</p>\n",
                CustomHtmlUtil.buildExpectedTagSpanHtml(789L, "la[label", true)
        );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
        ;
    }

    @Test
    @DisplayName("잘못된 형식의 커스텀 태그는 인식되지 않는다. (여는 괄호 없음)")
    public void testInvalidInlineTagFormatNoOpeningParenShouldThrowException() {
        String rawText = "#[label]123)";
        String expectedHtml = "<p>#[label]123)</p>\n";
        Node document = markdownParser.parse(rawText);
        assertEquals(expectedHtml, htmlRenderer.render(document));
    }

    @Test
    @DisplayName("레이블이 비어있는 커스텀 태그는 MarkdownException을 던져야 한다")
    public void testInlineTagWithoutIdShouldThrowException() {
        String rawText = "#[](123)";
        assertThrows(MarkdownException.class, () -> markdownParser.parse(rawText));
    }

    @Test
    @DisplayName("메타 정보 검증 실패 시 커스텀 태그는 MarkdownException을 던져야 한다 (가정)")
    public void testInvalidMetaInfoInInlineTagShouldThrowException() {
        String rawText = "#[label](abc)";
        assertThrows(MarkdownException.class, () -> markdownParser.parse(rawText));
    }
}
