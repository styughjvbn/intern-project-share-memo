package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.exception.MarkdownException;
import org.commonmark.Extension;
import org.commonmark.node.*;
import org.commonmark.parser.Parser;
import org.commonmark.parser.PostProcessor;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.html.HtmlWriter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <a href="https://github.github.com/gfm/#task-list-items-extension-">GitHub Flavored Markdown (GFM) 확장 TaskListItem</a> 을 구현하는 commonmark-java 확장
 */
public class TaskListItemsExtension implements Parser.ParserExtension, HtmlRenderer.HtmlRendererExtension {
    public static Extension create() {
        return new TaskListItemsExtension();
    }

    @Override
    public void extend(Parser.Builder parserBuilder) {
        parserBuilder.postProcessor(new TaskListItemPostProcessor());
    }

    @Override
    public void extend(HtmlRenderer.Builder rendererBuilder) {
        rendererBuilder.nodeRendererFactory(TaskListItemHtmlNodeRenderer::new);
    }

    public static class TaskListItemPostProcessor implements PostProcessor {
        private static final Pattern REGEX_TASK_LIST_ITEM = Pattern.compile("^\\[([xX\\s])]\\s+(.*)");

        public TaskListItemPostProcessor() {
        }

        public Node process(Node node) {
            TaskListItemVisitor visitor = new TaskListItemVisitor();
            node.accept(visitor);
            return node;
        }

        private static class TaskListItemVisitor extends AbstractVisitor {
            private int count = 0;

            private TaskListItemVisitor() {
            }

            @Override
            public void visit(ListItem listItem) {
                Node child = listItem.getFirstChild();
                if (child instanceof Paragraph && child.getFirstChild() instanceof Text textNode) {
                    if (textNode.getSourceSpans() == null) {
                        throw new MarkdownException("The position of the span cannot be determined. Please enable the IncludeSourceSpans.BLOCKS_AND_INLINES option in the parser configuration.");
                    }
                    insertTaskListMarker(listItem, textNode);
                }
                visitChildren(listItem);
            }

            private void insertTaskListMarker(ListItem listItem, Text textNode) {
                Matcher matcher = TaskListItemPostProcessor.REGEX_TASK_LIST_ITEM.matcher(textNode.getLiteral());
                if (!matcher.matches()) return;

                String checked = matcher.group(1);
                boolean isChecked = "X".equalsIgnoreCase(checked);

                int flagIndexInRawText = textNode.getSourceSpans().get(0).getInputIndex();
                PositionInRawText positionInRawText = new PositionInRawText(flagIndexInRawText, 3);

                TaskListItemMarker newTaskMarkNode = new TaskListItemMarker(count++, isChecked, positionInRawText);

                listItem.prependChild(newTaskMarkNode);
                textNode.setLiteral(matcher.group(2));
            }
        }
    }

    public static class TaskListItemHtmlNodeRenderer implements NodeRenderer {
        private final HtmlNodeRendererContext context;
        private final HtmlWriter html;

        public TaskListItemHtmlNodeRenderer(HtmlNodeRendererContext context) {
            this.context = context;
            this.html = context.getWriter();
        }

        public Set<Class<? extends Node>> getNodeTypes() {
            return Set.of(TaskListItemMarker.class);
        }

        public void render(Node node) {
            if (node instanceof TaskListItemMarker taskListItemMarker) {
                Map<String, String> attributes = new LinkedHashMap<>();
                attributes.put("type", "checkbox");
                if (taskListItemMarker.isChecked()) {
                    attributes.put("checked", "");
                }
                attributes.put(TaskListItemMarker.DATA_ATTRIBUTE_KEY, String.valueOf(taskListItemMarker.getIdx()));

                this.html.tag("input", this.context.extendAttributes(node, "input", attributes));
                this.html.text(" ");
                this.renderChildren(node);
            }
        }

        private void renderChildren(Node parent) {
            Node next;
            for (Node node = parent.getFirstChild(); node != null; node = next) {
                next = node.getNext();
                this.context.render(node);
            }
        }
    }
}
