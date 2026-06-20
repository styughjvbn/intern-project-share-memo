package com.intern.memo.application.memo;


import com.intern.memo.adapter.infrasturcture.persistence.association.MemoTagJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.association.entity.MemoTagEntity;
import com.intern.memo.adapter.infrasturcture.persistence.fileasset.FileAssetJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.fileasset.entity.FileAssetEntity;
import com.intern.memo.adapter.infrasturcture.persistence.memo.MemoJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.memo.MemoReferenceJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.memo.ReactionJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoEntity;
import com.intern.memo.adapter.infrasturcture.persistence.mention.MentionJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.tag.TagJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.tag.entity.TagEntity;
import com.intern.memo.application.dto.MemoDetail;
import com.intern.memo.application.port.MemoQueryPort;
import com.intern.memo.application.service.MemoService;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.Reaction;
import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.domain.tag.Tag;
import com.intern.memo.support.fixture.DomainFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
public class MemoServiceIntegrationTest {

    @Autowired
    private MemoService memoService;

    // Autowired Ports (실제 어댑터 구현체 주입)
    @Autowired
    private MemoQueryPort memoQueryPort; // MemoQueryAdapter

    @Autowired
    private MemoJpaRepository memoJpaRepository;
    @Autowired
    private TagJpaRepository tagJpaRepository;
    @Autowired
    private MentionJpaRepository mentionJpaRepository;
    @Autowired
    private FileAssetJpaRepository fileAssetJpaRepository;
    @Autowired
    private MemoTagJpaRepository memoTagJpaRepository;
    @Autowired
    private MemoReferenceJpaRepository memoReferenceJpaRepository;
    @Autowired
    private ReactionJpaRepository reactionJpaRepository;


    @Autowired
    private EntityManager entityManager;

    private OfficeUser user1;
    private OfficeUser user2;

    // Helper Entities for setup
    private TagEntity existingTagUser1;
    private FileAssetEntity existingFileUser1_unattached;
    private MemoEntity existingReferencedMemo1;
    private MemoEntity existingReferencedMemo2;


    @BeforeEach
    void setUp() {
        user1 = new OfficeUser(1L, 100L);
        user2 = new OfficeUser(2L, 100L);

        // Clean up related tables
        // 순서 중요 (FK 제약 고려)
        memoTagJpaRepository.deleteAllInBatch();
        memoReferenceJpaRepository.deleteAllInBatch();
        reactionJpaRepository.deleteAllInBatch();
        mentionJpaRepository.deleteAllInBatch();
        fileAssetJpaRepository.deleteAllInBatch(); // FileAsset은 Memo와 연결될 수 있으므로 Memo보다 먼저
        memoJpaRepository.deleteAllInBatch();
        tagJpaRepository.deleteAllInBatch();

        // 공통적으로 사용될 수 있는 엔티티 미리 생성
        existingTagUser1 = saveTagDirectly("미리존재하는태그", user1);
        existingFileUser1_unattached = saveTextFileAssetDirectly("미첨부파일.txt", user1, null, false);

        MemoEntity otherMemo = saveMemoDirectly("다른메모", user2, ShareRangeType.PERSONAL, Collections.emptyList());


        existingReferencedMemo1 = saveMemoDirectly("참조될메모1", user1, ShareRangeType.PERSONAL, Collections.emptyList());
        existingReferencedMemo2 = saveMemoDirectly("참조될메모2", user2, ShareRangeType.EVERYONE, Collections.emptyList());

        entityManager.flush();
        entityManager.clear();
    }

    private TagEntity saveTagDirectly(String tagName, OfficeUser owner) {
        Tag tagDomain = DomainFixtures.tag().forCreation()
                .ownerUserNo(owner.userNo())
                .officeNo(owner.officeNo())
                .tagName(tagName)
                .build();
        TagEntity tagEntity = TagEntity.from(tagDomain);
        return tagJpaRepository.saveAndFlush(tagEntity);
    }

