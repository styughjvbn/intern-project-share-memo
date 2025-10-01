package com.intern.memo.support.fixture;


import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.fileasset.FileType;
import com.intern.memo.domain.memo.*;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.mention.MentionType;
import com.intern.memo.domain.tag.Tag;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class DomainFixtures {

    private static final AtomicLong idGenerator = new AtomicLong(System.currentTimeMillis());

    private static Long nextId() {
        return idGenerator.incrementAndGet();
    }

    // --- MarkdownFeatures Fixture ---
    public static MarkdownFeatures markdownFeatures() {
        return new MarkdownFeatures("기본 원문 텍스트입니다.", false, false, false, false);
    }

    public static MarkdownFeatures markdownFeatures(String rawText, Boolean isTaskAllCompleted, Boolean hasTaskList, Boolean hasCodeBlock, Boolean hasLink) {
        return new MarkdownFeatures(rawText, isTaskAllCompleted, hasTaskList, hasCodeBlock, hasLink);
    }

    // --- ReplyInfo Fixture ---
    public static ReplyInfo defaultRootReplyInfo() {
        return ReplyInfo.createRootMemo();
    }

    public static ReplyInfo replyInfo(Boolean isRootMemo, Long depth, Long parentMemoId, List<Long> childMemoIds) {
        return new ReplyInfo(isRootMemo, depth, parentMemoId, childMemoIds == null ? new ArrayList<>() : childMemoIds);
    }

    // --- Reaction Fixtures ---
    public static ReactionBuilder reaction() {
        return new ReactionBuilder();
    }

    public static class ReactionBuilder {
        private Long memoId; // 필수 설정 필드
        private Long userNo = nextId(); // 기본 반응 사용자 ID
        private String emoji = "👍"; // 기본 이모지

        public ReactionBuilder memoId(Long memoId) { this.memoId = memoId; return this; }
        public ReactionBuilder userNo(Long userNo) { this.userNo = userNo; return this; }
        public ReactionBuilder emoji(String emoji) { this.emoji = emoji; return this; }

        public Reaction build() {
            if (this.memoId == null) {
                throw new IllegalStateException("Reaction을 생성하려면 memoId가 반드시 설정되어야 합니다.");
            }
            return Reaction.from(memoId, userNo, emoji);
        }
    }

    // --- Memo Fixtures ---
    public static MemoBuilder memo() {
        return new MemoBuilder();
    }

    public static class MemoBuilder {
        // Memo.withId 팩토리 메서드용 필드
        private Long id = nextId();
        private Long ownerUserNo = nextId(); // 기본 소유자 사용자 ID
        private Long officeNo = 1L; // 기본 오피스 번호
        private LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        private LocalDateTime updatedAt = LocalDateTime.now();
        private MarkdownFeatures markdownFeatures = DomainFixtures.markdownFeatures();
        private ShareRangeType shareRangeType = ShareRangeType.PERSONAL;
        private ReplyInfo replyInfo = DomainFixtures.defaultRootReplyInfo();
        private Boolean isDeleted = false;
        private Boolean isArchived = false;
        // hasFile은 attachedFileAssetIds에 의해 결정됨
        private List<Long> referencingMemoIds = new ArrayList<>();
        private List<Long> attachedFileAssetIds = new ArrayList<>();
        private List<Long> mentionIds = new ArrayList<>(); // Memo.withId 용
        private List<Long> tagIds = new ArrayList<>();     // Memo.withId 용

        private boolean useWithoutIdFactory = false;

        /**
         * Memo.withoutId() 팩토리 메서드를 사용하여 메모를 생성하도록 설정합니다.
         * 이 경우 id, createdAt, updatedAt 필드는 무시되고,
         * replyInfo는 ReplyInfo.createRootMemo()로, mentionIds는 Collections.emptyList()로 Memo 내부에서 설정됩니다.
         */
        public MemoBuilder forCreation() {
            this.useWithoutIdFactory = true;
            this.id = null; // withoutId 에서는 사용되지 않음
            this.createdAt = null; // withoutId 에서는 설정되지 않음
            this.updatedAt = null; // withoutId 에서는 설정되지 않음
            return this;
        }

        public MemoBuilder id(Long id) { this.id = id; return this; }
        public MemoBuilder ownerUserNo(Long ownerUserNo) { this.ownerUserNo = ownerUserNo; return this; }
        public MemoBuilder officeNo(Long officeNo) { this.officeNo = officeNo; return this; }
        public MemoBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public MemoBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public MemoBuilder markdownFeatures(MarkdownFeatures markdownFeatures) { this.markdownFeatures = markdownFeatures; return this; }
        public MemoBuilder shareRangeType(ShareRangeType shareRangeType) { this.shareRangeType = shareRangeType; return this; }
        public MemoBuilder replyInfo(ReplyInfo replyInfo) { this.replyInfo = replyInfo; return this; } // withId 사용 시에만 유효
        public MemoBuilder isDeleted(Boolean isDeleted) { this.isDeleted = isDeleted; return this; }
        public MemoBuilder isArchived(Boolean isArchived) { this.isArchived = isArchived; return this; }

        public MemoBuilder referencingMemoIds(List<Long> referencingMemoIds) { this.referencingMemoIds = referencingMemoIds == null ? new ArrayList<>() : referencingMemoIds; return this; }
        public MemoBuilder addReferencingMemoId(Long memoId) { if (this.referencingMemoIds == null) this.referencingMemoIds = new ArrayList<>(); this.referencingMemoIds.add(memoId); return this; }

        public MemoBuilder attachedFileAssetIds(List<Long> attachedFileAssetIds) { this.attachedFileAssetIds = attachedFileAssetIds == null ? new ArrayList<>() : attachedFileAssetIds; return this; }
        public MemoBuilder addAttachedFileAssetId(Long fileAssetId) { if (this.attachedFileAssetIds == null) this.attachedFileAssetIds = new ArrayList<>(); this.attachedFileAssetIds.add(fileAssetId); return this; }

        public MemoBuilder mentionIds(List<Long> mentionIds) { // withId 사용 시에만 유효
            this.mentionIds = mentionIds == null ? new ArrayList<>() : mentionIds;
            return this;
        }
        public MemoBuilder addMentionId(Long mentionId) { // withId 사용 시에만 유효
            if (this.mentionIds == null) this.mentionIds = new ArrayList<>();
            this.mentionIds.add(mentionId);
            return this;
        }

        public MemoBuilder tagIds(List<Long> tagIds) { this.tagIds = tagIds == null ? new ArrayList<>() : tagIds; return this; }
        public MemoBuilder addTagId(Long tagId) { if (this.tagIds == null) this.tagIds = new ArrayList<>(); this.tagIds.add(tagId); return this; }


        public Memo build() {
            if (useWithoutIdFactory) {
                // Memo.withoutId(ownerUserNo, officeNo, markdownFeatures, shareRangeType, referencingMemoIds, attachedFileAssetIds, tagIds)
                return Memo.withoutId(
                        this.ownerUserNo,
                        this.officeNo,
                        this.markdownFeatures,
                        this.shareRangeType,
                        this.referencingMemoIds,
                        this.attachedFileAssetIds,
                        this.tagIds
                );
            } else {
                // Memo.withId(id, ownerUserNo, officeNo, createdAt, updatedAt, markdownFeatures, shareRangeType, replyInfo,
                //              isDeleted, isArchived, referencingMemoIds, attachedFileAssetIds, mentionIds, tagIds)
                return Memo.withId(
                        this.id,
                        this.ownerUserNo,
                        this.officeNo,
                        this.createdAt,
                        this.updatedAt,
                        this.markdownFeatures,
                        this.shareRangeType,
                        this.replyInfo, // withId에서는 빌더의 replyInfo 사용
                        this.isDeleted,
                        this.isArchived,
                        this.referencingMemoIds,
                        this.attachedFileAssetIds,
                        this.mentionIds, // withId에서는 빌더의 mentionIds 사용
                        this.tagIds
                );
            }
        }
    }

    // --- FileAsset Fixtures ---
    public static FileAssetBuilder fileAsset() {
        return new FileAssetBuilder();
    }

    public static class FileAssetBuilder {
        // FileAsset.withId 팩토리 메서드용 필드
        private Long id = nextId();
        private Long ownerUserNo = nextId(); // 기본 소유자 사용자 ID
        private Long officeNo = 1L;    // 기본 오피스 번호
        private String fileName = "기본파일.txt";
        private Long fileSize = 1024L; // 기본 파일 크기 (bytes)
        // fileType은 mimeType에 의해 FileAsset 내부에서 결정됨
        private FileType fileType;
        private String mimeType = "text/plain"; // 기본 MIME 타입 -> FileType.TEXT
        private LocalDateTime createdAt = LocalDateTime.now().minusHours(1); // withId 사용 시 필요
        private Long memoId = null; // 기본적으로 어떤 메모에도 첨부되지 않음
        private String storagePath = "/uploads/기본파일.txt"; // 기본 저장 경로
        private Boolean isDeleted = false;

        private boolean useWithoutIdFactory = false;

        /**
         * FileAsset.withoutId() 팩토리 메서드를 사용하여 파일 에셋을 생성하도록 설정합니다.
         * 이 경우 id와 createdAt 필드는 무시됩니다.
         */
        public FileAssetBuilder forCreation() {
            this.useWithoutIdFactory = true;
            this.id = null; // withoutId 에서는 사용되지 않음
            this.createdAt = null; // withoutId 에서는 설정되지 않음
            this.isDeleted = false; // withoutId 내부에서 false로 설정됨
            return this;
        }

        public FileAssetBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public FileAssetBuilder ownerUserNo(Long ownerUserNo) {
            this.ownerUserNo = ownerUserNo;
            return this;
        }

        public FileAssetBuilder officeNo(Long officeNo) {
            this.officeNo = officeNo;
            return this;
        }

        public FileAssetBuilder fileName(String fileName) {
            this.fileName = fileName;
            // 파일 이름 변경 시 storagePath도 업데이트하는 것을 고려할 수 있으나, 여기서는 단순하게 둠
            if (this.storagePath.contains("기본파일.txt") && !fileName.equals("기본파일.txt")) {
                this.storagePath = "/uploads/" + fileName; // 간단한 예시
            }
            return this;
        }

        public FileAssetBuilder fileSize(Long fileSize) {
            this.fileSize = fileSize;
            return this;
        }

        /**
         * MIME 타입을 설정합니다. FileAsset 내부에서 이 값을 사용하여 FileType이 결정됩니다.
         * @param mimeType 예: "image/jpeg", "application/pdf", "text/plain"
         */
        public FileAssetBuilder mimeType(String mimeType) {
            this.mimeType = mimeType;
            this.fileType = FileType.from(mimeType);
            return this;
        }

        public FileAssetBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public FileAssetBuilder memoId(Long memoId) {
            this.memoId = memoId;
            return this;
        }

        public FileAssetBuilder storagePath(String storagePath) {
            this.storagePath = storagePath;
            return this;
        }

        public FileAssetBuilder isDeleted(Boolean isDeleted) {
            this.isDeleted = isDeleted;
            return this;
        }

        public FileAsset build() {
            if (mimeType == null || mimeType.trim().isEmpty()) {
                throw new IllegalStateException("mimeType은 FileAsset 생성 시 필수입니다 (FileType 결정에 사용됨).");
            }

            if (useWithoutIdFactory) {
                // FileAsset.withoutId(ownerUserNo, officeNo, fileName, fileSize, mimeType, memoId, storagePath)
                // isDeleted는 내부적으로 false로 설정됨
                if (ownerUserNo == null) throw new IllegalStateException("ownerUserNo는 FileAsset.withoutId에 대해 null일 수 없습니다.");
                if (officeNo == null) throw new IllegalStateException("officeNo는 FileAsset.withoutId에 대해 null일 수 없습니다.");
                if (fileName == null || fileName.trim().isEmpty()) throw new IllegalStateException("fileName은 FileAsset.withoutId에 대해 비어 있을 수 없습니다.");
                if (fileSize == null || fileSize <= 0) throw new IllegalStateException("fileSize는 FileAsset.withoutId에 대해 0보다 커야 합니다.");

                return FileAsset.withoutId(
                        this.ownerUserNo,
                        this.officeNo,
                        this.fileName,
                        this.fileSize,
                        this.mimeType,
                        this.memoId, 
                        this.storagePath
                );
            } else {
                // FileAsset.withId(id, ownerUserNo, officeNo, fileName, fileSize, mimeType, createdAt, memoId, storagePath, isDeleted)
                if (id == null) throw new IllegalStateException("id는 FileAsset.withId에 대해 null일 수 없습니다.");
                if (ownerUserNo == null) throw new IllegalStateException("ownerUserNo는 FileAsset.withId에 대해 null일 수 없습니다.");
                if (officeNo == null) throw new IllegalStateException("officeNo는 FileAsset.withId에 대해 null일 수 없습니다.");
                if (fileName == null || fileName.trim().isEmpty()) throw new IllegalStateException("fileName은 FileAsset.withId에 대해 비어 있을 수 없습니다.");
                if (fileSize == null || fileSize <= 0) throw new IllegalStateException("fileSize는 FileAsset.withId에 대해 0보다 커야 합니다.");
                if (createdAt == null) this.createdAt = LocalDateTime.now().minusHours(1);

                return FileAsset.withId(
                        this.id,
                        this.ownerUserNo,
                        this.officeNo,
                        this.fileName,
                        this.fileSize,
                        this.mimeType,
                        this.createdAt,
                        this.memoId,
                        this.storagePath,
                        this.isDeleted
                );
            }
        }

        /**
         * 이 파일을 특정 메모에 첨부된 상태로 만듭니다 (memoId 설정).
         */
        public FileAssetBuilder attachedTo(Long memoId) {
            this.memoId = memoId;
            return this;
        }

        /**
         * 이 파일을 삭제된 상태로 만듭니다.
         */
        public FileAssetBuilder deleted() {
            this.isDeleted = true;
            if (useWithoutIdFactory) {
                // FileAsset.withoutId는 isDeleted를 false로 강제하므로,
                // 이 상태를 원하면 withId 팩토리를 사용하거나 build 후 수동으로 delete() 호출 필요
                System.err.println("경고: forCreation()과 함께 deleted()를 사용하면 FileAsset.withoutId()에 의해 isDeleted가 false로 설정됩니다. 의도한 동작인지 확인하세요.");
            }
            return this;
        }
    }

    // --- Tag Fixtures ---
    public static TagBuilder tag() {
        return new TagBuilder();
    }

    public static class TagBuilder {
        // Tag.withId 팩토리 메서드용 필드
        private Long id = nextId();
        private Long ownerUserNo = nextId(); // 기본 소유자 사용자 ID
        private Long officeNo = 1L;    // 기본 오피스 번호
        private String tagName = "기본태그";

        private boolean useWithoutIdFactory = false;

        /**
         * Tag.withoutId() 팩토리 메서드를 사용하여 태그를 생성하도록 설정합니다.
         * 이 경우 id 필드는 무시됩니다.
         */
        public TagBuilder forCreation() {
            this.useWithoutIdFactory = true;
            this.id = null; // withoutId 에서는 사용되지 않음
            return this;
        }

        public TagBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public TagBuilder ownerUserNo(Long ownerUserNo) {
            this.ownerUserNo = ownerUserNo;
            return this;
        }

        public TagBuilder officeNo(Long officeNo) {
            this.officeNo = officeNo;
            return this;
        }

        public TagBuilder tagName(String tagName) {
            this.tagName = tagName;
            return this;
        }

        public Tag build() {
            if (useWithoutIdFactory) {
                if (ownerUserNo == null) throw new IllegalStateException("ownerUserNo는 Tag.withoutId에 대해 null일 수 없습니다.");
                if (officeNo == null) throw new IllegalStateException("officeNo는 Tag.withoutId에 대해 null일 수 없습니다.");
                if (tagName == null || tagName.trim().isEmpty()) throw new IllegalStateException("tagName은 Tag.withoutId에 대해 비어 있을 수 없습니다.");

                return Tag.withoutId(
                        this.ownerUserNo,
                        this.officeNo,
                        this.tagName
                );
            } else {
                if (id == null) throw new IllegalStateException("id는 Tag.withId에 대해 null일 수 없습니다.");
                if (ownerUserNo == null) throw new IllegalStateException("ownerUserNo는 Tag.withId에 대해 null일 수 없습니다.");
                if (officeNo == null) throw new IllegalStateException("officeNo는 Tag.withId에 대해 null일 수 없습니다.");
                if (tagName == null || tagName.trim().isEmpty()) throw new IllegalStateException("tagName은 Tag.withId에 대해 비어 있을 수 없습니다.");

                return Tag.withId(
                        this.id,
                        this.ownerUserNo,
                        this.officeNo,
                        this.tagName
                );
            }
        }
    }

    public static MentionBuilder mention() {
        return new MentionBuilder();
    }

    public static class MentionBuilder {
        // Mention.withId 팩토리 메서드용 필드
        private Long id = nextId();
        private Long memoId; // 필수 설정 필드
        private Long mentionedBy = nextId(); // 기본 멘션 생성자 ID
        private Long targetId = nextId();   // 기본 멘션 대상 ID
        private MentionType mentionType = MentionType.USER; // 기본 멘션 타입
        private LocalDateTime createdAt = null; // Mention.java의 static factory는 createdAt을 직접 설정하지 않음

        private boolean useWithoutIdFactory = false;

        /**
         * Mention.withoutId() 팩토리 메서드를 사용하여 멘션을 생성하도록 설정합니다.
         * 이 경우 id 필드는 무시됩니다.
         */
        public MentionBuilder forCreation() {
            this.useWithoutIdFactory = true;
            this.id = null; // withoutId 에서는 사용되지 않음
            return this;
        }

        public MentionBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public MentionBuilder memoId(Long memoId) {
            this.memoId = memoId;
            return this;
        }

        public MentionBuilder mentionedBy(Long mentionedBy) {
            this.mentionedBy = mentionedBy;
            return this;
        }

        public MentionBuilder targetId(Long targetId) {
            this.targetId = targetId;
            return this;
        }

        public MentionBuilder mentionType(MentionType mentionType) {
            this.mentionType = mentionType;
            return this;
        }

        public Mention build() {
            if (memoId == null) {
                throw new IllegalStateException("memoId는 Mention 생성 시 필수입니다.");
            }
            if (mentionedBy == null) {
                throw new IllegalStateException("mentionedBy는 Mention 생성 시 필수입니다.");
            }
            if (targetId == null) {
                throw new IllegalStateException("targetId는 Mention 생성 시 필수입니다.");
            }
            if (mentionType == null) {
                throw new IllegalStateException("mentionType은 Mention 생성 시 필수입니다.");
            }

            Mention resultMention;
            if (useWithoutIdFactory) {
                // Mention.withoutId(Long memoId, Long mentionedBy, Long targetId, MentionType mentionType)
                resultMention = Mention.withoutId(
                        this.memoId,
                        this.mentionedBy,
                        this.targetId,
                        this.mentionType
                );
            } else {
                // Mention.withId(Long id, Long memoId, Long mentionedBy, Long targetId, MentionType mentionType)
                if (id == null) {
                    throw new IllegalStateException("id는 Mention.withId에 대해 null일 수 없습니다.");
                }
                resultMention = Mention.withId(
                        this.id,
                        this.memoId,
                        this.mentionedBy,
                        this.targetId,
                        this.mentionType
                );
            }
            
            return resultMention;
        }
    }
}