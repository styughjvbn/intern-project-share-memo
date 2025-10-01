package com.intern.memo.domain.tag;

import lombok.*;
import org.springframework.util.StringUtils;

@Getter
@ToString
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode(of = {"id"})
public class Tag {
    private final Long id;
    private final Long ownerUserNo;
    private final Long officeNo;
    private String tagName;
    
    public static Tag withoutId(Long ownerUserNo, Long officeNo, String tagName) {
        return Tag.builder()
                .ownerUserNo(ownerUserNo)
                .officeNo(officeNo)
                .tagName(tagName).build();
    }
    
    public static Tag withId(Long id, Long ownerUserNo, Long officeNo, String tagName) {
        return Tag.builder()
                .id(id)
                .ownerUserNo(ownerUserNo)
                .officeNo(officeNo)
                .tagName(tagName).build();
    }
    
    public void update(String newTagName){
        updateString(newTagName);
    }
    
    private void updateString(String newTagName){
        if(!StringUtils.hasLength(newTagName)){
            throw new IllegalArgumentException("tagName cannot be null or empty");
        }
        this.tagName = newTagName;
    }

    public boolean isOwner(Long userNo){
        return ownerUserNo.equals(userNo);
    }
}
