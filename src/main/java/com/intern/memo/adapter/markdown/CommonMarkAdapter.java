package com.intern.memo.adapter.markdown;


import com.intern.memo.adapter.markdown.custom.InlineMentionExtension;
import com.intern.memo.adapter.markdown.custom.InlineTagExtension;
import com.intern.memo.adapter.markdown.exception.MarkdownException;
import com.intern.memo.adapter.markdown.extend.AutolinkExtension;
import com.intern.memo.adapter.markdown.extend.TaskListItemsExtension;
import com.intern.memo.application.dto.MarkdownContext;
import com.intern.memo.application.port.MarkdownModifier;
import com.intern.memo.application.port.MarkdownPort;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

@Component
public class CommonMarkAdapter implements MarkdownPort {
    private final List<Extension> extensions = List.of(
            AutolinkExtension.create(),
            StrikethroughExtension.create(),
            TablesExtension.create(),
            TaskListItemsExtension.create(),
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

    @Override
    public MarkdownContext analyze(String rawText) {
        Node document = markdownParser.parse(rawText);
        String renderedHtml = htmlRenderer.render(document);
        CommonMarkContext commonMarkContext = new CommonMarkContext(rawText, renderedHtml);
        document.accept(commonMarkContext);
        return commonMarkContext;
    }

    @Override
    public MarkdownContext modify(MarkdownContext currentContext, Consumer<MarkdownModifier> modificationActions) {
        if (!(currentContext instanceof CommonMarkContext currentCommonMarkContext)) {
            throw new MarkdownException("Unsupported MarkdownContext type");
        }
        MarkdownModifierImpl modifier = new MarkdownModifierImpl(currentCommonMarkContext);

        modificationActions.accept(modifier);

        String newRawText = modifier.applyModifyToRawText();
        if (newRawText == null) {
            return currentContext;
        }

        return analyze(newRawText);
    }
}
