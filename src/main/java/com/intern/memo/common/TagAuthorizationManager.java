package com.intern.memo.common;


import com.intern.memo.application.port.TagPort;
import com.intern.memo.domain.tag.Tag;
import com.intern.memo.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TagAuthorizationManager {
    private final TagPort tagPort;
    
    public boolean isOwner(SecurityUser user, Long tagId) {
        Tag tag = tagPort.load(
                tagId
        );
        
        return tag.getOwnerUserNo().equals(user.getUserNo());
    }
}