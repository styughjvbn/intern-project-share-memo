package com.intern.memo.adapter.markdown.extend;

import com.intern.memo.adapter.markdown.testutil.HtmlComparisonUtil;
import com.intern.memo.adapter.markdown.testutil.SpecExampleLoader;
import org.commonmark.Extension;
import org.commonmark.node.Node;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

public class TaskListExtendSpecTest {
    private final List<Extension> extensions = List.of(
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

    static Stream<SpecExampleLoader.Example> taskListExamples() {
        return SpecExampleLoader.loadExamples("gfm-extend-spec-examples-0.29.json")
                .filter(example -> "Task list items".equals(example.section));
    }

    @ParameterizedTest
    @MethodSource("taskListExamples")
    @DisplayName("Example {0} rendering")
    void testMarkdownRendering(SpecExampleLoader.Example example) {
        Node document = PARSER.parse(example.markdown);
        String actualHtml = RENDERER.render(document);
        HtmlComparisonUtil.assertBodySubtreeEquals(example.html, actualHtml, false);
    }

    @Test
    @DisplayName("data-task-list-item-id 속성을 포함한 할일 목록 렌더링")
    void testTaskListRenderingWithDataAttribute() {
        String markdownInput = """
                - [x] foo
                  - [ ] bar
                """;
        String expectedHtml  = """
                <ul>
                <li><input checked="" disabled="" type="checkbox" data-task-list-item-id="0"> foo
                <ul>
                <li><input disabled="" type="checkbox" data-task-list-item-id="1"> bar</li>
                </ul>
                </li>
                </ul>
                """;

        Node document = PARSER.parse(markdownInput);
        String actualHtml = RENDERER.render(document);

        HtmlComparisonUtil.assertBodySubtreeEquals(expectedHtml, actualHtml, true);
    }
}
