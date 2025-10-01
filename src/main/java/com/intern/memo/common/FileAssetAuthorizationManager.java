package com.intern.memo.common;


import com.intern.memo.application.port.FileAssetPort;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FileAssetAuthorizationManager {
    private final FileAssetPort fileAssetPort;
    
    public boolean isOwner(SecurityUser user, Long fileAssetId) {
        FileAsset fileAsset = fileAssetPort.load(fileAssetId);
        return fileAsset.isOwner(user.getUserNo());
    }
}