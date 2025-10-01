package com.intern.memo.adapter.markdown.extend;

import org.commonmark.Extension;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.parser.PostProcessor;

import java.util.Set;

public class DisallowedRawHTMLExtension implements Parser.ParserExtension {

    private DisallowedRawHTMLExtension() {}

    public static Extension create() {
        return new DisallowedRawHTMLExtension();
    }

    @Override
    public void extend(Parser.Builder parserBuilder) {
        parserBuilder.postProcessor(new DisallowedRawHTMLExtension.DisallowedRawHTMLPostProcessor());
    }

    private static class DisallowedRawHTMLPostProcessor implements PostProcessor {

        private static final Set<String> DISALLOWED_HTML_TAGS = Set.of(
                "title", "textarea", "style", "xmp", "iframe", "noembed", "noframes", "script", "plaintext"
        );

        @Override
        public Node process(Node node) {
            RawHTMLVisitor visitor = new RawHTMLVisitor();
            node.accept(visitor);
            return node;
        }

        private static class RawHTMLVisitor extends AbstractVisitor {
            @Override
            public void visit(HtmlInline htmlInline) {
                htmlInline.setLiteral(
                        escapeDisallowedHtmlTags(htmlInline.getLiteral())
                );
            }

            @Override
            public void visit(HtmlBlock htmlBlock) {
                htmlBlock.setLiteral(
                        escapeDisallowedHtmlTags(htmlBlock.getLiteral())
                );
            }

            private String escapeDisallowedHtmlTags(String htmlNodeLiteral) {
                StringBuilder processedHtml = new StringBuilder(htmlNodeLiteral.length());
                int currentPos = 0;

                while (currentPos < htmlNodeLiteral.length()) {
                    int openBracketIndex = htmlNodeLiteral.indexOf('<', currentPos);

                    if (openBracketIndex == -1) {
                        processedHtml.append(htmlNodeLiteral.substring(currentPos));
                        break;
                    }

                    processedHtml.append(htmlNodeLiteral, currentPos, openBracketIndex);

                    int nameStartIndex = openBracketIndex + 1;

                    if (nameStartIndex < htmlNodeLiteral.length() && htmlNodeLiteral.charAt(nameStartIndex) == '/') {
                        nameStartIndex++;
                    }

                    boolean isDisallowed = false;
                    if (nameStartIndex < htmlNodeLiteral.length()) {
                        for (String disallowedTag : DISALLOWED_HTML_TAGS) {
                            if (htmlNodeLiteral.regionMatches(true, nameStartIndex, disallowedTag, 0, disallowedTag.length())) {
                                int charAfterTagIndex = nameStartIndex + disallowedTag.length();
                                if (charAfterTagIndex == htmlNodeLiteral.length() ||
                                        !Character.isLetterOrDigit(htmlNodeLiteral.charAt(charAfterTagIndex))) {
                                    isDisallowed = true;
                                    break;
                                }
                            }
                        }
                    }

                    if (isDisallowed) {
                        processedHtml.append("&lt;");
                    } else {
                        processedHtml.append("<");
                    }

                    currentPos = openBracketIndex + 1;
                }

                return processedHtml.toString();
            }
        }
    }
}