package com.intern.memo.adapter.markdown.custom;

import com.intern.memo.adapter.markdown.custom.spec.InlineTagSpec;
import org.commonmark.Extension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

public class InlineTagExtension implements Parser.ParserExtension, HtmlRenderer.HtmlRendererExtension  {
    private InlineTagExtension() {
    }

    public static Extension create() {
        return new InlineTagExtension();
    }

    @Override
    public void extend(Parser.Builder builder) {
        builder
                .customInlineContentParserFactory(new CustomInlineParser.Factory(new InlineTagSpec()))
                .build();
    }

    @Override
    public void extend(HtmlRenderer.Builder builder) {
        builder.nodeRendererFactory(CustomInlineRenderer::new);
    }
}