    private MemoEntity saveMemoDirectly(String rawText, OfficeUser owner, ShareRangeType shareType, List<TagEntity> tagsToLink) {
        List<Long> tagIds = tagsToLink != null ? tagsToLink.stream().map(TagEntity::getId).collect(Collectors.toList()) : Collections.emptyList();
        Memo memoDomain = DomainFixtures.memo().forCreation()
                .ownerUserNo(owner.userNo())
                .officeNo(owner.officeNo())
                .markdownFeatures(DomainFixtures.markdownFeatures(rawText, false, false, false, false))
                .shareRangeType(shareType)
                .tagIds(tagIds) // Pass tag IDs
                .build();
        MemoEntity memoEntity = MemoEntity.from(memoDomain);
        MemoEntity savedMemo = memoJpaRepository.saveAndFlush(memoEntity);

        if (tagsToLink != null) {
            for (TagEntity tag : tagsToLink) {
                memoTagJpaRepository.saveAndFlush(MemoTagEntity.of(tag.getId(), savedMemo.getId()));
            }
        }
        return savedMemo;
    }

    private FileAssetEntity saveTextFileAssetDirectly(String fileName, OfficeUser owner, Long memoId, boolean isDeleted) {
        FileAsset domain = DomainFixtures.fileAsset() // withId 또는 forCreation 사용 결정 필요
                .ownerUserNo(owner.userNo())
                .officeNo(owner.officeNo())
                .fileName(fileName)
                .mimeType("text/plain") // 기본값
                .storagePath("/test/" + fileName)
                .memoId(memoId)
                .isDeleted(isDeleted)
                .build();
        if (domain.getId() == null && !isDeleted) { // forCreation으로 만들어졌고, 삭제 상태가 아니라면
            domain = DomainFixtures.fileAsset().forCreation()
                    .ownerUserNo(owner.userNo()).officeNo(owner.officeNo()).fileName(fileName)
                    .mimeType("application/octet-stream").storagePath("/test/" + fileName).memoId(memoId)
                    .build();
        }
        FileAssetEntity entity = FileAssetEntity.from(domain);
        return fileAssetJpaRepository.saveAndFlush(entity);
    }


    @Test
    @DisplayName("createMemo: 새 메모 생성 (인라인 태그/멘션, 첨부파일, 참조메모 포함)")
    void createMemo_success_withAllRelations() {
        // Given
        // MarkdownPort.analyze가 반환할 Mocked MarkdownContext 설정
        // 실제 CommonMarkAdapter가 동작하므로, 실제 rawText를 기반으로 context가 생성됨
        String rawText = "새 메모 #[미리존재하는태그](" + existingTagUser1.getId() + ") @[user2](" + user2.userNo() + ") 입니다.";

        List<Long> attachedFileIds = List.of(existingFileUser1_unattached.getId());
        ShareRangeType shareRange = ShareRangeType.EVERYONE;
        List<Long> referencingMemoIds = List.of(existingReferencedMemo1.getId(), existingReferencedMemo2.getId());

        // When
        MemoDetail memoDetail = memoService.createMemo(user1, rawText, attachedFileIds, shareRange, referencingMemoIds);
        Long createdMemoId = memoDetail.id();
        entityManager.flush();
        entityManager.clear();

        // Then
        assertNotNull(memoDetail);
        assertNotNull(createdMemoId);

        MemoEntity savedMemo = memoJpaRepository.findById(createdMemoId).orElseThrow();
        String savedHtml = memoQueryPort.loadHtmlText(createdMemoId);
        assertEquals(user1.userNo(), savedMemo.getOwnerUserNo());
        assertEquals(rawText, savedMemo.getRawText()); // MarkdownFeatures에 저장된 rawText
        assertTrue(savedHtml.contains("#미리존재하는태그"));
        assertTrue(savedHtml.contains("@user2")); // CommonMarkAdapter가 렌더링


        // 1. 태그 검증
        List<Tag> linkedTags = memoDetail.tags();
        assertEquals(1, linkedTags.size());
        assertEquals(existingTagUser1.getId(), linkedTags.get(0).getId());
        assertTrue(memoTagJpaRepository.existsByMemoIdAndTagId(createdMemoId, existingTagUser1.getId()));

        // 2. 멘션 검증
        // CommonMarkAdapter가 @[label](id) 에서 user2.userNo()를 추출해야 함.
        assertEquals(1, memoDetail.mentions().size());
        assertEquals(user2.userNo(), memoDetail.mentions().get(0).getTargetId());
        assertTrue(mentionJpaRepository.existsByMemoIdAndTargetId(createdMemoId, user2.userNo()));

        // 3. 첨부파일 검증
        assertEquals(1, memoDetail.attachedFileAssets().size());
        assertEquals(existingFileUser1_unattached.getId(), memoDetail.attachedFileAssets().get(0).getId());
        FileAssetEntity fileEntity = fileAssetJpaRepository.findById(existingFileUser1_unattached.getId()).orElseThrow();
        assertEquals(createdMemoId, fileEntity.getMemoId());
        assertNotNull(fileEntity.getMemoId());

        // 4. 참조메모 검증
        assertEquals(referencingMemoIds.size(), memoDetail.referencingMemoIds().size());
        referencingMemoIds.forEach(refId -> {
            assertTrue(memoReferenceJpaRepository.existsByMemoIdAndReferencedMemoId(createdMemoId, refId));
        });
    }

