package com.intern.memo.adapter.markdown.custom;

import org.commonmark.node.Node;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlWriter;

import java.util.Collections;
import java.util.Set;

public class CustomInlineRenderer implements NodeRenderer {
    private final HtmlNodeRendererContext context;
    private final HtmlWriter html;

    public CustomInlineRenderer(HtmlNodeRendererContext context) {
        this.context = context;
        this.html = context.getWriter();
    }

    @Override
    public Set<Class<? extends Node>> getNodeTypes() {
        return Collections.singleton(CustomInlineNode.class);
    }

    @Override
    public void render(Node node) {
        if (node instanceof CustomInlineNode customInlineNode) {
            html.tag("span", context.extendAttributes(customInlineNode, "span", customInlineNode.getHtmlDataAttribute()));
            this.renderChildren(customInlineNode);
            html.tag("/span");
        }
    }

    private void renderChildren(Node parent) {
        Node next;
        for(Node node = parent.getFirstChild(); node != null; node = next) {
            next = node.getNext();
            this.context.render(node);
        }
    }
}