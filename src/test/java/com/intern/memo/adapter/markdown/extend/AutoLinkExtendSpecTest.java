package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.testutil.SpecExampleLoader;
import org.commonmark.Extension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AutoLinkExtendSpecTest {
    private final List<Extension> extensions = List.of(
            AutolinkExtension.create()
    );
    private final Parser PARSER = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();
    private final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(extensions)
            .percentEncodeUrls(true)
            .build();

    static Stream<SpecExampleLoader.Example> autolinksExamples() {
        return SpecExampleLoader.loadExamples("gfm-extend-spec-examples-0.29.json")
                .filter(example -> "Autolinks".equals(example.section));
    }

    @ParameterizedTest
    @MethodSource("autolinksExamples")
    @DisplayName("Example {0} rendering")
    void testMarkdownRendering(SpecExampleLoader.Example example) {
        Node document = PARSER.parse(example.markdown);
        String actualHtml = RENDERER.render(document);
        assertEquals(example.html, actualHtml, "Example #" + example.example + " failed");
    }

    @Test
    @DisplayName("텍스트 중간에 괄호로 자동링크를 추가할 수 있다.")
    void testAutolinkInMiddleOfTextWithParentheses() {
        String markdownInput = """
                hi(www.example.com)is this work???
                """;
        String expectedHtml = """
                 <p>hi(<a href="http://www.example.com)is">www.example.com)is</a> this work???</p>
                """;
        assertRendering(markdownInput, expectedHtml);
    }

    @Test
    @DisplayName("*, _, ~, (를 제외한 문자는 URL 앞에 존재할 시에 자동링크로 인식되지 않는다.")
    void testAutolinkNotRecognizedWithNonSpecialCharBeforeUrl() {
        String markdownInput = """
                hiwww.example.com)is this work???
                """;
        String expectedHtml = """
                 <p>hiwww.example.com)is this work???</p>
                """;
        assertRendering(markdownInput, expectedHtml);
    }

    private void assertRendering(String markdownInput, String expectedHtml) {
        Node document = PARSER.parse(markdownInput);
        String actualHtml = RENDERER.render(document);
        assertEquals(expectedHtml.trim(), actualHtml.trim());
    }
}