    @Test
    @DisplayName("updateMemo: 메모 전체 업데이트 성공")
    void updateMemo_success() {
        // Given: 초기 메모 생성 시 사용될 태그 및 멘션 대상 ID 준비
        Long oldUserId = 10L; // 테스트에서 사용할 ID
        TagEntity oldTagEntity = saveTagDirectly("oldTag", user1); // 이 태그의 ID를 사용합니다.

        String originalRawText = String.format("원본 내용 #[oldTag](%d) @[oldUser](%d)", oldTagEntity.getId(), oldUserId);

        MemoDetail originalMemoDetail = memoService.createMemo(
                user1,
                originalRawText,
                Collections.singletonList(existingFileUser1_unattached.getId()), // @BeforeEach에서 생성된 파일 사용
                ShareRangeType.PERSONAL,
                Collections.singletonList(existingReferencedMemo1.getId()) // @BeforeEach에서 생성된 메모 사용
        );
        Long memoToUpdateId = originalMemoDetail.id(); // getMemo()로 도메인 객체 가져오고 getId()
        entityManager.flush();
        entityManager.clear();

        // 업데이트용 데이터 준비
        TagEntity newTagForUpdate = saveTagDirectly("새로운업데이트태그", user1);
        FileAssetEntity newFileForUpdate = saveTextFileAssetDirectly("업데이트용새파일.txt", user1, null, false);
        MemoEntity newReferencedMemoForUpdate = saveMemoDirectly("새참조메모_업데이트", user1, ShareRangeType.PERSONAL, Collections.emptyList());

        Long updatedMentionTargetId = 20L; // 새로운 멘션 대상 ID
        String updatedRawText = String.format("수정된 내용입니다! #[새로운업데이트태그](%d) @[updatedUser](%d)", newTagForUpdate.getId(), updatedMentionTargetId);
        List<Long> updatedAttachedFileIds = Collections.singletonList(newFileForUpdate.getId());
        ShareRangeType updatedShareRange = ShareRangeType.EVERYONE;
        List<Long> updatedReferencingMemoIds = Collections.singletonList(newReferencedMemoForUpdate.getId());

        // When
        MemoDetail updatedMemoDetail = memoService.updateMemo(
                user1,
                memoToUpdateId,
                updatedRawText,
                updatedAttachedFileIds,
                updatedShareRange,
                updatedReferencingMemoIds
        );
        entityManager.flush();
        entityManager.clear();

        // Then
        assertNotNull(updatedMemoDetail);
        assertEquals(memoToUpdateId, updatedMemoDetail.id());

        MemoEntity updatedMemoEntity = memoJpaRepository.findById(memoToUpdateId).orElseThrow();
        assertEquals(updatedRawText, updatedMemoEntity.getRawText());
        assertEquals(updatedShareRange, updatedMemoEntity.getShareRangeType());

        // 태그 검증: oldTagEntity는 해제, newTagForUpdate 연결
        assertEquals(1, updatedMemoDetail.tags().size()); // MemoDetail의 tags() 사용
        assertEquals(newTagForUpdate.getId(), updatedMemoDetail.tags().get(0).getId());
        assertFalse(memoTagJpaRepository.existsByMemoIdAndTagId(memoToUpdateId, oldTagEntity.getId()));
        assertTrue(memoTagJpaRepository.existsByMemoIdAndTagId(memoToUpdateId, newTagForUpdate.getId()));

        // 멘션 검증: oldUser (ID: oldUserId)는 해제, updatedUser (ID: updatedMentionTargetId) 연결
        assertEquals(1, updatedMemoDetail.mentions().size()); // MemoDetail의 mentions() 사용
        assertEquals(updatedMentionTargetId, updatedMemoDetail.mentions().get(0).getTargetId()); // Mention 도메인 객체의 getTargetId()
        assertFalse(mentionJpaRepository.existsByMemoIdAndTargetId(memoToUpdateId, oldUserId));
        assertTrue(mentionJpaRepository.existsByMemoIdAndTargetId(memoToUpdateId, updatedMentionTargetId));

        // 첨부파일 검증: existingFileUser1_unattached 해제, newFileForUpdate 연결
        assertEquals(1, updatedMemoDetail.attachedFileAssets().size()); // MemoDetail의 attachedFileAssets() 사용
        assertEquals(newFileForUpdate.getId(), updatedMemoDetail.attachedFileAssets().get(0).getId()); // FileAsset 도메인 객체의 getId()

        FileAssetEntity oldFileEntity = fileAssetJpaRepository.findById(existingFileUser1_unattached.getId()).orElseThrow();
        FileAssetEntity newFileEntity = fileAssetJpaRepository.findById(newFileForUpdate.getId()).orElseThrow();

        assertNull(oldFileEntity.getMemoId()); // 연결 해제

        assertEquals(memoToUpdateId, newFileEntity.getMemoId()); // 새 파일 연결
        assertNotNull(newFileEntity.getMemoId()); // isAttached()는 FileAssetEntity에 추가 필요 또는 memoId!=null로 판단

        // 참조메모 검증: existingReferencedMemo1 해제, newReferencedMemoForUpdate 연결
        assertEquals(1, updatedMemoDetail.referencingMemoIds().size());
        assertEquals(newReferencedMemoForUpdate.getId(), updatedMemoDetail.referencingMemoIds().get(0));
        assertFalse(memoReferenceJpaRepository.existsByMemoIdAndReferencedMemoId(memoToUpdateId, existingReferencedMemo1.getId()));
        assertTrue(memoReferenceJpaRepository.existsByMemoIdAndReferencedMemoId(memoToUpdateId, newReferencedMemoForUpdate.getId()));
    }


