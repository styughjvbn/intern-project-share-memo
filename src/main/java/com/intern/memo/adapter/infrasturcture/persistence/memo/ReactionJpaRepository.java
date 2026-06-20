package com.intern.memo.adapter.infrasturcture.persistence.memo;


import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.ReactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ReactionJpaRepository extends JpaRepository<ReactionEntity, Long> {
    List<ReactionEntity> findAllByMemoIdIn(Collection<Long> memoIds);

    void deleteByMemoIdAndUserNoAndEmoji(Long memoId, Long userNo, String emoji);

    //For test
    boolean existsByMemoIdAndUserNoAndEmoji(Long memoId, Long aLong, String emoji);

    long countByMemoIdAndUserNoAndEmoji(Long memoId, Long userNo, String emoji);
}
