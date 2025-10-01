package com.intern.memo.adapter.web.memo.request;


import com.intern.memo.domain.memo.ShareRangeType;

import javax.validation.constraints.NotBlank;
import java.util.List;

public record MemoCommandRequest(
        @NotBlank
        String rawText,
        @NotBlank
        List<Long> attachedFileIds,
        @NotBlank
        ShareRangeType shareRangeType,
        @NotBlank
        List<Long> referencingRelation
){
}
