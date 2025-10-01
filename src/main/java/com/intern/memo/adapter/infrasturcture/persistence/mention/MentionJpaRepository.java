package com.intern.memo.adapter.infrasturcture.persistence.mention;

import com.intern.memo.adapter.infrasturcture.persistence.mention.entity.MentionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface MentionJpaRepository extends JpaRepository<MentionEntity, Long> {
    List<MentionEntity> findAllByMemoIdIn(Collection<Long> memoIds);

    //For test
    List<MentionEntity> findAllByMemoId(Long id);
    int countByMemoId(Long id);
    boolean existsByMemoIdAndTargetId(Long memoId, Long targetId);
}
