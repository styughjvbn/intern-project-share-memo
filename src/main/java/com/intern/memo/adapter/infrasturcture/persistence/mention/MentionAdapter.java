package com.intern.memo.adapter.infrasturcture.persistence.mention;


import com.intern.memo.adapter.infrasturcture.persistence.mention.entity.MentionEntity;
import com.intern.memo.application.port.MentionPort;
import com.intern.memo.domain.mention.Mention;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class MentionAdapter implements MentionPort {
    private final MentionJpaRepository mentionJpaRepository;

    @Override
    public List<Mention> saveAll(List<Mention> mentions) {
        List<MentionEntity> mentionEntities = new ArrayList<>();

        for (Mention mention : mentions) {
            mentionEntities.add(MentionEntity.from(mention));
        }
        mentionEntities = mentionJpaRepository.saveAll(mentionEntities);
        return mentionEntities.stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    @Override
    public Map<Long, List<Mention>> loadAllInMemos(List<Long> memoIds) { // 반환 타입 변경
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<MentionEntity> mentionEntities = mentionJpaRepository.findAllByMemoIdIn(memoIds);

        Map<Long, List<MentionEntity>> groupedEntities = mentionEntities.stream()
                .collect(Collectors.groupingBy(MentionEntity::getMemoId));

        return memoIds.stream()
                .collect(Collectors.toMap(
                        memoId -> memoId, // Key: memoId
                        memoId -> groupedEntities.getOrDefault(memoId, Collections.emptyList()) // Value: List<Mention>
                                .stream()
                                .map(this::mapToDomain)
                                .collect(Collectors.toList())
                ));
    }

    @Override
    public List<Mention> loadAllByMemoId(Long memoId) {
        return loadAllInMemos(List.of(memoId)).get(memoId);
    }

    @Override
    public void deleteAll(List<Mention> mentions) {
        mentionJpaRepository.deleteAll(mentions.stream().map(MentionEntity::from).toList());
    }

    private Mention mapToDomain(MentionEntity mentionEntity) {
        return Mention.withId(
                mentionEntity.getId(),
                mentionEntity.getMemoId(),
                mentionEntity.getMentionedBy(),
                mentionEntity.getTargetId(),
                mentionEntity.getMentionType()
        );
    }
}
