package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.testutil.SpecExampleLoader;
import org.commonmark.ext.gfm.tables.TablesExtension;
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

public class TableExtendSpecTest {
    private final List<org.commonmark.Extension> extensions = List.of(
            TablesExtension.create()
    );
    private final Parser PARSER = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();
    private final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(extensions)
            .percentEncodeUrls(true)
            .build();

    static Stream<SpecExampleLoader.Example> tableExamples() {
        return SpecExampleLoader.loadExamples("gfm-extend-spec-examples-0.29.json")
                .filter(example -> "Tables".equals(example.section));
    }

    @ParameterizedTest
    @MethodSource("tableExamples")
    @DisplayName("GFM Tables Example {0} rendering")
    void testTableRendering(SpecExampleLoader.Example example) {
        Node document = PARSER.parse(example.markdown);
        String actualHtml = RENDERER.render(document);
        assertEquals(example.html, actualHtml, "Example #" + example.example + " failed");
    }
}
