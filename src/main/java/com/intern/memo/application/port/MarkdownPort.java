package com.intern.memo.application.port;


import com.intern.memo.application.dto.MarkdownContext;

import java.util.function.Consumer;


public interface MarkdownPort {
    MarkdownContext analyze(String rawText);
    /**
     * Markdown 내용을 수정하고 동기화(및 재분석)한 후 업데이트된 컨텍스트를 반환합니다.
     * @param currentContext 현재 Markdown 컨텍스트
     * @param modificationActions 수정을 정의하는 Consumer (예: modifier -> modifier.toggleTaskListItem(...))
     * @return 수정 및 재분석이 완료된 새로운 MarkdownContext
     */
    MarkdownContext modify(MarkdownContext currentContext, Consumer<MarkdownModifier> modificationActions);
}
