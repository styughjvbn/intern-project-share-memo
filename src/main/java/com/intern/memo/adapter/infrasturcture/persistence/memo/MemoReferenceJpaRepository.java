package com.intern.memo.adapter.infrasturcture.persistence.memo;


import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoReferenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import javax.validation.constraints.NotNull;
import java.util.Collection;
import java.util.List;

@Repository
public interface MemoReferenceJpaRepository extends JpaRepository<MemoReferenceEntity, Long> {
    List<MemoReferenceEntity> findByReferencedMemoIdIn(List<Long> referencedMemoIds);

    void deleteAllByMemoIdAndReferencedMemoIdIn(@NotNull Long memoId, Collection<Long> referencedMemoIds);

    void deleteAllByMemoIdOrReferencedMemoId(@NotNull Long memoId, @NotNull Long referencedMemoId);

    //For test
    boolean existsByMemoIdAndReferencedMemoId(Long memoId, Long referencedMemoId);
    boolean existsByMemoIdOrReferencedMemoId(Long memoId, Long referencedMemoId);
}
