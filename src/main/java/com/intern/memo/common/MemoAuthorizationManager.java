package com.intern.memo.common;


import com.intern.memo.application.port.MemoQueryPort;
import com.intern.memo.domain.memo.Memo;
import com.intern.memo.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MemoAuthorizationManager {
    private final MemoQueryPort memoQueryPort;
    
    public boolean canAccess(SecurityUser user, Long memoId) {
        List<Long> accessibleMemoIds = memoQueryPort.loadAllAccessibleMemoIdInMemos(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                List.of(memoId)
        );
        
        return !accessibleMemoIds.isEmpty();
    }

    public boolean isOwner(SecurityUser user, Long memoId) {
        //TODO: 비용이 높은 Memo 객체 조회 대신에 조금 더 효율적인 방법 검토 
        Memo memo = memoQueryPort.load(memoId);
        
        return memo.isOwner(user.getUserNo());
    }
}