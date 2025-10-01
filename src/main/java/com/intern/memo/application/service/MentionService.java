package com.intern.memo.application.service;


import com.intern.memo.application.port.MentionPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.mention.MentionType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MentionService {
    private final MentionPort mentionPort;

    @Transactional
    public List<Mention> createUserMentions(OfficeUser officeUser, Long memoId, List<Long> targetUserNos) {
        List<Mention> mentions = mentionPort.saveAll(targetUserNos.stream()
                .map(targetUserNo -> Mention.withoutId(memoId, officeUser.userNo(), targetUserNo, MentionType.USER)).toList()
        );
        //추후 멘션 생성시에 알림 이벤트 생성
        return mentions;
    }

    @Transactional
    public List<Mention> updateUserMentions(OfficeUser officeUser, Long memoId, List<Long> newTargetUserNos) {
        List<Mention> existingMentions = mentionPort.loadAllByMemoId(memoId);
        Set<Long> desiredUserNosSet = new HashSet<>(newTargetUserNos);

        // 삭제할 멘션을 식별 : 기존 멘션 중 새로운 사용자 목록에 없는 경우
        List<Mention> mentionsToDelete = existingMentions.stream()
                .filter(mention -> !desiredUserNosSet.contains(mention.getTargetId()))
                .toList();

        // 생성할 멘션을 식별 : 새로운 사용자 목록에는 있지만 기존 멘션에는 없는 경우
        Set<Long> existingTargetUserNosSet = existingMentions.stream()
                .map(Mention::getTargetId)
                .collect(Collectors.toSet());
        List<Long> targetUserNosToCreate = desiredUserNosSet.stream()
                .filter(targetUserNo -> !existingTargetUserNosSet.contains(targetUserNo))
                .toList();

        boolean changed = false;

        if (!mentionsToDelete.isEmpty()) {
            mentionPort.deleteAll(mentionsToDelete);
            changed = true;
        }

        if (!targetUserNosToCreate.isEmpty()) {
            createUserMentions(officeUser, memoId, targetUserNosToCreate);
            changed = true;
        }

        if (changed) {
            return mentionPort.loadAllByMemoId(memoId);
        } else {
            return existingMentions;
        }
    }
}
