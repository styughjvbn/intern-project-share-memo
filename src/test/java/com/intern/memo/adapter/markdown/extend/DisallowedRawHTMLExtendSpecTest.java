package com.intern.memo.adapter.markdown.extend;

import com.intern.office.memo.adapter.markdown.extend.DisallowedRawHTMLExtension;
import org.commonmark.Extension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DisallowedRawHTMLExtendSpecTest {
    private final List<Extension> extensions = List.of(
            DisallowedRawHTMLExtension.create()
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
    @DisplayName("rawHTML 구간에서 특정 HTML tag 를 비활성화 한다.")
    public void testDisallowedRawHTML() {

        String rawText = """
                <strong> <title> <style> <em>
                
                <blockquote>
                  <xmp> is disallowed.  <XMP> is also disallowed.
                </blockquote>
                """;
        String expectedHtml = """
                <p><strong> &lt;title> &lt;style> <em></p>
                <blockquote>
                  &lt;xmp> is disallowed.  &lt;XMP> is also disallowed.
                </blockquote>
                """;
        Node document = PARSER.parse(rawText);
        assertEquals(expectedHtml, RENDERER.render(document));
    }
}
