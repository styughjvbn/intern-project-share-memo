package com.intern.memo.application.port;

import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.Reaction;

import java.util.List;

public interface MemoPort {
    Memo save(Memo memo);
    Memo saveWithHtml(Memo memo, String html);
    //TODO: void delete(Memo memo) 로 변경 검토
    void delete(Long memoId);
    void saveReaction(Reaction reaction);
    void deleteReaction(Reaction reaction);
    void saveReferencingRelation(Long memoId, List<Long> otherMemoIds);
    void deleteReferencingRelation(Long memoId, List<Long> otherMemoIds);
    void deleteAllReferenceRelation(Long memoId);
    boolean existsAll(List<Long> memoIds);
}
