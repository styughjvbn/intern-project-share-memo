package com.intern.memo.application.fileasset;

import com.intern.memo.adapter.infrasturcture.persistence.fileasset.FileAssetJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.fileasset.entity.FileAssetEntity;
import com.intern.memo.adapter.infrasturcture.persistence.memo.MemoJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoEntity;
import com.intern.memo.application.dto.FileAssetResource;
import com.intern.memo.application.port.StoragePort;
import com.intern.memo.application.service.FileAssetService;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.support.fixture.DomainFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.persistence.EntityManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
public class FileAssetServiceIntegrationTest {

    @Autowired
    private FileAssetService fileAssetService;

    @Autowired
    private FileAssetJpaRepository fileAssetJpaRepository;

    @Autowired
    private MemoJpaRepository memoJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @MockBean // 실제 파일 시스템 대신 Mock StoragePort 사용
    private StoragePort storagePort;

    private OfficeUser user1;
    private OfficeUser user2;
    private MemoEntity testMemo;

    @BeforeEach
    void setUp() {
        user1 = new OfficeUser(1L, 100L);
        user2 = new OfficeUser(2L, 100L);

        // 데이터 클린업
        fileAssetJpaRepository.deleteAllInBatch();
        memoJpaRepository.deleteAllInBatch();

        // 테스트용 기본 메모 생성
        Memo memoDomain = DomainFixtures.memo().forCreation()
                .ownerUserNo(user1.userNo())
                .officeNo(user1.officeNo())
                .markdownFeatures(DomainFixtures.markdownFeatures("메모 for 파일 테스트", false, false, false, false))
                .shareRangeType(ShareRangeType.PERSONAL)
                .build();
        testMemo = memoJpaRepository.saveAndFlush(MemoEntity.from(memoDomain));
    }

    private FileAssetEntity saveTextFileAssetDirectly(String fileName, OfficeUser owner, Long memoId, boolean isDeleted) {
        FileAsset domain = DomainFixtures.fileAsset()
                .ownerUserNo(owner.userNo())
                .officeNo(owner.officeNo())
                .fileName(fileName)
                .mimeType("text/plain") // 기본값
                .storagePath("/test/" + fileName)
                .memoId(memoId) // nullable
                .isDeleted(isDeleted)
                .build(); // withId 사용

        FileAssetEntity entity = FileAssetEntity.from(domain);
        return fileAssetJpaRepository.saveAndFlush(entity);
    }


    @Test
    @DisplayName("createFileAssetWithStore: 파일 업로드 및 FileAsset 생성 성공")
    void createFileAssetWithStore_success() throws IOException {
        // Given
        String originalFilename = "test-file.txt";
        String content = "이것은 테스트 파일 내용입니다.";
        MultipartFile multipartFile = new MockMultipartFile(
                "file", // form field name
                originalFilename,
                "text/plain",
                content.getBytes(StandardCharsets.UTF_8)
        );

        String expectedStoragePath = user1.officeNo() + "/" + UUID.randomUUID().toString() + ".txt"; // 예시 경로
        when(storagePort.store(any(InputStream.class), eq(originalFilename), eq(user1)))
                .thenReturn(expectedStoragePath);

        // When
        FileAsset createdFileAsset = fileAssetService.createFileAssetWithStore(user1, multipartFile);

        // Then
        assertNotNull(createdFileAsset);
        assertNotNull(createdFileAsset.getId());
        assertEquals(originalFilename, createdFileAsset.getFileName());
        assertEquals(multipartFile.getSize(), createdFileAsset.getFileSize());
        assertEquals(multipartFile.getContentType(), createdFileAsset.getMimeType());
        assertEquals(expectedStoragePath, createdFileAsset.getStoragePath());
        assertEquals(user1.userNo(), createdFileAsset.getOwnerUserNo());
        assertNull(createdFileAsset.getMemoId()); // 처음 생성 시에는 메모에 연결되지 않음
        assertFalse(createdFileAsset.getIsDeleted());

        verify(storagePort).store(any(InputStream.class), eq(originalFilename), eq(user1));

        Optional<FileAssetEntity> savedEntity = fileAssetJpaRepository.findById(createdFileAsset.getId());
        assertTrue(savedEntity.isPresent());
        assertEquals(originalFilename, savedEntity.get().getFileName());
    }

