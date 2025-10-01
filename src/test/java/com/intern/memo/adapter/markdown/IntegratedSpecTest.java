package com.intern.memo.adapter.markdown;

import com.intern.memo.adapter.markdown.custom.InlineMentionExtension;
import com.intern.memo.adapter.markdown.custom.InlineTagExtension;
import com.intern.memo.adapter.markdown.extend.AutolinkExtension;
import com.intern.memo.adapter.markdown.extend.TaskListItemsExtension;
import com.intern.memo.adapter.markdown.testutil.HtmlComparisonUtil;
import com.intern.memo.adapter.markdown.testutil.SpecExampleLoader;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.Test;

import java.util.List;

public class IntegratedSpecTest {
    private final List<Extension> extensions = List.of(
            AutolinkExtension.create(),
            StrikethroughExtension.create(),
            TablesExtension.create(),
            TaskListItemsExtension.create(),
            InlineTagExtension.create(),
            InlineMentionExtension.create()
    );
    private final Parser PARSER = Parser.builder()
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
            .extensions(extensions)
            .build();
    private final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(extensions)
            .percentEncodeUrls(true)
            .build();
    
    @Test
    void testIntegratedSpecExample() {
        String markdownContent = SpecExampleLoader.loadTextContent("Integrated-spec-example.txt");
        String expectedHtml = SpecExampleLoader.loadTextContent("Integrated-spec-example.html");

        Node document = PARSER.parse(markdownContent);
        String actualHtml = RENDERER.render(document);
        System.out.println(actualHtml);
        
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, actualHtml, false);
    }
}
