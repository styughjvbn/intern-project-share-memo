package com.intern.memo.adapter.markdown.testutil;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class HtmlComparisonUtil {

    /**
     * 예상 HTML과 실제 HTML의 body 서브 트리가 구조, 속성, 텍스트 콘텐츠 순서까지 동일한지 비교합니다.
     *
     * @param expectedHtml 예상 HTML 문자열
     * @param actualHtml   실제 HTML 문자열
     * @return body 서브 트리가 동일하면 true, 아니면 false
     */
    public static boolean isBodySubtreeEqual(String expectedHtml, String actualHtml) {
        Document expectedDoc = Jsoup.parse(expectedHtml);
        Document actualDoc = Jsoup.parse(actualHtml);

        return areNodesEqual(expectedDoc.body(), actualDoc.body());
    }

    private static boolean areNodesEqual(Node expectedNode, Node actualNode) {
        if (expectedNode == null && actualNode == null) {
            return true;
        }
        if (expectedNode == null || actualNode == null) {
            return false;
        }

        if (expectedNode instanceof Element expectedElement && actualNode instanceof Element actualElement) {

            if (!expectedElement.tagName().equalsIgnoreCase(actualElement.tagName())) {
                return false;
            }

            if (!attributesAreEqual(expectedElement, actualElement)) {
                return false;
            }

            List<Node> expectedChildren = expectedElement.childNodes();
            List<Node> actualChildren = actualElement.childNodes();

            if (expectedChildren.size() != actualChildren.size()) {
                return false;
            }

            for (int i = 0; i < expectedChildren.size(); i++) {
                if (!areNodesEqual(expectedChildren.get(i), actualChildren.get(i))) {
                    return false;
                }
            }
            return true;
        } else if (expectedNode instanceof TextNode expectedText && actualNode instanceof TextNode actualText) {
            return expectedText.text().equals(actualText.text());
        } else {
            return false;
        }
    }

    private static boolean attributesAreEqual(Element expectedElement, Element actualElement) {
        if (expectedElement.attributes().size() != actualElement.attributes().size()) {
            return false;
        }
        for (org.jsoup.nodes.Attribute expectedAttr : expectedElement.attributes()) {
            if (!actualElement.hasAttr(expectedAttr.getKey()) || !actualElement.attr(expectedAttr.getKey()).equals(expectedAttr.getValue())) {
                return false;
            }
        }
        return true;
    }

    /**
     * JUnit Assertions을 사용하여 예상 HTML과 실제 HTML의 body 서브 트리가 구조, 텍스트 콘텐츠 순서까지 동일한지 비교합니다.
     * 실패 시 상세한 이유를 제공합니다.
     *
     * @param expectedHtml 예상 HTML 문자열
     * @param actualHtml   실제 HTML 문자열
     * @param ignoreExtraActualAttributes      실제 HTML 문자열의 추가 속성값을 제한할지 여부
     */
    public static void assertBodySubtreeEquals(String expectedHtml, String actualHtml, boolean ignoreExtraActualAttributes) {
        Document expectedDoc = Jsoup.parse(expectedHtml);
        Document actualDoc = Jsoup.parse(actualHtml);

        Element expectedBody = expectedDoc.body();
        Element actualBody = actualDoc.body();

        if (!areNodesEqualDetailed(expectedBody, actualBody, new StringBuilder(), ignoreExtraActualAttributes)) {
            assertEquals(expectedBody.toString(), actualBody.toString(), getComparisonDetails(expectedBody, actualBody, ignoreExtraActualAttributes));
        }
    }

    private static boolean areNodesEqualDetailed(Node expectedNode, Node actualNode, StringBuilder details, boolean ignoreExtraActualAttributes) {
        if (expectedNode == null && actualNode == null) {
            return true;
        }
        if (expectedNode == null || actualNode == null) {
            if (expectedNode != null) details.append("Expected node is: ").append(prettyPrintNode(expectedNode)).append(", but actual is null.\n");
            if (actualNode != null) details.append("Actual node is: ").append(prettyPrintNode(actualNode)).append(", but expected is null.\n");
            return false;
        }

        if (expectedNode instanceof Element expectedElement && actualNode instanceof Element actualElement) {
            if (!expectedElement.tagName().equalsIgnoreCase(actualElement.tagName())) {
                details.append("Tag names differ: expected '<").append(expectedElement.tagName()).append(">', actual '<").append(actualElement.tagName()).append(">'.\n");
                return false;
            }

            if (!attributesAreEqualDetailed(expectedElement, actualElement, details, ignoreExtraActualAttributes)) {
                return false;
            }

            List<Node> expectedChildren = expectedElement.childNodes();
            List<Node> actualChildren = actualElement.childNodes();

            if (expectedChildren.size() != actualChildren.size()) {
                details.append("Number of children differs for tag '<").append(expectedElement.tagName()).append(">: expected ").append(expectedChildren.size()).append(", actual ").append(actualChildren.size()).append(".\n");
                return false;
            }

            for (int i = 0; i < expectedChildren.size(); i++) {
                if (!areNodesEqualDetailed(expectedChildren.get(i), actualChildren.get(i), details, ignoreExtraActualAttributes)) {
                    details.append("Children at index ").append(i).append(" differ within tag '<").append(expectedElement.tagName()).append(">'.\n");
                    return false;
                }
            }
            return true;
        } else if (expectedNode instanceof TextNode expectedText && actualNode instanceof TextNode actualText) {
            if (!expectedText.text().equals(actualText.text())) {
                details.append("Text content differs: expected '").append(expectedText.text()).append("', actual '").append(actualText.text()).append("'.\n");
                return false;
            }
            return true;
        } else {
            details.append("Node types differ: expected ").append(expectedNode.getClass().getSimpleName()).append(", actual ").append(actualNode.getClass().getSimpleName()).append(".\n");
            return false;
        }
    }

    private static boolean attributesAreEqualDetailed(Element expectedElement, Element actualElement, StringBuilder details, boolean ignoreExtraActualAttributes) {
        if (ignoreExtraActualAttributes){
            if (expectedElement.attributes().size() != actualElement.attributes().size()) {
                details.append("Number of attributes differs for tag '<").append(expectedElement.tagName()).append(">: expected ").append(expectedElement.attributes().size()).append(", actual ").append(actualElement.attributes().size()).append(".\n");
                return false;
            }
        }
        for (org.jsoup.nodes.Attribute expectedAttr : expectedElement.attributes()) {
            if (!actualElement.hasAttr(expectedAttr.getKey())) {
                details.append("Missing attribute '").append(expectedAttr.getKey()).append("' in actual tag '<").append(expectedElement.tagName()).append(">'.\n");
                return false;
            }
            if (!actualElement.attr(expectedAttr.getKey()).equals(expectedAttr.getValue())) {
                details.append("Attribute '").append(expectedAttr.getKey()).append("' values differ in tag '<").append(expectedElement.tagName()).append(">: expected '").append(expectedAttr.getValue()).append("', actual '").append(actualElement.attr(expectedAttr.getKey())).append("'.\n");
                return false;
            }
        }
        return true;
    }

    private static String prettyPrintNode(Node node) {
        if (node instanceof Element) {
            return "<" + ((Element) node).tagName() + ((Element) node).attributes() + ">";
        } else if (node instanceof TextNode) {
            return "#text (" + ((TextNode) node).text().trim() + ")";
        } else {
            return node.nodeName();
        }
    }

    private static String getComparisonDetails(Element expectedBody, Element actualBody, boolean ignoreExtraActualAttributes) {
        StringBuilder details = new StringBuilder();
        areNodesEqualDetailed(expectedBody, actualBody, details, ignoreExtraActualAttributes);
        return details.toString();
    }
}