package com.intern.memo.adapter.infrasturcture.persistence.fileasset;


import com.intern.memo.adapter.infrasturcture.persistence.fileasset.entity.FileAssetEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import javax.validation.constraints.NotNull;
import java.util.Collection;
import java.util.List;

@Repository
public interface FileAssetJpaRepository extends JpaRepository<FileAssetEntity, Long> {
    List<FileAssetEntity> findAllByMemoIdIn(Collection<Long> memoIds);

    List<FileAssetEntity> findByOwnerUserNo(@NotNull Long ownerUserNo);

    List<FileAssetEntity> findByOwnerUserNoAndMemoIdIsNull(@NotNull Long ownerUserNo);

    //For test
    List<FileAssetEntity> findAllByMemoId(Long id);
}
