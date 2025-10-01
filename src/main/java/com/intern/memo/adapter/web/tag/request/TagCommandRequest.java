package com.intern.memo.adapter.web.tag.request;

import javax.validation.constraints.NotBlank;

public record TagCommandRequest(
        @NotBlank
        String tagName
) {
}
