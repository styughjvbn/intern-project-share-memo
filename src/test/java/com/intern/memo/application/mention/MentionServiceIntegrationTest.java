package com.intern.memo.application.mention;

import com.intern.memo.adapter.infrasturcture.persistence.memo.MemoJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoEntity;
import com.intern.memo.adapter.infrasturcture.persistence.mention.MentionJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.mention.entity.MentionEntity;
import com.intern.memo.application.service.MentionService;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.mention.MentionType;
import com.intern.memo.support.fixture.DomainFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
public class MentionServiceIntegrationTest {

    @Autowired
    private MentionService mentionService;

    @Autowired
    private MentionJpaRepository mentionJpaRepository;

    @Autowired
    private MemoJpaRepository memoJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private OfficeUser user1;
    private OfficeUser user2;
    private MemoEntity testMemoEntity; // 저장된 MemoEntity를 참조하도록 변경

    @BeforeEach
    void setUp() {
        user1 = new OfficeUser(1L, 100L);
        user2 = new OfficeUser(2L, 100L);

        // 데이터 클린업
        mentionJpaRepository.deleteAllInBatch();
        memoJpaRepository.deleteAllInBatch();

        // 테스트에 사용할 기본 메모 생성 (MemoEntity.from(Memo) 사용)
        Memo memoDomain = DomainFixtures.memo().forCreation() // DomainFixtures를 사용하여 Memo 도메인 객체 생성
                .ownerUserNo(user1.userNo())
                .officeNo(user1.officeNo())
                .markdownFeatures(DomainFixtures.markdownFeatures("메모 for 멘션 테스트", false, false, false, false))
                .shareRangeType(ShareRangeType.PERSONAL)
                // Memo.withoutId는 tagIds, attachedFileIds 등을 받으므로 필요시 Fixture에서 설정
                .tagIds(Collections.emptyList())
                .attachedFileAssetIds(Collections.emptyList())
                .referencingMemoIds(Collections.emptyList())
                .build();

        // MemoEntity.from(Memo domain) 메서드를 사용하여 엔티티로 변환 후 저장
        testMemoEntity = memoJpaRepository.saveAndFlush(MemoEntity.from(memoDomain));
    }

    @Test
    @DisplayName("createUserMentions: 새 사용자 멘션 생성 성공")
    void createUserMentions_success() {
        // Given
        List<Long> targetUserNos = Arrays.asList(user2.userNo(), 3L, 4L);

        // When
        // testMemoEntity.getId()를 사용하여 저장된 Memo의 ID를 전달
        List<Mention> createdMentions = mentionService.createUserMentions(user1, testMemoEntity.getId(), targetUserNos);
        entityManager.flush(); // DB 반영 확인 위해

        // Then
        assertNotNull(createdMentions);
        assertEquals(targetUserNos.size(), createdMentions.size());

        List<MentionEntity> savedEntities = mentionJpaRepository.findAllByMemoId(testMemoEntity.getId());
        assertEquals(targetUserNos.size(), savedEntities.size());

        for (Long targetUserNo : targetUserNos) {
            boolean match = savedEntities.stream().anyMatch(entity ->
                    entity.getMemoId().equals(testMemoEntity.getId()) &&
                            entity.getTargetId().equals(targetUserNo) &&
                            entity.getMentionedBy().equals(user1.userNo()) &&
                            entity.getMentionType() == MentionType.USER // MentionEntity의 필드명 확인 필요
            );
            assertTrue(match, targetUserNo + " 사용자에 대한 멘션이 저장되지 않았습니다.");
        }
    }

    @Test
    @DisplayName("createUserMentions: 빈 사용자 목록으로 호출 시 아무것도 생성 안 함")
    void createUserMentions_withEmptyTargetUsers_shouldCreateNothing() {
        // Given
        List<Long> targetUserNos = Collections.emptyList();

        // When
        List<Mention> createdMentions = mentionService.createUserMentions(user1, testMemoEntity.getId(), targetUserNos);
        entityManager.flush();

        // Then
        assertNotNull(createdMentions);
        assertTrue(createdMentions.isEmpty());
        assertEquals(0, mentionJpaRepository.countByMemoId(testMemoEntity.getId()));
    }

