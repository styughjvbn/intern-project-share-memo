package com.intern.memo.adapter.infrasturcture.persistence.memo;


import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.MemoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;

@Repository
public interface MemoJpaRepository extends JpaRepository<MemoEntity, Long> {
    long countAllByIdIn(Collection<Long> ids);
}
