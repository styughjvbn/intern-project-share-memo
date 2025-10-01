package com.intern.memo.adapter.web.tag;


import com.intern.memo.adapter.web.tag.request.TagCommandRequest;
import com.intern.memo.adapter.web.tag.response.TagDetailResponse;
import com.intern.memo.adapter.web.tag.response.TagResponse;
import com.intern.memo.application.dto.TagDetail;
import com.intern.memo.application.service.TagService;
import com.intern.memo.common.ApiResponse;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.tag.Tag;
import com.intern.memo.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/tags")
@RequiredArgsConstructor
public class TagController {
    private final TagService tagService;

    @PostMapping("")
    public ResponseEntity<ApiResponse> createTag(@AuthenticationPrincipal SecurityUser user,
                                                 @RequestBody TagCommandRequest tagCreateRequest) {
        Tag tag = tagService.createTag(
                new OfficeUser(
                        user.getUserNo(),
                        user.getOfficeNo()),
                tagCreateRequest.tagName()
        );

        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{tagId}").buildAndExpand(tag.getId()).toUri();
        TagResponse tagResponse = TagResponse.from(tag);

        return ResponseEntity.created(uri).body(ApiResponse.ofObject(tagResponse));
    }

    @PutMapping("/{tagId}")
    @PreAuthorize("@tagAuthorizationManager.isOwner(#user, #tagId)")
    public ResponseEntity<ApiResponse> updateTag(@AuthenticationPrincipal SecurityUser user,
                                                 @PathVariable Long tagId, @RequestBody TagCommandRequest tagUpdateRequest) {
        Tag tag = tagService.updateTag(
                tagId,
                tagUpdateRequest.tagName()
        );

        TagResponse tagResponse = TagResponse.from(tag);

        return ResponseEntity.ok(ApiResponse.ofObject(tagResponse));
    }

    @DeleteMapping("/{tagId}")
    @PreAuthorize("@tagAuthorizationManager.isOwner(#user, #tagId)")
    public ResponseEntity<ApiResponse> deleteTag(@AuthenticationPrincipal SecurityUser user,
                                                 @PathVariable Long tagId) {
        tagService.deleteTag(
                new OfficeUser(
                        user.getUserNo(),
                        user.getOfficeNo()),
                tagId
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/personal")
    public ResponseEntity<ApiResponse> readPersonalTags(@AuthenticationPrincipal SecurityUser user) {
        List<TagDetail> tagDetails = tagService.readPersonalTags(
                new OfficeUser(
                        user.getUserNo(),
                        user.getOfficeNo())
        );

        return ResponseEntity.ok(ApiResponse.ofObject(
                tagDetails.stream().map(TagDetailResponse::from).toList()
        ));
    }

    @GetMapping("/shared")
    public ResponseEntity<ApiResponse> readSharedTags(@AuthenticationPrincipal SecurityUser user) {
        List<TagDetail> tagDetails = tagService.readSharedTags(
                new OfficeUser(
                        user.getUserNo(),
                        user.getOfficeNo())
        );

        return ResponseEntity.ok(ApiResponse.ofObject(
                tagDetails.stream().map(TagDetailResponse::from).toList()
        ));
    }
}