    @Test
    @DisplayName("updateUserMentions: 기존 멘션 업데이트 - 추가, 삭제, 유지")
    void updateUserMentions_addDeleteAndKeepMentions() {
        // Given
        // 초기 멘션 설정: user2, user3(ID: 3L)
        Long user3Id = 3L;
        Long user4Id = 4L;
        mentionService.createUserMentions(user1, testMemoEntity.getId(), Arrays.asList(user2.userNo(), user3Id));
        entityManager.flush();
        assertEquals(2, mentionJpaRepository.countByMemoId(testMemoEntity.getId()));

        // 업데이트할 멘션 목록: user3 유지, user2 삭제, user4(ID: 4L) 추가
        List<Long> newTargetUserNos = Arrays.asList(user3Id, user4Id);

        // When
        List<Mention> updatedMentions = mentionService.updateUserMentions(user1, testMemoEntity.getId(), newTargetUserNos);
        entityManager.flush();

        // Then
        assertNotNull(updatedMentions);
        assertEquals(2, updatedMentions.size()); // user3, user4

        List<MentionEntity> currentMentionEntities = mentionJpaRepository.findAllByMemoId(testMemoEntity.getId());
        assertEquals(2, currentMentionEntities.size());

        List<Long> currentTargetIds = currentMentionEntities.stream()
                .map(MentionEntity::getTargetId) // MentionEntity의 필드명 확인 필요
                .collect(Collectors.toList());

        assertThat(currentTargetIds).containsExactlyInAnyOrder(user3Id, user4Id);
        assertThat(currentTargetIds).doesNotContain(user2.userNo());

        // Verify service returned list matches DB state (by targetId)
        List<Long> returnedTargetIds = updatedMentions.stream().map(Mention::getTargetId).collect(Collectors.toList());
        assertThat(returnedTargetIds).containsExactlyInAnyOrder(user3Id, user4Id);
    }

    @Test
    @DisplayName("updateUserMentions: 모든 기존 멘션 삭제")
    void updateUserMentions_deleteAllExistingMentions() {
        // Given
        // 초기 멘션 설정: user2, user3(ID: 3L)
        Long user3Id = 3L;
        mentionService.createUserMentions(user1, testMemoEntity.getId(), Arrays.asList(user2.userNo(), user3Id));
        entityManager.flush();
        assertEquals(2, mentionJpaRepository.countByMemoId(testMemoEntity.getId()));

        // 업데이트할 멘션 목록: 빈 리스트 (모두 삭제)
        List<Long> newTargetUserNos = Collections.emptyList();

        // When
        List<Mention> updatedMentions = mentionService.updateUserMentions(user1, testMemoEntity.getId(), newTargetUserNos);
        entityManager.flush();

        // Then
        assertNotNull(updatedMentions);
        assertTrue(updatedMentions.isEmpty());
        assertEquals(0, mentionJpaRepository.countByMemoId(testMemoEntity.getId()));
    }

    @Test
    @DisplayName("updateUserMentions: 기존 멘션 없고, 새로 추가")
    void updateUserMentions_noExistingMentions_addNewOnes() {
        // Given
        assertEquals(0, mentionJpaRepository.countByMemoId(testMemoEntity.getId())); // 초기 멘션 없음

        // 업데이트할 멘션 목록: user2, user3(ID: 3L)
        Long user3Id = 3L;
        List<Long> newTargetUserNos = Arrays.asList(user2.userNo(), user3Id);

        // When
        List<Mention> updatedMentions = mentionService.updateUserMentions(user1, testMemoEntity.getId(), newTargetUserNos);
        entityManager.flush();

        // Then
        assertNotNull(updatedMentions);
        assertEquals(2, updatedMentions.size());

        List<MentionEntity> currentMentionEntities = mentionJpaRepository.findAllByMemoId(testMemoEntity.getId());
        assertEquals(2, currentMentionEntities.size());
        List<Long> currentTargetIds = currentMentionEntities.stream()
                .map(MentionEntity::getTargetId) // MentionEntity의 필드명 확인 필요
                .collect(Collectors.toList());
        assertThat(currentTargetIds).containsExactlyInAnyOrder(user2.userNo(), user3Id);
    }

    @Test
    @DisplayName("updateUserMentions: 변경 사항 없을 시 기존 멘션 유지 및 반환")
    void updateUserMentions_noChanges_shouldReturnExisting() {
        // Given
        Long user3Id = 3L;
        List<Mention> initialMentions = mentionService.createUserMentions(user1, testMemoEntity.getId(), Arrays.asList(user2.userNo(), user3Id));
        entityManager.flush();
        assertEquals(2, initialMentions.size());

        List<Long> sameTargetUserNos = Arrays.asList(user2.userNo(), user3Id);

        // When
        List<Mention> resultMentions = mentionService.updateUserMentions(user1, testMemoEntity.getId(), sameTargetUserNos);
        entityManager.flush();

        // Then
        assertEquals(2, resultMentions.size());
        // 객체 참조가 다를 수 있으므로, ID 또는 핵심 필드로 비교
        List<Long> initialMentionTargetIds = initialMentions.stream().map(Mention::getTargetId).collect(Collectors.toList());
        List<Long> resultMentionTargetIds = resultMentions.stream().map(Mention::getTargetId).collect(Collectors.toList());
        assertThat(resultMentionTargetIds).containsExactlyInAnyOrderElementsOf(initialMentionTargetIds);

        assertEquals(2, mentionJpaRepository.countByMemoId(testMemoEntity.getId())); // DB 변경 없음 확인
    }
}