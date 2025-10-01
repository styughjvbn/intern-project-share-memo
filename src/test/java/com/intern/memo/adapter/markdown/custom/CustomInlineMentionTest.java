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

public class CustomInlineMentionTest {
    private final List<Extension> extensions = List.of(
            InlineMentionExtension.create()
    );

    private final Parser markdownParser = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();

    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder()
            .extensions(extensions)
            .build();

    @Test
    @DisplayName("단독으로 사용된 커스텀 멘션 문법이 올바르게 렌더링되어야 한다")
    public void testStandaloneInlineMention() {
        String rawText = "@[user](456)";
        String expectedHtml = String.format(
                "<p>%s</p>\n",
                CustomHtmlUtil.buildExpectedMentionSpanHtml(456L, "user", true)
        );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("연결해제된 커스텀 멘션 문법이 올바르게 렌더링되어야 한다")
    public void testUnlinkedStandaloneInlineMention() {
        String rawText = "@[user](-)";
        String expectedHtml = String.format(
                "<p>%s</p>\n",
                CustomHtmlUtil.buildExpectedMentionSpanHtml(null, "user", false)
        );
        System.out.println(expectedHtml);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("하나의 문장 내에 여러 개의 커스텀 멘션 문법이 올바르게 렌더링되어야 한다")
    public void testMultipleStandaloneInlineMentions() {
        String rawText = "Ping @[userX](1213) and @[userY](1415).";
        String expectedHtml = String.format(
                "<p>Ping %s and %s.</p>\n",
                CustomHtmlUtil.buildExpectedMentionSpanHtml(1213L, "userX", true),
                CustomHtmlUtil.buildExpectedMentionSpanHtml(1415L, "userY", true)
        );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("잘못된 형식의 커스텀 멘션은 인식되지 않는다. (닫는 대괄호 없음)")
    public void testInvalidInlineMentionFormatNoClosingBracketShouldThrowException() {
        String rawText = "@[user(456)";
        String expectedHtml = "<p>@[user(456)</p>\n";
        Node document = markdownParser.parse(rawText);
        assertEquals(expectedHtml, htmlRenderer.render(document));
    }

    @Test
    @DisplayName("레이블이 비어있는 커스텀 멘션은 MarkdownException을 던져야 한다")
    public void testInlineMentionWithoutIdShouldThrowException() {
        String rawText = "@[](123)";
        assertThrows(MarkdownException.class, () -> markdownParser.parse(rawText));
    }

    @Test
    @DisplayName("메타 정보 검증 실패 시 커스텀 멘션은 MarkdownException을 던져야 한다 (메타 정보는 양의 정수값이어야 한다.)")
    public void testInvalidMetaInfoInInlineMentionShouldThrowException() {
        String rawText = "@[user](xyz)";
        assertThrows(MarkdownException.class, () -> markdownParser.parse(rawText));
    }
}
