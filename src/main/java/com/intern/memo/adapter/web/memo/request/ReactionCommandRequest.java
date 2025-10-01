package com.intern.memo.adapter.web.memo.request;

import javax.validation.constraints.NotNull;

public record ReactionCommandRequest (
        @NotNull
        String emoji
){
}
