package com.intern.memo.adapter.markdown;

import com.intern.memo.adapter.markdown.testutil.HtmlComparisonUtil;
import com.intern.memo.application.dto.MarkdownContext;
import com.intern.memo.application.port.MarkdownModifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class CommonMarkAdapterTest {

    private CommonMarkAdapter commonMarkAdapter;

    @BeforeEach
    void setUp() {
        commonMarkAdapter = new CommonMarkAdapter();
    }

    // ... AnalyzeTests는 이전과 동일 ...
    @Nested
    @DisplayName("analyze 메서드 테스트")
    class AnalyzeTests {

        @Test
        @DisplayName("태스크 목록(Task List Items) 분석 테스트")
        void analyze_taskListItems() {
            String rawTextNoTaskList = "# hi";
            MarkdownContext contextNoTaskList = commonMarkAdapter.analyze(rawTextNoTaskList);
            assertFalse(contextNoTaskList.hasTaskList());
            assertNull(contextNoTaskList.isTaskListAllCompleted());

            String rawText = "- [ ] 미완료 작업\n- [x] 완료된 작업\n- [ ] 또 다른 미완료 작업";
            MarkdownContext context = commonMarkAdapter.analyze(rawText);
            assertTrue(context.hasTaskList());
            assertFalse(Objects.requireNonNull(context.isTaskListAllCompleted()));

            String rawTextAllCompleted = "- [x] 완료1\n- [X] 완료2";
            MarkdownContext contextAllCompleted = commonMarkAdapter.analyze(rawTextAllCompleted);
            assertTrue(contextAllCompleted.hasTaskList());
            assertTrue(Objects.requireNonNull(contextAllCompleted.isTaskListAllCompleted()));
        }

        @Test
        @DisplayName("커스텀 인라인 태그 및 멘션 분석 테스트")
        void analyze_customInlineTagsAndMentions() {
            String rawText = "이것은 #[중요태그](123) 입니다. 그리고 @[홍길동님](456) 안녕하세요.";
            MarkdownContext context = commonMarkAdapter.analyze(rawText);

            assertEquals(List.of(123L), context.getLinkedInlineTagIds());
            assertEquals(List.of(456L), context.getLinkedInlineMentionTargetIds());
        }

        @Test
        @DisplayName("연결 해제된(unlinked) 커스텀 인라인 태그 및 멘션 분석 테스트")
        void analyze_unlinkedCustomInlineSpans() {
            String rawText = "이것은 #[오래된태그](-) 입니다. 그리고 @[탈퇴한사용자](-) 안녕하세요.";
            MarkdownContext context = commonMarkAdapter.analyze(rawText);

            assertTrue(context.getLinkedInlineTagIds().isEmpty());
            assertTrue(context.getLinkedInlineMentionTargetIds().isEmpty());
        }
    }


    @Nested
    @DisplayName("modify 메서드 테스트 (HtmlComparisonUtil 사용)")
    class ModifyTests {

        @Test
        @DisplayName("태스크 목록 아이템 상태 변경")
        void modify_toggleTaskListItem() {
            String initialRawText = "- [ ] 작업1\n- [x] 작업2";
            MarkdownContext initialContext = commonMarkAdapter.analyze(initialRawText);
            int taskItemIdToCheck = 0; // 첫 번째 아이템 "[ ] 작업1" (idx=0)
            int taskItemIdToUnCheck = 1; // 두 번째 아이템 "[x] 작업2" (idx=1)

            MarkdownContext modifiedContext = commonMarkAdapter.modify(initialContext,
                    modifier -> {
                        modifier.toggleTaskListItem(taskItemIdToCheck, true);
                        modifier.toggleTaskListItem(taskItemIdToUnCheck, false);
                    }
            );

            String expectedRawText = "- [x] 작업1\n- [ ] 작업2";
            assertEquals(expectedRawText, modifiedContext.getRawText());

            String actualHtml = modifiedContext.getRenderedHtml();
            String expectedRenderedHtmlBody = """
                    <ul>
                     <li><input type="checkbox" disabled="" checked="" data-task-list-item-id="0" /> 작업1</li>
                     <li><input type="checkbox" disabled="" data-task-list-item-id="1" /> 작업2</li>
                    </ul>""";
            HtmlComparisonUtil.assertBodySubtreeEquals(expectedRenderedHtmlBody, actualHtml, false);
        }

        @Test
        @DisplayName("모든 인라인 스팬 연결 해제 (unlinkAllInlineSpan)")
        void modify_unlinkAllInlineSpans() {
            String initialRawText = "Hello #[WorldTag](1) and @[TestUser](2)!";
            MarkdownContext initialContext = commonMarkAdapter.analyze(initialRawText);

            Consumer<MarkdownModifier> action = MarkdownModifier::unlinkAllInlineSpan;
            MarkdownContext modifiedContext = commonMarkAdapter.modify(initialContext, action);

            String expectedRawText = "Hello #[WorldTag](-) and @[TestUser](-)!"; // MarkdownModifierImpl.getUnlinkedRawText() 결과
            assertEquals(expectedRawText, modifiedContext.getRawText());
            assertTrue(modifiedContext.getLinkedInlineTagIds().isEmpty());
            assertTrue(modifiedContext.getLinkedInlineMentionTargetIds().isEmpty());

            String actualHtml = modifiedContext.getRenderedHtml();
            String expectedRenderedHtmlBody = """
                    <p>Hello <span data-is-linked="false" class="inline-tag">#WorldTag</span> and <span data-is-linked="false" class="inline-mention">@TestUser</span>!</p>""";
            HtmlComparisonUtil.assertBodySubtreeEquals(expectedRenderedHtmlBody, actualHtml, false);
        }

        @Test
        @DisplayName("존재하지 않는 태스크 아이템 ID로 toggle 시 아무 변경 없음")
        void modify_toggleNonExistentTaskListItem() {
            String initialRawText = "- [ ] 작업1";
            MarkdownContext initialContext = commonMarkAdapter.analyze(initialRawText);
            int nonExistentTaskItemId = 99;

            Consumer<MarkdownModifier> action = modifier -> modifier.toggleTaskListItem(nonExistentTaskItemId, true);
            MarkdownContext modifiedContext = commonMarkAdapter.modify(initialContext, action);

            assertSame(initialContext, modifiedContext);
            assertEquals(initialRawText, modifiedContext.getRawText());
        }

        @Test
        @DisplayName("수정 사항 없을 시 (applyModifyToRawText가 null 반환 시) 기존 컨텍스트 반환")
        void modify_noChanges_returnsCurrentContext() {
            String initialRawText = "변경 없는 텍스트";
            MarkdownContext initialContext = commonMarkAdapter.analyze(initialRawText);

            Consumer<MarkdownModifier> noAction = modifier -> {
            };
            MarkdownContext modifiedContext = commonMarkAdapter.modify(initialContext, noAction);

            assertSame(initialContext, modifiedContext, "수정 사항이 없으면 기존 컨텍스트 객체가 반환되어야 합니다.");
            assertEquals(initialRawText, modifiedContext.getRawText());
        }
    }
}