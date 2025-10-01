package com.intern.memo.adapter.infrasturcture.persistence.tag;

import com.intern.memo.adapter.infrasturcture.persistence.tag.entity.TagEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TagJpaRepository extends JpaRepository<TagEntity, Long> {
}
