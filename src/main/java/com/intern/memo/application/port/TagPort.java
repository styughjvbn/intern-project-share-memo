package com.intern.memo.application.port;


import com.intern.memo.application.dto.TagDetail;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.tag.Tag;

import java.util.List;
import java.util.Map;

public interface TagPort {
    Tag save(Tag tag);

    Tag load(Long tagId);

    //TODO: void delete(Tag tag) 로 변경
    void delete(Long tagId);

    List<Tag> loadAll(List<Long> tagIds);

    List<TagDetail> loadAllPersonalTagDetail(OfficeUser officeUser);

    List<TagDetail> loadAllTagDetailInMemos(List<Long> memoIds);

    Map<Long, List<Tag>> loadAllInMemos(List<Long> memoIds);

    List<Tag> loadAllByMemoId(Long memoId);

    void saveAllMemoTagLink(List<Long> tagIds, Long memoId);

    void deleteAllMemoTagLink(List<Long> tagIds, Long memoId);
}