    @Test
    @DisplayName("softDeleteMemo: 메모 소프트 삭제 및 관련 정보 해제/변경")
    void softDeleteMemo_success() {
        // Given: 삭제할 메모 및 관련 데이터 생성
        TagEntity tagToUnlink = saveTagDirectly("삭제시해제될태그", user1);
        FileAssetEntity fileToSoftDelete = saveTextFileAssetDirectly("삭제시처리될파일.txt", user1, null, false); // 초기 미첨부
        MemoEntity referencedMemo = saveMemoDirectly("참조되는메모_삭제테스트", user1, ShareRangeType.PERSONAL, Collections.emptyList());

        MemoDetail memoDetailToSoftDelete = memoService.createMemo(
                user1,
                "소프트 삭제될 메모입니다. #[삭제시해제될태그](" + tagToUnlink.getId() + ") @[삭제될멘션](30)",
                Collections.singletonList(fileToSoftDelete.getId()),
                ShareRangeType.PERSONAL,
                Collections.singletonList(referencedMemo.getId())
        );
        Long memoId = memoDetailToSoftDelete.id();
        entityManager.flush();
        entityManager.clear();

        // When
        memoService.softDeleteMemo(user1, memoId);
        entityManager.flush();
        entityManager.clear();

        // Then
        // @Where 절 무시하고 삭제된 메모 직접 조회
        MemoEntity softDeletedMemo = (MemoEntity) entityManager.createNativeQuery("select * from memo where id = :id", MemoEntity.class)
                .setParameter("id", memoId)
                .getSingleResult();

        assertTrue(softDeletedMemo.getIsDeleted()); // 또는 getDeletedAt() != null 등 삭제 플래그 확인

        // 1. 파일 에셋 소프트 삭제 확인 (FileAssetService.softDeleteAttachedFileAssets 내부 로직)
        FileAssetEntity fileAsset = (FileAssetEntity) entityManager.createNativeQuery("select * from file_asset where id = :id", FileAssetEntity.class)
                .setParameter("id", fileToSoftDelete.getId())
                .getSingleResult();
        assertTrue(fileAsset.getIsDeleted());

        // 2. 참조 관계 모두 삭제 확인 (MemoPort.deleteAllReferenceRelation 내부 로직)
        assertFalse(memoReferenceJpaRepository.existsByMemoIdOrReferencedMemoId(memoId, memoId));

        // 3. RawText 변경 (인라인 스팬 연결 해제) 확인
        // MarkdownModifier.unlinkAllInlineSpan 로직에 따라 "#[...](-)" 형태로 변경 예상
        String updatedRawText = softDeletedMemo.getRawText();
        System.out.println(updatedRawText);
        assertFalse(updatedRawText.contains("#[삭제시해제될태그](" + tagToUnlink.getId() + ")"));
        assertTrue(updatedRawText.contains("#[삭제시해제될태그](-)")); // 변경된 형태
        assertFalse(updatedRawText.contains("@[삭제될멘션](30)"));
        assertTrue(updatedRawText.contains("@[삭제될멘션](-)"));   // 변경된 형태

        // 4. 태그 연결 해제 확인 (TagService.updateMemoTagLinks -> emptyList)
        assertFalse(memoTagJpaRepository.existsByMemoIdAndTagId(memoId, tagToUnlink.getId()));
        assertEquals(0, memoTagJpaRepository.countByMemoId(memoId));

        // 5. 멘션 연결 해제 확인 (MentionService.updateUserMentions -> emptyList)
        assertFalse(mentionJpaRepository.existsByMemoIdAndTargetId(memoId, 30L));
        assertEquals(0, mentionJpaRepository.countByMemoId(memoId));
    }

