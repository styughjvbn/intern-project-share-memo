package com.intern.memo.domain.office;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class Office {
    private Long id;
    private Long officeNo;
    private GlobalSetting globalSetting;


    public void validateMemoLength(String rawText) {

    }

    public void validateReplyDepth(Long parentMemoDepth) {

    }

    public void validateFileSize(Long fileSize) {

    }

    public void assertReplyEnabled(){

    }
}