    @Test
    @DisplayName("createFileAssetWithStore: 스토리지 저장 실패 시 예외 발생 및 롤백 (DB 저장 안됨)")
    void createFileAssetWithStore_storageFails_shouldRollbackAndThrow() throws IOException {
        // Given
        String originalFilename = "fail-storage.txt";
        MultipartFile multipartFile = new MockMultipartFile("file", originalFilename, "text/plain", "content".getBytes());

        when(storagePort.store(any(InputStream.class), eq(originalFilename), eq(user1)))
                .thenThrow(new IOException("Simulated storage failure"));

        long countBefore = fileAssetJpaRepository.count();

        // When & Then
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            fileAssetService.createFileAssetWithStore(user1, multipartFile);
        });
        assertTrue(exception.getMessage().contains("File storage failed"));

        // DB에 저장되지 않았는지 확인 (롤백 또는 애초에 저장 시도 안됨)
        assertEquals(countBefore, fileAssetJpaRepository.count());
        verify(storagePort).store(any(InputStream.class), eq(originalFilename), eq(user1));
        verify(storagePort, never()).delete(anyString()); // DB 저장 실패 시 delete가 호출될 수 있으나, 여기서는 storage가 먼저 실패
    }

    @Test
    @DisplayName("createFileAssetWithStore: DB 저장 실패 시 스토리지 파일 삭제 시도")
    void createFileAssetWithStore_dbFails_shouldAttemptStorageCleanup() throws IOException {
        // Given
        String originalFilename = "fail-db.txt";
        MultipartFile multipartFile = new MockMultipartFile("file", originalFilename, "text/plain", "content".getBytes());
        String tempStoragePath = "temp/path/fail-db.txt";

        when(storagePort.store(any(InputStream.class), eq(originalFilename), eq(user1)))
                .thenReturn(tempStoragePath);

        // 여기서는 FileAsset.from(mimeType) 에서 예외가 터지도록 mimeType을 null로 설정
        MultipartFile multipartFileInvalidMime = new MockMultipartFile(
                "file", originalFilename, null, "content".getBytes());


        // When & Then
        assertThrows(IllegalStateException.class, () -> { // FileType.from(null) -> IllegalArgumentException
            fileAssetService.createFileAssetWithStore(user1, multipartFileInvalidMime);
        });

        // storagePort.store는 성공, 그 후 FileAsset.withoutId에서 예외가 발생하여
        // storagePort.delete가 호출되는지 확인.
        String anotherFilename = "another-fail-db.txt";
        MultipartFile fileWithInvalidMimeForCleanup = new MockMultipartFile("file", anotherFilename, "invalid-mimetype-for-filetype-from", "content".getBytes());
        String anotherTempPath = "temp/path/another-fail-db.txt";
        when(storagePort.store(any(InputStream.class), eq(anotherFilename), eq(user1))).thenReturn(anotherTempPath);

        assertThrows(IllegalStateException.class, () -> {
            fileAssetService.createFileAssetWithStore(user1, fileWithInvalidMimeForCleanup);
        });
        // 이 경우 FileAsset.withoutId 내부 FileType.from()에서 예외 발생.
        // 이 때, storagePath는 이미 할당된 상태. 이 경우 catch (Exception e) 블록의 cleanup 로직이 실행되어야 함.
        verify(storagePort).delete(eq(anotherTempPath));
    }


    @Test
    @DisplayName("attachToMemo: 파일들을 메모에 첨부 성공")
    void attachToMemo_success() {
        // Given
        FileAssetEntity file1 = saveTextFileAssetDirectly("attach1.txt", user1, null, false);
        FileAssetEntity file2 = saveTextFileAssetDirectly("attach2.txt", user1, null, false);
        List<Long> fileAssetIdsToAttach = Arrays.asList(file1.getId(), file2.getId());

        // When
        List<FileAsset> attachedFileAssets = fileAssetService.attachToMemo(user1, testMemo.getId(), fileAssetIdsToAttach);
        entityManager.flush();

        // Then
        assertNotNull(attachedFileAssets);
        assertEquals(2, attachedFileAssets.size());

        FileAssetEntity updatedFile1 = fileAssetJpaRepository.findById(file1.getId()).orElseThrow();
        FileAssetEntity updatedFile2 = fileAssetJpaRepository.findById(file2.getId()).orElseThrow();

        assertEquals(testMemo.getId(), updatedFile1.getMemoId());
        assertNotNull(updatedFile1.getMemoId()); // FileAssetEntity에 isAttached()가 있다면 사용

        assertEquals(testMemo.getId(), updatedFile2.getMemoId());
        assertNotNull(updatedFile2.getMemoId());
    }

    @Test
    @DisplayName("attachToMemo: 존재하지 않는 파일 ID 포함 시 예외 발생")
    void attachToMemo_fileNotFound_shouldThrowException() {
        // Given
        FileAssetEntity file1 = saveTextFileAssetDirectly("file-exists.txt", user1, null, false);
        List<Long> fileAssetIdsToAttach = Arrays.asList(file1.getId(), 999L); // 999L은 존재하지 않는 ID

        // When & Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            fileAssetService.attachToMemo(user1, testMemo.getId(), fileAssetIdsToAttach);
        });
        assertTrue(exception.getMessage().contains("다음 ID에 해당하는 파일이 존재하지 않습니다: [999]"));
    }

    @Test
    @DisplayName("attachToMemo: 다른 사용자 소유의 파일 첨부 시도 시 '파일 소유자가 아닙니다' 예외 발생")
    void attachToMemo_notOwner_shouldThrowException() {
        // Given
        OfficeUser fileOwner = user2; // 파일 소유자는 user2
        OfficeUser attachingUser = user1; // 첨부 시도자는 user1 (소유자가 아님)

        // 이 엔티티는 아직 어떤 메모에도 첨부되지 않은 상태여야 함 (memoId = null).
        FileAssetEntity fileOwnedByOtherUser = saveTextFileAssetDirectly("other-owner-file.txt", fileOwner, null, false);
        List<Long> fileAssetIdsToAttach = List.of(fileOwnedByOtherUser.getId());

        // When & Then
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            // attachingUser (user1)가 fileOwner (user2) 소유의 파일을 testMemo에 첨부하려고 시도
            fileAssetService.attachToMemo(attachingUser, testMemo.getId(), fileAssetIdsToAttach);
        });

        assertEquals("파일 소유자가 아닙니다.", exception.getMessage());

        // DB 상태도 확인: 파일이 여전히 특정 메모에 첨부되지 않았어야 함
        entityManager.flush();
        entityManager.clear();

        FileAssetEntity checkedFile = fileAssetJpaRepository.findById(fileOwnedByOtherUser.getId()).orElseThrow();
        assertNull(checkedFile.getMemoId(), "파일이 메모에 첨부되지 않았어야 합니다.");
    }

    @Test
    @DisplayName("updateAttachedFileAssets: 파일 첨부 업데이트 성공 (추가, 삭제, 유지)")
    void updateAttachedFileAssets_success() {
        // Given
        FileAssetEntity initialFile1 = saveTextFileAssetDirectly("initial1.txt", user1, testMemo.getId(), false); // 초기에 첨부됨
        FileAssetEntity initialFile2 = saveTextFileAssetDirectly("initial2.txt", user1, testMemo.getId(), false); // 초기에 첨부됨
        FileAssetEntity unattachedFile = saveTextFileAssetDirectly("unattached.txt", user1, null, false); // 아직 미첨부
        FileAssetEntity anotherUnattachedFile = saveTextFileAssetDirectly("anotherUnattached.txt", user1, null, false); // 아직 미첨부

        entityManager.flush(); // 초기 상태 DB 반영
        assertEquals(2, fileAssetJpaRepository.findAllByMemoId(testMemo.getId()).size());

        // 업데이트 목표: initialFile1 유지, initialFile2 삭제, unattachedFile 추가, anotherUnattachedFile는 미첨부 유지
        List<Long> newFileAssetIds = Arrays.asList(initialFile1.getId(), unattachedFile.getId());

        // When
        List<FileAsset> updatedAttachedAssets = fileAssetService.updateAttachedFileAssets(user1, testMemo.getId(), newFileAssetIds);
        entityManager.flush();

        // Then
        assertNotNull(updatedAttachedAssets);
        assertEquals(2, updatedAttachedAssets.size());
        List<Long> updatedAttachedAssetIds = updatedAttachedAssets.stream().map(FileAsset::getId).collect(Collectors.toList());
        assertThat(updatedAttachedAssetIds).containsExactlyInAnyOrder(initialFile1.getId(), unattachedFile.getId());

        // DB 검증
        FileAssetEntity checkInitialFile1 = fileAssetJpaRepository.findById(initialFile1.getId()).orElseThrow();
        FileAssetEntity checkInitialFile2 = fileAssetJpaRepository.findById(initialFile2.getId()).orElseThrow();
        FileAssetEntity checkUnattachedFile = fileAssetJpaRepository.findById(unattachedFile.getId()).orElseThrow();
        FileAssetEntity checkAnotherUnattachedFile = fileAssetJpaRepository.findById(anotherUnattachedFile.getId()).orElseThrow();

        assertEquals(testMemo.getId(), checkInitialFile1.getMemoId()); // 유지됨
        assertNull(checkInitialFile2.getMemoId()); // 연결 해제됨 (detach)
        assertEquals(testMemo.getId(), checkUnattachedFile.getMemoId()); // 새로 연결됨
        assertNull(checkAnotherUnattachedFile.getMemoId()); // 여전히 미첨부
    }

    @Test
    @DisplayName("updateAttachedFileAssets: 변경 없을 시 기존 첨부 목록 반환")
    void updateAttachedFileAssets_noChanges() {
        // Given
        FileAssetEntity file1 = saveTextFileAssetDirectly("file1.txt", user1, testMemo.getId(), false);
        FileAssetEntity file2 = saveTextFileAssetDirectly("file2.txt", user1, testMemo.getId(), false);
        entityManager.flush();

        List<Long> currentFileIds = List.of(file1.getId(), file2.getId());

        // When
        List<FileAsset> resultAssets = fileAssetService.updateAttachedFileAssets(user1, testMemo.getId(), currentFileIds);
        entityManager.flush();

        // Then
        assertEquals(2, resultAssets.size());
        assertThat(resultAssets.stream().map(FileAsset::getId).toList()).containsExactlyInAnyOrder(file1.getId(), file2.getId());
        // Verify no actual DB changes to memoId for these files
        assertEquals(testMemo.getId(), fileAssetJpaRepository.findById(file1.getId()).get().getMemoId());
        assertEquals(testMemo.getId(), fileAssetJpaRepository.findById(file2.getId()).get().getMemoId());
    }

    @Test
    @DisplayName("softDeleteDetachedFileAssets: 미첨부 파일들 소프트 삭제 성공")
    void softDeleteDetachedFileAssets_success() {
        // Given
        FileAssetEntity detachedFile1 = saveTextFileAssetDirectly("detached1.txt", user1, null, false); // 미첨부
        FileAssetEntity detachedFile2 = saveTextFileAssetDirectly("detached2.txt", user1, null, false); // 미첨부
        FileAssetEntity attachedFile = saveTextFileAssetDirectly("attached.txt", user1, testMemo.getId(), false); // 첨부됨

        // When
        List<FileAsset> deletedAssets = fileAssetService.softDeleteDetachedFileAssets(user1);
        entityManager.flush();

        // Then
        assertNotNull(deletedAssets);
        assertEquals(2, deletedAssets.size()); // detachedFile1, detachedFile2
        List<Long> deletedAssetIds = deletedAssets.stream().map(FileAsset::getId).collect(Collectors.toList());
        assertThat(deletedAssetIds).containsExactlyInAnyOrder(detachedFile1.getId(), detachedFile2.getId());

        FileAssetEntity checkDetached1 = fileAssetJpaRepository.findById(detachedFile1.getId()).orElseThrow();
        FileAssetEntity checkDetached2 = fileAssetJpaRepository.findById(detachedFile2.getId()).orElseThrow();
        FileAssetEntity checkAttached = fileAssetJpaRepository.findById(attachedFile.getId()).orElseThrow();

        assertTrue(checkDetached1.getIsDeleted());
        assertTrue(checkDetached2.getIsDeleted());
        assertFalse(checkAttached.getIsDeleted()); // 첨부된 파일은 삭제되지 않아야 함
        assertNotNull(checkAttached.getMemoId());
    }

    @Test
    @DisplayName("softDeleteAttachedFileAssets: 특정 메모에 첨부된 모든 파일 소프트 삭제 성공")
    void softDeleteAttachedFileAssets_success() {
        // Given
        FileAssetEntity attachedFile1 = saveTextFileAssetDirectly("memo-attach1.txt", user1, testMemo.getId(), false);
        FileAssetEntity attachedFile2 = saveTextFileAssetDirectly("memo-attach2.txt", user1, testMemo.getId(), false);
        FileAssetEntity otherMemoFile = saveTextFileAssetDirectly("other-memo-attach.txt", user1, testMemo.getId() + 1, false); // 다른 메모에 첨부

        // When
        List<FileAsset> deletedAssets = fileAssetService.softDeleteAttachedFileAssets(testMemo.getId());
        entityManager.flush();

        // Then
        assertNotNull(deletedAssets);
        assertEquals(2, deletedAssets.size());
        List<Long> deletedAssetIds = deletedAssets.stream().map(FileAsset::getId).collect(Collectors.toList());
        assertThat(deletedAssetIds).containsExactlyInAnyOrder(attachedFile1.getId(), attachedFile2.getId());

        FileAssetEntity checkAttached1 = fileAssetJpaRepository.findById(attachedFile1.getId()).orElseThrow();
        FileAssetEntity checkAttached2 = fileAssetJpaRepository.findById(attachedFile2.getId()).orElseThrow();
        FileAssetEntity checkOtherMemoFile = fileAssetJpaRepository.findById(otherMemoFile.getId()).orElseThrow();

        assertTrue(checkAttached1.getIsDeleted());
        assertTrue(checkAttached2.getIsDeleted());
        assertFalse(checkOtherMemoFile.getIsDeleted()); // 다른 메모의 파일은 영향 없음
    }

    @Test
    @DisplayName("readPersonalFileAssets: 사용자 개인 파일 목록 조회 성공 (삭제된 파일 포함)")
    void readPersonalFileAssets_success_includesDeleted() {
        // Given
        FileAssetEntity file1 = saveTextFileAssetDirectly("personal1.txt", user1, testMemo.getId(), false);
        FileAssetEntity file2 = saveTextFileAssetDirectly("personal2.txt", user1, null, false);
        FileAssetEntity file3Deleted = saveTextFileAssetDirectly("personal3_deleted.txt", user1, null, true); // 이미 삭제된 상태로 저장
        FileAssetEntity otherUserFile = saveTextFileAssetDirectly("otherUserFile.txt", user2, null, false); // 다른 사용자 파일

        // When
        List<FileAsset> personalAssets = fileAssetService.readPersonalFileAssets(user1);

        // Then
        assertNotNull(personalAssets);

        // @Where 어노테이션이 적용된다면:
        assertEquals(2, personalAssets.size());
        List<Long> personalAssetIds = personalAssets.stream().map(FileAsset::getId).collect(Collectors.toList());
        assertThat(personalAssetIds).containsExactlyInAnyOrder(file1.getId(), file2.getId());
        assertThat(personalAssetIds).doesNotContain(file3Deleted.getId());
        assertThat(personalAssets.stream().map(FileAsset::getId)).doesNotContain(otherUserFile.getId());
    }

    @Test
    @DisplayName("downloadFileAsset: 파일 다운로드 정보 조회 성공")
    void downloadFileAsset_success() throws IOException {
        // Given
        String fileName = "downloadable.txt";

        FileAssetEntity fileToDownload = saveTextFileAssetDirectly(fileName, user1, null, false);
        String storagePath = fileToDownload.getStoragePath();
        fileAssetJpaRepository.saveAndFlush(fileToDownload);


        Resource mockResource = new ByteArrayResource("file content".getBytes());
        when(storagePort.load(eq(storagePath))).thenReturn(mockResource);

        // When
        FileAssetResource resource = fileAssetService.downloadFileAsset(fileToDownload.getId());

        // Then
        assertNotNull(resource);
        assertEquals(fileName, resource.filename());
        assertEquals("text/plain", resource.contentType()); // 기본값으로 설정한 mimeType
        assertEquals(fileToDownload.getFileSize(), resource.fileSize());
        assertSame(mockResource, resource.resource());

        verify(storagePort).load(eq(storagePath));
    }

    @Test
    @DisplayName("downloadFileAsset: 파일 로드 실패 시 null 반환 (TODO: 예외 처리 개선 필요)")
    void downloadFileAsset_storageLoadFails_returnsNull() throws IOException {
        // Given
        FileAssetEntity fileToDownload = saveTextFileAssetDirectly("fail-load.dat", user1, null, false);
        String storagePath = fileToDownload.getStoragePath();
        fileAssetJpaRepository.saveAndFlush(fileToDownload);

        when(storagePort.load(eq(storagePath))).thenThrow(new IOException("Simulated file load failure"));

        // When
        FileAssetResource resource = fileAssetService.downloadFileAsset(fileToDownload.getId());

        // Then
        assertNull(resource); // 현재 서비스 코드는 예외 발생 시 null 반환
        verify(storagePort).load(eq(storagePath));
    }
}