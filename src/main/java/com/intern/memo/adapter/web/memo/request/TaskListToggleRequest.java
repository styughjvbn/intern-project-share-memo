package com.intern.memo.adapter.web.memo.request;

import javax.validation.constraints.NotBlank;

public record TaskListToggleRequest(
        @NotBlank
        Integer taskListItemId,
        @NotBlank
        Boolean checked
){
}
