package com.intern.memo.adapter.infrasturcture.persistence.memo;


import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoEntity;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoReferenceEntity;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.ReactionEntity;
import com.intern.memo.application.port.MemoPort;
import com.intern.memo.domain.memo.MarkdownFeatures;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.Reaction;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MemoAdapter implements MemoPort {

    private final MemoJpaRepository memoJpaRepository;
    private final ReactionJpaRepository reactionJpaRepository;
    private final MemoReferenceJpaRepository memoReferenceJpaRepository;

    @Override
    public Memo save(Memo memo) {
        MemoEntity memoEntity = MemoEntity.from(memo);
        return persistMemo(memo, memoEntity);
    }

    @Override
    public Memo saveWithHtml(Memo memo, String html) {
        MemoEntity memoEntity = MemoEntity.of(memo, html);
        return persistMemo(memo, memoEntity);
    }

    private Memo persistMemo(Memo memo, MemoEntity memoEntity) {
        memoEntity = memoJpaRepository.save(memoEntity);
        Long memoId = memoEntity.getId();
        return Memo.withId(
                memoId,
                memoEntity.getOwnerUserNo(),
                memoEntity.getOfficeNo(),
                memoEntity.getCreatedAt(),
                memoEntity.getUpdatedAt(),
                new MarkdownFeatures(
                        memoEntity.getRawText(),
                        memoEntity.getIsTaskAllCompleted(),
                        memoEntity.getHasTaskList(),
                        memoEntity.getHasCodeBlock(),
                        memoEntity.getHasLink()
                ),
                memoEntity.getShareRangeType(),
                memo.getReplyInfo(),
                memoEntity.getIsDeleted(),
                memoEntity.getIsArchived(),
                memo.getReferencingMemoIds(),
                memo.getAttachedFileAssetIds(),
                memo.getMentionIds(),
                memo.getTagIds()
        );
    }

    @Override
    public void delete(Long memoId) {
        memoJpaRepository.deleteById(memoId);
    }

    @Override
    public void saveReaction(Reaction reaction) {
        if (reactionJpaRepository.existsByMemoIdAndUserNoAndEmoji(
                reaction.getMemoId(),
                reaction.getUserNo(),
                reaction.getEmoji()
        )) {
            return;
        }

        try {
            reactionJpaRepository.save(ReactionEntity.from(reaction));
        } catch (DataIntegrityViolationException ignored) {
            // Concurrent duplicate add requests are idempotent at the API boundary.
        }
    }

    @Override
    public void deleteReaction(Reaction reaction) {
        reactionJpaRepository.deleteByMemoIdAndUserNoAndEmoji(
                reaction.getMemoId(),
                reaction.getUserNo(),
                reaction.getEmoji()
        );
    }

    @Override
    public void saveReferencingRelation(Long memoId, List<Long> otherMemoIds) {
        memoReferenceJpaRepository.saveAll(
                otherMemoIds.stream()
                        .map(otherMemoId -> MemoReferenceEntity.of(memoId, otherMemoId)).toList()
        );
    }

    @Override
    public void deleteReferencingRelation(Long memoId, List<Long> otherMemoIds) {
        memoReferenceJpaRepository.deleteAllByMemoIdAndReferencedMemoIdIn(memoId, otherMemoIds);
    }

    @Override
    public void deleteAllReferenceRelation(Long memoId) {
        memoReferenceJpaRepository.deleteAllByMemoIdOrReferencedMemoId(memoId, memoId);
    }

    @Override
    public boolean existsAll(List<Long> memoIds) {
        long count = memoJpaRepository.countAllByIdIn(memoIds);

        return count == memoIds.size();
    }
}