    @Test
    @DisplayName("checkTaskListItem: 태스크 아이템 상태 변경 및 DB 반영")
    void checkTaskListItem_success() {
        // Given
        String initialRawText = "- [ ] 첫 번째 할 일\n- [ ] 두 번째 할 일";
        MemoDetail memoDetail = memoService.createMemo(user1, initialRawText, Collections.emptyList(), ShareRangeType.PERSONAL, Collections.emptyList());
        Long memoId = memoDetail.id();

        // CommonMarkAdapter와 TaskListItemsExtension에 의해 태스크 아이템 ID (idx)가 부여됨
        // 첫 번째 태스크 아이템의 ID는 일반적으로 0, 두 번째는 1.
        // 이 ID는 CommonMarkContext 내부에 저장되고, MarkdownModifierImpl에서 사용됨.
        int firstTaskItemId = 0; // 가정: 첫 번째 태스크의 ID
        int secondTaskItemId = 1; // 가정: 두 번째 태스크의 ID

        entityManager.flush();
        entityManager.clear();

        // When: 첫 번째 태스크 체크
        memoService.checkTaskListItem(memoId, firstTaskItemId, true);
        entityManager.flush();
        entityManager.clear();

        // Then: 첫 번째 태스크 체크 상태 및 관련 MarkdownFeatures 확인
        MemoEntity memoAfterFirstCheck = memoJpaRepository.findById(memoId).orElseThrow();
        assertTrue(memoAfterFirstCheck.getRawText().startsWith("- [x] 첫 번째 할 일") || memoAfterFirstCheck.getRawText().startsWith("- [X] 첫 번째 할 일"));
        assertFalse(memoAfterFirstCheck.getIsTaskAllCompleted()); // 두 번째는 아직 미완료

        // When: 두 번째 태스크 체크
        memoService.checkTaskListItem(memoId, secondTaskItemId, true);
        entityManager.flush();
        entityManager.clear();

        // Then: 모든 태스크 완료 상태 확인
        MemoEntity memoAfterSecondCheck = memoJpaRepository.findById(memoId).orElseThrow();
        assertTrue(memoAfterSecondCheck.getIsTaskAllCompleted());
        assertTrue(memoAfterSecondCheck.getRawText().contains("- [x] 두 번째 할 일") || memoAfterSecondCheck.getRawText().contains("- [X] 두 번째 할 일"));

        // When: 첫 번째 태스크 다시 해제
        memoService.checkTaskListItem(memoId, firstTaskItemId, false);
        entityManager.flush();
        entityManager.clear();

        // Then: 첫 번째 태스크 해제 상태 및 isTaskAllCompleted = false 확인
        MemoEntity memoAfterUncheck = memoJpaRepository.findById(memoId).orElseThrow();
        assertTrue(memoAfterUncheck.getRawText().startsWith("- [ ] 첫 번째 할 일"));
        assertFalse(memoAfterUncheck.getIsTaskAllCompleted());
    }

