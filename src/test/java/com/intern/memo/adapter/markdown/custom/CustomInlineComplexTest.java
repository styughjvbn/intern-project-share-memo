package com.intern.memo.adapter.markdown.custom;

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

public class CustomInlineComplexTest {
    private final List<Extension> extensions = List.of(
            InlineMentionExtension.create(),
            InlineTagExtension.create()
    );

    private final Parser markdownParser = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();

    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder()
            .extensions(extensions)
            .build();

    private String rawTextTag1 = "#[label](1234)";
    private String rawTextMention1 = "@[user](5678)";
    private String htmlTag = CustomHtmlUtil.buildExpectedTagSpanHtml(1234L, "label", true);
    private String htmlMention = CustomHtmlUtil.buildExpectedMentionSpanHtml(5678L, "user", true);

    @Test
    @DisplayName("제목과 강조 안에 커스텀 태그 문법이 올바르게 렌더링되어야 한다")
    public void testInlineTagWithHeadingAndEmphasis() {
        String rawText = String.format("# **%s**", rawTextTag1);
        String expectedHtml = String.format("<h1><strong>%s</strong></h1>\n", htmlTag);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("리스트 항목 안에 멘션 문법이 올바르게 렌더링되어야 한다")
    public void testInlineMentionInListItem() {
        String rawText = String.format("- Hello %s ", rawTextMention1);
        String expectedHtml = String.format("<ul>\n<li>Hello %s</li>\n</ul>\n", htmlMention);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("한 문장 내에 여러 개의 커스텀 인라인 문법이 올바르게 렌더링되어야 한다")
    public void testMultipleCustomSyntaxInline() {
        String rawText = String.format("Hi %s and %s!", rawTextTag1, rawTextMention1);
        String expectedHtml = String.format("<p>Hi %s and %s!</p>\n", htmlTag, htmlMention);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("인용문 안에 커스텀 인라인 문법이 올바르게 렌더링되어야 한다")
    public void testNestedInBlockquote() {
        String rawText = String.format("> Quoted %s and %s", rawTextTag1, rawTextMention1);
        String expectedHtml = String.format("<blockquote>\n<p>Quoted %s and %s</p>\n</blockquote>\n", htmlTag, htmlMention);

        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }

    @Test
    @DisplayName("코드 블록 안에서는 커스텀 문법이 파싱되지 않아야 한다")
    public void testInlineTagInsideCodeShouldNotParse() {
        String rawText = String.format("`%s`", rawTextTag1);
        String expectedHtml = String.format("<p><code>%s</code></p>\n", rawTextTag1);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("강조된 텍스트 안에 커스텀 멘션 문법이 올바르게 렌더링되어야 한다")
    public void testEmphasisWithInlineMention() {
        String rawText = String.format("*Check out %s*", rawTextTag1);
        String expectedHtml = String.format("<p><em>Check out %s</em></p>\n",htmlTag);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("링크 텍스트 안에 커스텀 태그 문법이 올바르게 렌더링되어야 한다")
    public void testLinkWithInlineTag() {
        String rawText = String.format("[See %s](https://example.com)", rawTextTag1);
        String expectedHtml = String.format("<p><a href=\"https://example.com\">See %s</a></p>\n", htmlTag);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("이미지 alt 텍스트 안에 커스텀 멘션 문법이 올바르게 렌더링되어야 한다")
    public void testImageAltTextWithInlineMention() {
        String rawText = String.format("![Alert @[admin](101)](image.png)");
        String expectedHtml = String.format("<p><img src=\"image.png\" alt=\"Alert @admin\" /></p>\n");
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("순서 없는 리스트의 여러 항목에 커스텀 문법이 혼합되어야 한다")
    public void testUnorderedListWithMixedCustomSyntax() {
        String rawText = String.format("- Item 1 with %s\n- Item 2 and %s\n- Just a regular item", rawTextMention1, rawTextTag1);
        String expectedHtml = String.format("<ul>\n<li>Item 1 with %s</li>\n<li>Item 2 and %s</li>\n<li>Just a regular item</li>\n</ul>\n", htmlMention, htmlTag);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("수평선 앞뒤로 커스텀 문법이 올바르게 렌더링되어야 한다")
    public void testCustomSyntaxAroundThematicBreak() {
        String rawText = String.format("Before %s\n\n---\n\nAfter %s", rawTextMention1, rawTextTag1);
        String expectedHtml = String.format("<p>Before %s</p>\n<hr />\n<p>After %s</p>\n", htmlMention, htmlTag);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("강조와 링크가 함께 사용된 텍스트 안에 커스텀 문법이 올바르게 렌더링되어야 한다")
    public void testEmphasisAndLinkWithCustomSyntax() {
        String rawText = String.format("***[Check %s](url)***", rawTextMention1);
        String expectedHtml = String.format("<p><em><strong><a href=\"url\">Check %s</a></strong></em></p>\n", htmlMention);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("코드 블록 내부의 강조와 커스텀 문법은 파싱되지 않아야 한다")
    public void testCodeBlockWithEmphasisAndCustomSyntax() {
        String rawText = String.format("```\n**%s** %s\n```", rawTextMention1, rawTextTag1);
        String expectedHtml = String.format("<pre><code>**%s** %s\n</code></pre>\n", rawTextMention1, rawTextTag1);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("여러 줄의 리스트 아이템 내에 강조, 링크, 커스텀 문법이 결합되어야 한다")
    public void testMultilineListItemWithEmphasisLinkAndCustom() {
        String rawText = String.format("""
                - **Important:** [See %s](https://docs.example.com)
                
                More details about %s can be found here.
                """, rawTextMention1, rawTextTag1);
        String expectedHtml = String.format("""
                <ul>
                <li><strong>Important:</strong> <a href="https://docs.example.com">See %s</a></li>
                </ul>
                <p>More details about %s can be found here.</p>
                """, htmlMention, htmlTag);
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);;
    }

    @Test
    @DisplayName("제목, 인용, 강조, 커스텀 문법이 여러 줄에 걸쳐 결합되어야 한다")
    public void testMultilineHeadingBlockquoteEmphasisCustom() {
        String rawText = String.format("""
                # **Project Status**
                > Current task: *Implement* %s
                > Contact %s for updates.
                """, rawTextMention1, rawTextTag1);
        String expectedHtml = String.format("""
                <h1><strong>Project Status</strong></h1>
                <blockquote>
                <p>Current task: <em>Implement</em> %s
                Contact %s for updates.</p>
                </blockquote>
                """,
                htmlMention, htmlTag
                );
        Node document = markdownParser.parse(rawText);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, htmlRenderer.render(document), false);
    }
}