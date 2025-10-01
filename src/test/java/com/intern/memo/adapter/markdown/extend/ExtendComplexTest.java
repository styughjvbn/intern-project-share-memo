package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.testutil.HtmlComparisonUtil;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

public class ExtendComplexTest {
    private final List<Extension> extensions = List.of(
            AutolinkExtension.create(),
            StrikethroughExtension.create(),
            TablesExtension.create(),
            TaskListItemsExtension.create()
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
    @DisplayName("텍스트 내 자동 링크와 취소선 함께 사용")
    void testAutolinkWithStrikethroughInText() {
        String markdownInput = """
                ~~www.example.com~~
                
                텍스트와 ~~www.example.com~~ 함께
                
                ~~이메일: test@example.com~~
                
                텍스트와 ~~이메일: test@example.com~~ 함께
                """;
        String expectedHtml = """
                <p><del><a href="http://www.example.com">www.example.com</a></del></p>
                <p>텍스트와 <del><a href="http://www.example.com">www.example.com</a></del> 함께</p>
                <p><del>이메일: <a href="mailto:test@example.com">test@example.com</a></del></p>
                <p>텍스트와 <del>이메일: <a href="mailto:test@example.com">test@example.com</a></del> 함께</p>
                """;
        assertRendering(markdownInput, expectedHtml);
    }
    @Test
    @DisplayName("자동 링크, 취소선, 테이블 함께 사용")
    void testAutolinkStrikethroughWithTable() {
        String markdownInput = """
                | 항목 | 링크와 취소선 |
                |---|---|
                | 웹사이트 | ~~www.example.com~~ |
                | 이메일 | ~~test@example.com~~ |
                """;
        String expectedHtml = """
                <table>
                <thead>
                <tr>
                <th>항목</th>
                <th>링크와 취소선</th>
                </tr>
                </thead>
                <tbody>
                <tr>
                <td>웹사이트</td>
                <td><del><a href="http://www.example.com">www.example.com</a></del></td>
                </tr>
                <tr>
                <td>이메일</td>
                <td><del><a href="mailto:test@example.com">test@example.com</a></del></td>
                </tr>
                </tbody>
                </table>
                """;
        assertRendering(markdownInput, expectedHtml);
    }

    @Test
    @DisplayName("자동 링크, 취소선, 할 일 목록 함께 사용")
    void testAutolinkStrikethroughWithTaskList() {
        String markdownInput = """
                - [ ] ~~www.example.com~~ 할 일
                - [x] ~~이메일: test@example.com~~ 완료
                """;
        String expectedHtml = """
                <ul>
                <li><input type="checkbox" disabled data-task-list-item-id="0">
                <del><a href="http://www.example.com">www.example.com</a></del> 할 일</li>
                <li><input type="checkbox" disabled checked data-task-list-item-id="1">
                <del>이메일: <a href="mailto:test@example.com">test@example.com</a></del> 완료</li>
                </ul>
                """;
        assertRendering(markdownInput, expectedHtml);
    }

    private void assertRendering(String markdownInput, String expectedHtml) {
        Node document = PARSER.parse(markdownInput);
        String actualHtml = RENDERER.render(document);
        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, actualHtml, true);
    }
}
