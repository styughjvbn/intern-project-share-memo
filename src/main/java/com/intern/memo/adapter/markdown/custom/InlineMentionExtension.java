package com.intern.memo.adapter.markdown.custom;

import com.intern.memo.adapter.markdown.custom.spec.InlineMentionSpec;
import org.commonmark.Extension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

public class InlineMentionExtension implements Parser.ParserExtension, HtmlRenderer.HtmlRendererExtension  {
    private InlineMentionExtension() {
    }

    public static Extension create() {
        return new InlineMentionExtension();
    }

    @Override
    public void extend(Parser.Builder builder) {
        builder
                .customInlineContentParserFactory(new CustomInlineParser.Factory(new InlineMentionSpec()))
                .build();
    }

    @Override
    public void extend(HtmlRenderer.Builder builder) {
        builder.nodeRendererFactory(CustomInlineRenderer::new);
    }
}
