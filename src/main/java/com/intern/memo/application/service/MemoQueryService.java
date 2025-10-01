package com.intern.memo.application.service;


import com.intern.memo.application.dto.MemoDetail;
import com.intern.memo.application.dto.MemoQueryFilter;
import com.intern.memo.application.port.FileAssetPort;
import com.intern.memo.application.port.MemoQueryPort;
import com.intern.memo.application.port.MentionPort;
import com.intern.memo.application.port.TagPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.domain.memo.Reaction;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.tag.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MemoQueryService {
    private final MemoQueryPort memoQueryPort;
    private final TagPort tagPort;
    private final FileAssetPort fileAssetPort;
    private final MentionPort mentionPort;

    @Transactional(readOnly = true)
    public MemoDetail readMemoDetail(Long memoId) {
        Memo memo = memoQueryPort.load(memoId);

        return MemoDetail.of(
                memo,
                memoQueryPort.loadAllReferenceBacklink(memoId),
                fileAssetPort.loadAllByMemoId(memoId),
                mentionPort.loadAllByMemoId(memoId),
                tagPort.loadAll(memo.getTagIds()),
                memoQueryPort.loadAllReaction(memoId),
                memoQueryPort.loadHtmlText(memoId)
        );
    }

    @Transactional(readOnly = true)
    public List<MemoDetail> queryMemoDetails(OfficeUser officeUser, MemoQueryFilter memoQueryFilter, Pageable pageable) {
        List<Memo> memos = memoQueryPort.loadAllAccessibleMemo(officeUser, memoQueryFilter, pageable);

        List<Long> memoIds = memos.stream().map(Memo::getId).toList();

        Map<Long, List<Long>> referencedBacklink = memoQueryPort.loadAllReferenceBacklinksInMemos(memoIds);
        Map<Long, List<FileAsset>> attachedFileAssets = fileAssetPort.loadAllInMemos(memoIds);
        Map<Long, List<Mention>> mentions = mentionPort.loadAllInMemos(memoIds);
        Map<Long, List<Tag>> tags = tagPort.loadAllInMemos(memoIds);
        Map<Long, String> htmlTexts = memoQueryPort.loadAllHtmlTextInMemos(memoIds);
        Map<Long, List<Reaction>> reactions = memoQueryPort.loadAllReactionInMemos(memoIds);

        return memos.stream().map(memo -> MemoDetail.of(
                memo,
                referencedBacklink.get(memo.getId()),
                attachedFileAssets.get(memo.getId()),
                mentions.get(memo.getId()),
                tags.get(memo.getId()),
                reactions.get(memo.getId()),
                htmlTexts.get(memo.getId())
        )).toList();
    }
}
