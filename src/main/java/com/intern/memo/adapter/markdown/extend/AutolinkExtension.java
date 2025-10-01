package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.exception.MarkdownException;
import org.commonmark.Extension;
import org.commonmark.node.*;
import org.commonmark.parser.Parser;
import org.commonmark.parser.PostProcessor;

import java.util.Collections;
import java.util.List;

/**
 * <a href="https://github.github.com/gfm/#autolinks-extension-">GitHub Flavored Markdown (GFM) 확장 Autolink</a> 를 구현하는 commonmark-java 확장</br>
 * xmpp 프로토콜은 Github에서도 제대로 지원하지 않기 때문에 제외.
 */
public class AutolinkExtension implements Parser.ParserExtension {

    private AutolinkExtension() {}

    public static Extension create() {
        return new AutolinkExtension();
    }

    @Override
    public void extend(Parser.Builder parserBuilder) {
        parserBuilder.postProcessor(new AutolinkPostProcessor());
    }

    private static class AutolinkPostProcessor implements PostProcessor {
        private static final AutolinkExtractor autolinkExtractor = new AutolinkExtractor();

        @Override
        public Node process(Node node) {
            AutolinkVisitor visitor = new AutolinkVisitor();
            node.accept(visitor);
            return node;
        }
        
        private static class AutolinkVisitor extends AbstractVisitor {
            int inLink = 0;

            // 기존 링크 내부는 처리하지 않음
            @Override
            public void visit(Link link) {
                inLink++;
                visitChildren(link);
                inLink--;
            }

            // 링크 외부의 텍스트 노드 처리
            @Override
            public void visit(Text text) {
                if (inLink == 0) linkifyTextNode(text);
            }
        }

        private static void linkifyTextNode(Text originalTextNode) {
            String literal = originalTextNode.getLiteral();
            if (literal == null || literal.isEmpty()) return;

            List<AutolinkExtractor.ValidatedLinkInfo> finalLinks = autolinkExtractor.extract(literal);

            if (finalLinks.isEmpty()) return;

            manipulateNodes(originalTextNode, literal, finalLinks);
        }

        private static void manipulateNodes(Text originalTextNode, String literal, List<AutolinkExtractor.ValidatedLinkInfo> finalLinks) {
            if (originalTextNode.getSourceSpans() == null || originalTextNode.getSourceSpans().isEmpty()) {
                throw new MarkdownException("SourceSpan 정보가 누락되었습니다. 파서 설정에서 IncludeSourceSpans.BLOCKS_AND_INLINES 옵션을 확인하세요.");
            }
            SourceSpan originalSpan = originalTextNode.getSourceSpans().get(0);
            Node lastNode = originalTextNode;
            int lastIndex = 0;

            Collections.sort(finalLinks);
            for (AutolinkExtractor.ValidatedLinkInfo linkInfo : finalLinks) {
                // 링크 앞 텍스트 추가
                if (linkInfo.start() > lastIndex) {
                    lastNode = insertNode(
                            createTextNode(literal, lastIndex, linkInfo.start(), originalSpan), lastNode
                    );
                }
                // 링크 노드 생성 및 추가
                Text linkTextNode = createTextNode(literal, linkInfo.start(), linkInfo.end(), originalSpan);
                Link linkNode = new Link(linkInfo.href(), null);
                linkNode.appendChild(linkTextNode);
                linkNode.setSourceSpans(linkTextNode.getSourceSpans());

                lastNode = insertNode(
                        linkNode, lastNode
                );
                lastIndex = linkInfo.end(); // 마지막 처리 위치 업데이트
            }

            // 마지막 링크 뒤 텍스트 추가
            if (lastIndex < literal.length()) {
                insertNode(
                        createTextNode(literal, lastIndex, literal.length(), originalSpan), lastNode
                );
            }

            // 기존 텍스트 노드 제거
            originalTextNode.unlink();
        }

        private static Text createTextNode(String literal, int beginIndex, int endIndex, SourceSpan sourceSpan) {
            int lineIndex = sourceSpan.getLineIndex();
            int startCol = sourceSpan.getColumnIndex() + beginIndex;
            int inputIndex = sourceSpan.getInputIndex() + beginIndex;
            int length = endIndex - beginIndex;

            String text = literal.substring(beginIndex, endIndex);
            Text textNode = new Text(text);

            textNode.addSourceSpan(SourceSpan.of(lineIndex, startCol, inputIndex, length));
            return textNode;
        }

        private static Node insertNode(Node newNode, Node lastNode) {
            lastNode.insertAfter(newNode);
            return newNode;
        }
    }
}