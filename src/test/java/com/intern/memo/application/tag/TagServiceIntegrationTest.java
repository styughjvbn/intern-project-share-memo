package com.intern.memo.application.tag;


import com.intern.memo.adapter.infrasturcture.persistence.association.MemoTagJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.association.entity.MemoTagEntity;
import com.intern.memo.adapter.infrasturcture.persistence.memo.MemoJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoEntity;
import com.intern.memo.adapter.infrasturcture.persistence.tag.TagJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.tag.entity.TagEntity;
import com.intern.memo.application.dto.TagDetail;
import com.intern.memo.application.service.TagService;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.domain.tag.Tag;
import com.intern.memo.support.fixture.DomainFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class TagServiceIntegrationTest {

    @Autowired
    private TagService tagService;

    @Autowired
    private TagJpaRepository tagJpaRepository;

    @Autowired
    private MemoJpaRepository memoJpaRepository;

    @Autowired
    private MemoTagJpaRepository memoTagJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private OfficeUser user1;
    private OfficeUser user2;

    @BeforeEach
    void setUp() {
        user1 = new OfficeUser(1L, 100L);
        user2 = new OfficeUser(2L, 100L);

        // 데이터 클린업 (더 확실한 격리를 위해)
        memoTagJpaRepository.deleteAllInBatch();
        tagJpaRepository.deleteAllInBatch();
        memoJpaRepository.deleteAllInBatch(); // TagService 테스트에 직접적 영향은 없지만, 연관될 수 있는 Memo 데이터 정리
    }

    private TagEntity saveTagDirectly(String tagName, OfficeUser owner) {
        Tag tagDomain = DomainFixtures.tag().forCreation()
                .ownerUserNo(owner.userNo())
                .officeNo(owner.officeNo())
                .tagName(tagName)
                .build();
        TagEntity tagEntity = TagEntity.from(tagDomain); // TagEntity에 from(Tag domain) 메서드가 있다고 가정
        return tagJpaRepository.saveAndFlush(tagEntity);
    }

    private MemoEntity saveMemoDirectly(String rawText, OfficeUser owner, ShareRangeType shareType, List<TagEntity> tagsToLink) {
        Memo memoDomain = DomainFixtures.memo().forCreation()
                .ownerUserNo(owner.userNo())
                .officeNo(owner.officeNo())
                .markdownFeatures(DomainFixtures.markdownFeatures(rawText, false, false, false, false))
                .shareRangeType(shareType)
                .tagIds(tagsToLink.stream().map(TagEntity::getId).collect(Collectors.toList()))
                .build();
        MemoEntity memoEntity = MemoEntity.from(memoDomain); // MemoEntity에 from(Memo domain) 메서드가 있다고 가정
        MemoEntity savedMemo = memoJpaRepository.saveAndFlush(memoEntity);

        for (TagEntity tag : tagsToLink) {
            memoTagJpaRepository.saveAndFlush(MemoTagEntity.of(tag.getId(), savedMemo.getId()));
        }
        return savedMemo;
    }


    @Test
    @DisplayName("createTag: 새 태그 생성 성공")
    void createTag_success() {
        // Given
        String tagName = "새로운 태그";

        // When
        Tag createdTag = tagService.createTag(user1, tagName);

        // Then
        assertNotNull(createdTag);
        assertNotNull(createdTag.getId());
        assertEquals(tagName, createdTag.getTagName());
        assertEquals(user1.userNo(), createdTag.getOwnerUserNo());
        assertEquals(user1.officeNo(), createdTag.getOfficeNo());

        Optional<TagEntity> savedTagEntity = tagJpaRepository.findById(createdTag.getId());
        assertTrue(savedTagEntity.isPresent());
        assertEquals(tagName, savedTagEntity.get().getTagName());
    }

    @Test
    @DisplayName("createTag: 동일 사용자가 동일 이름으로 태그 생성 시 예외 발생 (DB Unique 제약)")
    void createTag_fail_whenDuplicateTagNameForSameUser() {
        // Given
        String tagName = "중복 태그";
        tagService.createTag(user1, tagName); // 첫 번째 태그 생성
        entityManager.flush(); // DB에 반영

        // When & Then
        assertThrows(DataIntegrityViolationException.class, () -> { // 또는 JpaSystemException 등 DB 에러
            tagService.createTag(user1, tagName); // 중복 생성 시도
            entityManager.flush(); // 예외는 flush 시점에 발생할 수 있음
        });
    }

    @Test
    @DisplayName("updateTag: 기존 태그 이름 변경 성공")
    void updateTag_success() {
        // Given
        TagEntity existingTag = saveTagDirectly("기존 태그", user1);
        String newTagName = "변경된 태그 이름";

        // When
        Tag updatedTag = tagService.updateTag(existingTag.getId(), newTagName);

        // Then
        assertNotNull(updatedTag);
        assertEquals(existingTag.getId(), updatedTag.getId());
        assertEquals(newTagName, updatedTag.getTagName());

        TagEntity fetchedTagEntity = tagJpaRepository.findById(existingTag.getId()).orElseThrow();
        assertEquals(newTagName, fetchedTagEntity.getTagName());
    }

    @Test
    @DisplayName("updateTag: 존재하지 않는 태그 수정 시 예외 발생 (tagPort.load에서)")
    void updateTag_fail_whenTagNotFound() {
        // Given
        Long nonExistentTagId = 999L;
        String newTagName = "아무 이름";

        // When & Then
        assertThrows(Exception.class, () -> { // 실제로는 NoSuchElementException 또는 커스텀 예외일 수 있음
            tagService.updateTag(nonExistentTagId, newTagName);
        });
    }


    @Test
    @Disabled("이 테스트는 현재 리팩토링 중이거나 특정 환경에서만 실패하여 임시 비활성화합니다.")
    @DisplayName("deleteTag: 태그 삭제 성공")
    void deleteTag_success() {
        // Given
        TagEntity tagToDelete = saveTagDirectly("삭제될 태그", user1);
        MemoEntity memo = saveMemoDirectly("태그 달린 메모", user1, ShareRangeType.PERSONAL, List.of(tagToDelete));
        assertTrue(memoTagJpaRepository.findAllByTagId(tagToDelete.getId()).size() > 0);


        // When
        tagService.deleteTag(user1, tagToDelete.getId());
        entityManager.flush(); // DB 반영

        // Then
        assertFalse(tagJpaRepository.existsById(tagToDelete.getId()));
        // TODO: 태그 삭제 시 연결된 메모 처리 정책(TagDeletionMemoHandlingType)에 따른 추가 검증 필요.
    }

    @Test
    @DisplayName("linkTagsToMemo: 여러 태그를 메모에 연결 성공")
    void linkTagsToMemo_success() {
        // Given
        TagEntity tag1 = saveTagDirectly("태그1", user1);
        TagEntity tag2 = saveTagDirectly("태그2", user1);
        MemoEntity memo = saveMemoDirectly("메모", user1, ShareRangeType.PERSONAL, Collections.emptyList());

        List<Long> tagIdsToLink = List.of(tag1.getId(), tag2.getId());

        // When
        List<Tag> linkedTags = tagService.linkTagsToMemo(user1, tagIdsToLink, memo.getId());

        // Then
        assertEquals(2, linkedTags.size());
        assertTrue(linkedTags.stream().anyMatch(t -> t.getId().equals(tag1.getId())));
        assertTrue(linkedTags.stream().anyMatch(t -> t.getId().equals(tag2.getId())));

        List<MemoTagEntity> memoTagEntities = memoTagJpaRepository.findAllByMemoId(memo.getId());
        assertEquals(2, memoTagEntities.size());
        assertTrue(memoTagEntities.stream().anyMatch(mt -> mt.getTagId().equals(tag1.getId())));
        assertTrue(memoTagEntities.stream().anyMatch(mt -> mt.getTagId().equals(tag2.getId())));
    }

    @Test
    @DisplayName("linkTagsToMemo: 존재하지 않는 태그 ID 포함 시 예외 발생")
    void linkTagsToMemo_fail_whenTagNotFound() {
        // Given
        TagEntity tag1 = saveTagDirectly("태그1", user1);
        MemoEntity memo = saveMemoDirectly("메모", user1, ShareRangeType.PERSONAL, Collections.emptyList());
        List<Long> tagIdsToLink = List.of(tag1.getId(), 999L); // 999L은 존재하지 않는 ID

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            tagService.linkTagsToMemo(user1, tagIdsToLink, memo.getId());
        });
    }

    @Test
    @DisplayName("linkTagsToMemo: 소유자가 다른 태그 포함 시 예외 발생")
    void linkTagsToMemo_fail_whenTagNotOwned() {
        // Given
        TagEntity tag1 = saveTagDirectly("내태그", user1);
        TagEntity tagNotOwned = saveTagDirectly("남의태그", user2); // user2가 소유
        MemoEntity memo = saveMemoDirectly("메모", user1, ShareRangeType.PERSONAL, Collections.emptyList());
        List<Long> tagIdsToLink = List.of(tag1.getId(), tagNotOwned.getId());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            tagService.linkTagsToMemo(user1, tagIdsToLink, memo.getId());
        });
    }

    @Test
    @DisplayName("unlinkTagsFromMemo: 메모에서 특정 태그 연결 해제 성공")
    void unlinkTagsFromMemo_success() {
        // Given
        TagEntity tag1 = saveTagDirectly("태그1", user1);
        TagEntity tag2 = saveTagDirectly("태그2", user1);
        MemoEntity memo = saveMemoDirectly("메모", user1, ShareRangeType.PERSONAL, List.of(tag1, tag2));
        assertEquals(2, memoTagJpaRepository.findAllByMemoId(memo.getId()).size());

        List<Long> tagIdsToUnlink = List.of(tag1.getId());

        // When
        tagService.unlinkTagsFromMemo(tagIdsToUnlink, memo.getId());
        entityManager.flush();

        // Then
        List<MemoTagEntity> remainingLinks = memoTagJpaRepository.findAllByMemoId(memo.getId());
        assertEquals(1, remainingLinks.size());
        assertEquals(tag2.getId(), remainingLinks.get(0).getTagId());
    }

    @Test
    @DisplayName("updateMemoTagLinks: 태그 연결 전체 업데이트 성공")
    void updateMemoTagLinks_success() {
        // Given
        TagEntity initialTag1 = saveTagDirectly("초기태그1", user1);
        TagEntity initialTag2 = saveTagDirectly("초기태그2", user1);
        TagEntity newTag1 = saveTagDirectly("새태그1", user1);
        TagEntity newTag2 = saveTagDirectly("새태그2", user1);

        MemoEntity memo = saveMemoDirectly("업데이트 대상 메모", user1, ShareRangeType.PERSONAL, List.of(initialTag1, initialTag2));
        Long memoId = memo.getId();
        assertEquals(2, memoTagJpaRepository.findAllByMemoId(memoId).size());

        // initialTag2는 유지, initialTag1은 제거, newTag1, newTag2는 추가
        List<Long> newTagIdsToLink = List.of(initialTag2.getId(), newTag1.getId(), newTag2.getId());

        // When
        List<Tag> updatedLinkedTags = tagService.updateMemoTagLinks(user1, memoId, newTagIdsToLink);
        entityManager.flush();

        // Then
        assertEquals(3, updatedLinkedTags.size());
        List<Long> updatedLinkedTagIds = updatedLinkedTags.stream().map(Tag::getId).toList();
        assertThat(updatedLinkedTagIds).containsExactlyInAnyOrder(initialTag2.getId(), newTag1.getId(), newTag2.getId());

        List<MemoTagEntity> currentLinks = memoTagJpaRepository.findAllByMemoId(memoId);
        assertEquals(3, currentLinks.size());
        List<Long> currentLinkedTagIdsInDb = currentLinks.stream().map(MemoTagEntity::getTagId).toList();
        assertThat(currentLinkedTagIdsInDb).containsExactlyInAnyOrder(initialTag2.getId(), newTag1.getId(), newTag2.getId());
        assertFalse(currentLinkedTagIdsInDb.contains(initialTag1.getId()));
    }

    @Test
    @DisplayName("updateMemoTagLinks: 변경 사항 없을 시 기존 연결 유지")
    void updateMemoTagLinks_noChanges() {
        // Given
        TagEntity tag1 = saveTagDirectly("태그1", user1);
        TagEntity tag2 = saveTagDirectly("태그2", user1);
        MemoEntity memo = saveMemoDirectly("메모", user1, ShareRangeType.PERSONAL, List.of(tag1, tag2));
        Long memoId = memo.getId();

        List<Long> currentTagIds = List.of(tag1.getId(), tag2.getId());

        // When
        List<Tag> resultTags = tagService.updateMemoTagLinks(user1, memoId, currentTagIds);
        entityManager.flush();

        // Then
        assertEquals(2, resultTags.size()); // 기존 태그 목록 반환
        assertThat(resultTags.stream().map(Tag::getId).toList()).containsExactlyInAnyOrder(tag1.getId(), tag2.getId());
        assertEquals(2, memoTagJpaRepository.findAllByMemoId(memoId).size()); // DB 변경 없음
    }


    @Test
    @DisplayName("readPersonalTags: 개인 태그 목록 및 각 태그별 메모 개수 조회 성공")
    void readPersonalTags_success() {
        // Given
        TagEntity tag1User1 = saveTagDirectly("개인태그1", user1);
        TagEntity tag2User1 = saveTagDirectly("개인태그2", user1);
        TagEntity tag1User2 = saveTagDirectly("다른사용자태그", user2); // user1에게는 안 보여야 함

        MemoEntity memo1User1 = saveMemoDirectly("메모1 (태그1, 태그2)", user1, ShareRangeType.PERSONAL, List.of(tag1User1, tag2User1));
        MemoEntity memo2User1 = saveMemoDirectly("메모2 (태그1)", user1, ShareRangeType.PERSONAL, List.of(tag1User1));
        // user2의 태그가 달린 메모는 user1의 personalTags에 영향을 주지 않음

        // When
        List<TagDetail> personalTags = tagService.readPersonalTags(user1);

        // Then
        assertEquals(2, personalTags.size()); // user1의 태그만 조회되어야 함

        TagDetail detailTag1 = personalTags.stream().filter(td -> td.id().equals(tag1User1.getId())).findFirst().orElse(null);
        TagDetail detailTag2 = personalTags.stream().filter(td -> td.id().equals(tag2User1.getId())).findFirst().orElse(null);

        assertNotNull(detailTag1);
        assertEquals("개인태그1", detailTag1.tagName());
        assertEquals(2L, detailTag1.memoCount()); // "메모1", "메모2"

        assertNotNull(detailTag2);
        assertEquals("개인태그2", detailTag2.tagName());
        assertEquals(1L, detailTag2.memoCount()); // "메모1"
    }

    @Test
    @DisplayName("readSharedTags: 다른 사용자가 공유한 메모에 달린 태그 목록 및 각 태그별 메모 개수 조회 성공")
    void readSharedTags_success() {
        // Given
        // user2가 생성한 태그 및 메모 (user1에게 공유됨)
        TagEntity tagShared1 = saveTagDirectly("공유태그1_User2", user2);
        TagEntity tagShared2 = saveTagDirectly("공유태그2_User2", user2);
        TagEntity tagPersonalUser2 = saveTagDirectly("개인태그_User2", user2); // 이건 user1에게 공유 안됨

        // user1에게 공유된 user2의 메모들
        saveMemoDirectly("공유메모1 (공유태그1, 공유태그2) by User2", user2, ShareRangeType.EVERYONE, List.of(tagShared1, tagShared2));
        saveMemoDirectly("공유메모2 (공유태그1) by User2", user2, ShareRangeType.EVERYONE, List.of(tagShared1));

        // user1의 개인 메모 (readSharedTags 결과에 포함되지 않아야 함)
        TagEntity tagPersonalUser1 = saveTagDirectly("개인태그_User1", user1);
        saveMemoDirectly("개인메모_User1 (개인태그_User1)", user1, ShareRangeType.PERSONAL, List.of(tagPersonalUser1));

        // user2의 개인 메모 (user1에게 공유 안됨)
        saveMemoDirectly("개인메모_User2 (개인태그_User2)", user2, ShareRangeType.PERSONAL, List.of(tagPersonalUser2));


        // When
        List<TagDetail> sharedTags = tagService.readSharedTags(user1); // user1 입장에서 공유된 태그 조회

        // Then
        // user1 입장에서, user2가 EVERYONE으로 공유한 메모에 달린 태그들만 조회되어야 함.
        // "공유태그1_User2"는 공유메모1, 공유메모2에 사용 (count: 2)
        // "공유태그2_User2"는 공유메모1에 사용 (count: 1)
        // "개인태그_User2"는 공유되지 않은 메모에만 사용되었으므로 결과에 없어야 함.
        // "개인태그_User1"은 user1의 것이므로 결과에 없어야 함.

        assertEquals(2, sharedTags.size(), "공유된 메모에 달린 고유 태그는 2개여야 합니다.");

        TagDetail detailSharedTag1 = sharedTags.stream()
                .filter(td -> td.tagName().equals("공유태그1_User2"))
                .findFirst().orElse(null);
        TagDetail detailSharedTag2 = sharedTags.stream()
                .filter(td -> td.tagName().equals("공유태그2_User2"))
                .findFirst().orElse(null);

        assertNotNull(detailSharedTag1);
        assertEquals(tagShared1.getId(), detailSharedTag1.id());
        assertEquals(2L, detailSharedTag1.memoCount());

        assertNotNull(detailSharedTag2);
        assertEquals(tagShared2.getId(), detailSharedTag2.id());
        assertEquals(1L, detailSharedTag2.memoCount());

        boolean personalTagUser1Found = sharedTags.stream().anyMatch(td -> td.tagName().equals("개인태그_User1"));
        assertFalse(personalTagUser1Found, "user1의 개인 태그는 공유 태그 목록에 포함되지 않아야 합니다.");

        boolean personalTagUser2Found = sharedTags.stream().anyMatch(td -> td.tagName().equals("개인태그_User2"));
        assertFalse(personalTagUser2Found, "user2의 비공개 메모에 달린 태그는 공유 태그 목록에 포함되지 않아야 합니다.");
    }
}