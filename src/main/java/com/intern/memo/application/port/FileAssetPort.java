package com.intern.memo.application.port;



import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;

import java.util.List;
import java.util.Map;

public interface FileAssetPort {
    List<FileAsset> loadAllByMemoId(Long memoId);

    List<FileAsset> loadAll(List<Long> fileAssetIds);

    Map<Long, List<FileAsset>> loadAllInMemos(List<Long> memoIds);

    FileAsset save(FileAsset fileAsset);

    List<FileAsset> saveAll(List<FileAsset> fileAssets);

    List<FileAsset> loadAllByUserNo(OfficeUser officeUser);

    List<FileAsset> loadAllDetachedByUserNo(OfficeUser officeUser);

    FileAsset load(Long fileAssetId);
}
