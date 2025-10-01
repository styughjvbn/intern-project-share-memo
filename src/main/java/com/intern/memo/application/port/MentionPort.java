package com.intern.memo.application.port;


import com.intern.memo.domain.mention.Mention;

import java.util.List;
import java.util.Map;

public interface MentionPort {
    List<Mention> saveAll(List<Mention> mention);
    List<Mention> loadAllByMemoId(Long memoId);
    Map<Long, List<Mention>> loadAllInMemos(List<Long> memoIds);
    void deleteAll(List<Mention> mentionIds);
}