    // archiveMemo, unArchiveMemo, addReaction, deleteReaction 테스트도 유사한 방식으로 추가 가능
    @Test
    @DisplayName("archiveMemo: 메모 보관 성공")
    void archiveMemo_success() {
        MemoDetail memoDetail = memoService.createMemo(user1, "보관될 메모", Collections.emptyList(), ShareRangeType.PERSONAL, Collections.emptyList());
        Long memoId = memoDetail.id();
        entityManager.flush();
        entityManager.clear();

        memoService.archiveMemo(memoId);
        entityManager.flush();
        entityManager.clear();

        MemoEntity archivedMemo = memoJpaRepository.findById(memoId).orElseThrow();
        assertTrue(archivedMemo.getIsArchived());
    }

    @Test
    @DisplayName("unArchiveMemo: 메모 보관 해제 성공")
    void unArchiveMemo_success() {
        MemoDetail memoDetail = memoService.createMemo(user1, "보관 해제될 메모", Collections.emptyList(), ShareRangeType.PERSONAL, Collections.emptyList());
        Long memoId = memoDetail.id();
        // 먼저 보관 상태로 만듦
        memoService.archiveMemo(memoId);
        entityManager.flush();
        entityManager.clear();
        assertTrue(memoJpaRepository.findById(memoId).orElseThrow().getIsArchived());


        memoService.unArchiveMemo(memoId);
        entityManager.flush();
        entityManager.clear();

        MemoEntity unArchivedMemo = memoJpaRepository.findById(memoId).orElseThrow();
        assertFalse(unArchivedMemo.getIsArchived());
    }

    @Test
    @DisplayName("addReaction: 메모에 반응 추가 성공")
    void addReaction_success() {
        MemoDetail memoDetail = memoService.createMemo(user1, "반응 추가될 메모", Collections.emptyList(), ShareRangeType.PERSONAL, Collections.emptyList());
        Long memoId = memoDetail.id();
        String emoji = "😊";
        entityManager.flush();
        entityManager.clear();

        Reaction addedReaction = memoService.addReaction(user1, memoId, emoji);
        entityManager.flush();
        entityManager.clear();

        assertNotNull(addedReaction);
        assertEquals(memoId, addedReaction.getMemoId());
        assertEquals(user1.userNo(), addedReaction.getUserNo());
        assertEquals(emoji, addedReaction.getEmoji());

        assertTrue(reactionJpaRepository.existsByMemoIdAndUserNoAndEmoji(memoId, user1.userNo(), emoji));
    }

    @Test
    @DisplayName("addReaction: duplicate reaction add is idempotent")
    void addReaction_duplicate_isIdempotent() {
        MemoDetail memoDetail = memoService.createMemo(user1, "duplicate reaction memo", Collections.emptyList(), ShareRangeType.PERSONAL, Collections.emptyList());
        Long memoId = memoDetail.id();
        String emoji = "thumbs-up";
        entityManager.flush();
        entityManager.clear();

        memoService.addReaction(user1, memoId, emoji);
        memoService.addReaction(user1, memoId, emoji);
        entityManager.flush();
        entityManager.clear();

        assertEquals(1, reactionJpaRepository.countByMemoIdAndUserNoAndEmoji(memoId, user1.userNo(), emoji));
    }

    @Test
    @DisplayName("deleteReaction: memo reaction delete success")
    void deleteReaction_success() {
        MemoDetail memoDetail = memoService.createMemo(user1, "반응 삭제될 메모", Collections.emptyList(), ShareRangeType.PERSONAL, Collections.emptyList());
        Long memoId = memoDetail.id();
        String emoji = "🚀";
        // 먼저 반응 추가
        memoService.addReaction(user1, memoId, emoji);
        entityManager.flush();
        entityManager.clear();
        assertTrue(reactionJpaRepository.existsByMemoIdAndUserNoAndEmoji(memoId, user1.userNo(), emoji));

        memoService.deleteReaction(user1, memoId, emoji);
        entityManager.flush();
        entityManager.clear();

        assertFalse(reactionJpaRepository.existsByMemoIdAndUserNoAndEmoji(memoId, user1.userNo(), emoji));
    }
}
