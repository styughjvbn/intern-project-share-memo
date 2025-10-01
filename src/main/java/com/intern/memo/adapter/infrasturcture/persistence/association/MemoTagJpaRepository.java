package com.intern.memo.adapter.infrasturcture.persistence.association;


import com.intern.memo.adapter.infrasturcture.persistence.association.entity.MemoTagEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import javax.validation.constraints.NotNull;
import java.util.Collection;
import java.util.List;

@Repository
public interface MemoTagJpaRepository extends JpaRepository<MemoTagEntity, Long> {
    void deleteAllByTagIdIsInAndMemoId(Collection<Long> tagIds, @NotNull Long memoId);

    //For test
    List<MemoTagEntity> findAllByMemoId(Long memoId);
    List<MemoTagEntity> findAllByTagId(Long id);
    boolean existsByMemoIdAndTagId(Long memoId, Long tagId);
    int countByMemoId(Long memoId);
}
