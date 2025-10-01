package com.intern.memo.application.service;


import com.intern.memo.application.dto.TagDetail;
import com.intern.memo.application.port.MemoQueryPort;
import com.intern.memo.application.port.TagPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.tag.Tag;
import com.intern.memo.domain.tag.Tags;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TagService {
    private final TagPort tagPort;
    private final MemoQueryPort memoQueryPort;

    @Transactional
    public Tag createTag(OfficeUser officeUser, String tagName) {
        Tag newTag = Tag.withoutId(officeUser.userNo(), officeUser.officeNo(), tagName);

        return tagPort.save(newTag);
    }

    @Transactional
    public Tag updateTag(Long tagId, String newTagName) {
        Tag tag = tagPort.load(tagId);
        tag.update(newTagName);

        return tagPort.save(tag);
    }

    @Transactional
    public void deleteTag(OfficeUser officeUser, Long tagId) {
        //TODO: Setting userSetting.TagDeletionMemoHandlingType 에 따른 메모 처리 이벤트 발행

        tagPort.delete(tagId);
    }

    @Transactional
    public List<Tag> linkTagsToMemo(OfficeUser officeUser, List<Long> tagIds, Long memoId) {
        Tags existsTags = Tags.from(tagPort.loadAll(tagIds));
        existsTags.verifyAllExist(tagIds);
        // user가 생성한 태그인지 검증, 아닐 시 예외 발생
        existsTags.verifyOwner(officeUser.userNo());
        tagPort.saveAllMemoTagLink(existsTags.getTagIds(), memoId);

        return existsTags.getTags();
    }

    @Transactional
    public void unlinkTagsFromMemo(List<Long> tagIds, Long memoId) {
        //존재하지않는 tagId 전달시 무시
        tagPort.deleteAllMemoTagLink(tagIds, memoId);
    }

    @Transactional
    public List<Tag> updateMemoTagLinks(OfficeUser officeUser, Long memoId, List<Long> newTagIds) {
        List<Tag> linkedTags = tagPort.loadAllByMemoId(memoId);
        Set<Long> desiredTagIdsSet = new HashSet<>(newTagIds);

        List<Tag> TagsToUnlink = linkedTags.stream()
                .filter(tag -> !desiredTagIdsSet.contains(tag.getId()))
                .toList();

        Set<Long> linkedTagIdsSet = linkedTags.stream()
                .map(Tag::getId)
                .collect(Collectors.toSet());
        List<Long> TagIdsToLink = desiredTagIdsSet.stream()
                .filter(tagId -> !linkedTagIdsSet.contains(tagId))
                .toList();

        boolean changed = false;

        if (!TagsToUnlink.isEmpty()) {
            unlinkTagsFromMemo(TagsToUnlink.stream().map(Tag::getId).toList(), memoId);
            changed = true;
        }

        if (!TagIdsToLink.isEmpty()) {
            linkTagsToMemo(officeUser, TagIdsToLink, memoId);
            changed = true;
        }

        if (changed) {
            return tagPort.loadAllByMemoId(memoId);
        } else {
            return linkedTags;
        }
    }

    @Transactional(readOnly = true)
    public List<TagDetail> readPersonalTags(OfficeUser officeUser) {
        return tagPort.loadAllPersonalTagDetail(officeUser);
    }

    @Transactional(readOnly = true)
    public List<TagDetail> readSharedTags(OfficeUser officeUser) {
        List<Long> accessibleMemoIdsWithoutMine = memoQueryPort.loadAllAccessibleMemoIdWithoutMine(officeUser);
        return tagPort.loadAllTagDetailInMemos(accessibleMemoIdsWithoutMine);
    }
}
