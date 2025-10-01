package com.intern.memo.application.port;

import com.intern.memo.application.dto.MemoQueryFilter;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.Reaction;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface MemoQueryPort {
    Memo load(Long memoId);
    List<Memo> loadAllAccessibleMemo(OfficeUser officeUser, MemoQueryFilter memoQueryFilter, Pageable pageable);
    List<Long> loadAllAccessibleMemoId(OfficeUser officeUser);
    List<Long> loadAllAccessibleMemoIdInMemos(OfficeUser officeUser, List<Long> memoIds);
    List<Long> loadAllAccessibleMemoIdWithoutMine(OfficeUser officeUser);
    String loadHtmlText(Long memoId);
    Map<Long, String> loadAllHtmlTextInMemos(List<Long> memoIds);
    List<Long> loadAllReferenceBacklink(Long memoId);
    Map<Long, List<Long>> loadAllReferenceBacklinksInMemos(List<Long> memoIds);
    List<Reaction> loadAllReaction(Long memoId);
    Map<Long, List<Reaction>> loadAllReactionInMemos(List<Long> memoIds);
    String loadRawText(Long memoId);
}
