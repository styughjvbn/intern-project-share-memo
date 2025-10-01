package com.intern.memo.application.service;


import com.intern.memo.application.dto.MarkdownContext;
import com.intern.memo.application.dto.MemoDetail;
import com.intern.memo.application.port.MarkdownPort;
import com.intern.memo.application.port.MemoPort;
import com.intern.memo.application.port.MemoQueryPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.memo.MarkdownFeatures;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.Reaction;
import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.tag.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.intern.memo.application.port.MarkdownModifier;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MemoService {

    private final MarkdownPort markdownPort;
    private final MemoPort memoPort;
    private final MemoQueryPort memoQueryPort;
    private final MentionService mentionService;
    private final FileAssetService fileAssetService;
    private final TagService tagService;

    @Transactional
    public MemoDetail createMemo(OfficeUser officeUser, String rawText, List<Long> attachedFileIds,
                                 ShareRangeType shareRangeType, List<Long> referencingMemoIds) {
        MarkdownContext markdownContext = markdownPort.analyze(rawText);

        //메모 생성 
        Memo memo = Memo.withoutId(
                officeUser.userNo(),
                officeUser.officeNo(),
                new MarkdownFeatures(
                        markdownContext.getRawText(),
                        markdownContext.isTaskListAllCompleted(),
                        markdownContext.hasTaskList(),
                        markdownContext.hasCodeBlock(),
                        markdownContext.hasLink()
                ),
                shareRangeType,
                referencingMemoIds,
                attachedFileIds,
                markdownContext.getLinkedInlineTagIds()
        );
        //메모 저장, (memoId 를 위해 먼저 저장), 파일, 멘션, 태그는 이후에 저장
        String renderedHtml = markdownContext.getRenderedHtml();
        memo = memoPort.saveWithHtml(memo, markdownContext.getRenderedHtml());

        //연결된 태그 리스트 반환 
        List<Tag> tags = tagService.linkTagsToMemo(officeUser, markdownContext.getLinkedInlineTagIds(), memo.getId());

        //저장된 메모 id를 통해 멘션 생성
        List<Mention> createdMentions = mentionService.createUserMentions(officeUser, memo.getId(), markdownContext.getLinkedInlineMentionTargetIds());
        memo.updateMentions(
                createdMentions.stream().map(Mention::getId).toList()
        );

        //첨부된 파일 검증 & 연결
        List<FileAsset> savedAttachedFileAssets = fileAssetService.attachToMemo(officeUser, memo.getId(), attachedFileIds);

        //생성된 메모가 참조할 메모 연결
        startReferringToOtherMemos(memo.getId(), referencingMemoIds);

        return MemoDetail.of(
                memo,
                Collections.emptyList(),
                savedAttachedFileAssets,
                createdMentions,
                tags,
                Collections.emptyList(),
                renderedHtml
        );
    }

    @Transactional
    public void startReferringToOtherMemos(Long memoId, List<Long> otherMemoIds) {
        //존재하는 메모만 연결
        if (!memoPort.existsAll(otherMemoIds)) {
            throw new IllegalStateException("존재하지 않는 메모를 참조합니다.");
        }
        memoPort.saveReferencingRelation(memoId, otherMemoIds);
    }

    @Transactional
    public void stopReferringToOtherMemos(Long memoId, List<Long> otherMemoIds) {
        memoPort.deleteReferencingRelation(memoId, otherMemoIds);
    }

    @Transactional
    public void updateReferencingRelation(Long memoId, List<Long> oldReferencingMemoIds, List<Long> newReferencingMemoIds) {
        Set<Long> oldSet = new HashSet<>(oldReferencingMemoIds);
        Set<Long> newSet = new HashSet<>(newReferencingMemoIds);

        // 새로 추가될 요소
        Set<Long> addedSet = new HashSet<>(newSet);
        addedSet.removeAll(oldSet);
        List<Long> addedList = new ArrayList<>(addedSet);
        startReferringToOtherMemos(memoId, addedList);

        // 삭제될 요소
        Set<Long> removedSet = new HashSet<>(oldSet);
        removedSet.removeAll(newSet);
        List<Long> removedList = new ArrayList<>(removedSet);
        stopReferringToOtherMemos(memoId, removedList);
    }

    @Transactional
    public MemoDetail updateMemo(OfficeUser officeUser, Long memoId, String rawText, List<Long> attachedFileIds,
                                 ShareRangeType shareRangeType, List<Long> referencingMemoIds) {
        Memo memo = memoQueryPort.load(memoId);
        MarkdownContext markdownContext = markdownPort.analyze(rawText);
        String renderedHtml = markdownContext.getRenderedHtml();

        List<Tag> tags = tagService.updateMemoTagLinks(officeUser, memo.getId(), markdownContext.getLinkedInlineTagIds());

        List<Mention> updatedMentions = mentionService.updateUserMentions(officeUser, memo.getId(), markdownContext.getLinkedInlineMentionTargetIds());

        List<FileAsset> savedAttachedFileAssets = fileAssetService.updateAttachedFileAssets(officeUser, memo.getId(), attachedFileIds);

        updateReferencingRelation(memoId, memo.getReferencingMemoIds(), referencingMemoIds);

        memo.update(
                new MarkdownFeatures(
                        rawText,
                        markdownContext.isTaskListAllCompleted(),
                        markdownContext.hasTaskList(),
                        markdownContext.hasCodeBlock(),
                        markdownContext.hasLink()
                ),
                shareRangeType,
                referencingMemoIds,
                savedAttachedFileAssets.stream().map(FileAsset::getId).toList(),
                updatedMentions.stream().map(Mention::getId).toList(),
                tags.stream().map(Tag::getId).toList()
        );
        memoPort.saveWithHtml(memo, renderedHtml);

        return MemoDetail.of(
                memo,
                memoQueryPort.loadAllReferenceBacklink(memoId),
                savedAttachedFileAssets,
                updatedMentions,
                tags,
                memoQueryPort.loadAllReaction(memoId),
                renderedHtml
        );
    }

    @Transactional
    public Memo archiveMemo(Long memoId) {
        Memo memo = memoQueryPort.load(memoId);
        memo.archive();
        memoPort.save(memo);
        return memo;
    }

    @Transactional
    public Memo unArchiveMemo(Long memoId) {
        Memo memo = memoQueryPort.load(memoId);
        memo.unArchive();
        memoPort.save(memo);
        return memo;
    }

    @Transactional
    public void softDeleteMemo(OfficeUser officeUser, Long memoId) {
        fileAssetService.softDeleteAttachedFileAssets(memoId);
        memoPort.deleteAllReferenceRelation(memoId);
        String rawText = memoQueryPort.loadRawText(memoId);

        MarkdownContext updatedContext = markdownPort.modify(
                markdownPort.analyze(rawText),
                MarkdownModifier::unlinkAllInlineSpan
        );

        //태그, 멘션 연결 해제
        tagService.updateMemoTagLinks(officeUser, memoId, Collections.emptyList());
        mentionService.updateUserMentions(officeUser, memoId, Collections.emptyList());

        Memo memo = memoQueryPort.load(memoId);
        memo.updateMarkdownFeatures(
                new MarkdownFeatures(
                        updatedContext.getRawText(),
                        updatedContext.isTaskListAllCompleted(),
                        updatedContext.hasTaskList(),
                        updatedContext.hasCodeBlock(),
                        updatedContext.hasLink()
                ));
        memo.delete();
        memoPort.saveWithHtml(memo, updatedContext.getRenderedHtml());
    }

    @Transactional
    public void checkTaskListItem(Long memoId, int taskListItemId, boolean check) {
        Memo memo = memoQueryPort.load(memoId);
        MarkdownContext updatedContext = markdownPort.modify(
                markdownPort.analyze(memo.getMarkdownFeatures().rawText()),
                modifier -> modifier.toggleTaskListItem(taskListItemId, check)
        );

        memo.updateMarkdownFeatures(
                new MarkdownFeatures(
                        updatedContext.getRawText(),
                        updatedContext.isTaskListAllCompleted(),
                        updatedContext.hasTaskList(),
                        updatedContext.hasCodeBlock(),
                        updatedContext.hasLink()
                )
        );
        memoPort.saveWithHtml(memo, updatedContext.getRenderedHtml());
    }

    @Transactional
    public Reaction addReaction(OfficeUser officeUser, Long memoId, String emoji) {
        Memo memo = memoQueryPort.load(memoId);
        memo.ensureReaction();
        Reaction newReaction = Reaction.from(memoId, officeUser.userNo(), emoji);
        memoPort.saveReaction(newReaction);
        return newReaction;
    }

    @Transactional
    public void deleteReaction(OfficeUser officeUser, Long memoId, String emoji) {
        Memo memo = memoQueryPort.load(memoId);
        memo.ensureReaction();
        memoPort.deleteReaction(Reaction.from(memoId, officeUser.userNo(), emoji));
    }
}
