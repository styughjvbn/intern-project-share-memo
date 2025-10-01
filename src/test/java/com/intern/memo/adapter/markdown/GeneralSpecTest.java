package com.intern.memo.adapter.markdown;

import com.intern.memo.adapter.markdown.custom.InlineMentionExtension;
import com.intern.memo.adapter.markdown.custom.InlineTagExtension;
import com.intern.memo.adapter.markdown.testutil.SpecExampleLoader;
import org.commonmark.Extension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class GeneralSpecTest {
    private final List<Extension> extensions = List.of(
            InlineMentionExtension.create(),
            InlineTagExtension.create()
    );
    private final Parser PARSER = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();
    private final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(extensions)
            .percentEncodeUrls(true)
            .build();

    static Stream<SpecExampleLoader.Example> data() {
        return SpecExampleLoader.loadExamples("general-spec-examples-0.31.2.json");
    }

    @ParameterizedTest
    @MethodSource("data")
    @DisplayName("Example {0} rendering")
    void testMarkdownRendering(SpecExampleLoader.Example example) {
        Node document = PARSER.parse(example.markdown);
        String actualHtml = RENDERER.render(document);
        assertEquals(example.html, actualHtml,"Example #" + example.example + " failed");
    }
}