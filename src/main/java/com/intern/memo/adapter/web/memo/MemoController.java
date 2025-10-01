package com.intern.memo.adapter.web.memo;

import com.intern.memo.adapter.web.memo.request.MemoCommandRequest;
import com.intern.memo.adapter.web.memo.request.ReactionCommandRequest;
import com.intern.memo.adapter.web.memo.request.TaskListToggleRequest;
import com.intern.memo.adapter.web.memo.response.MemoDetailResponse;
import com.intern.memo.application.dto.MemoDetail;
import com.intern.memo.application.dto.MemoQueryFilter;
import com.intern.memo.application.service.MemoQueryService;
import com.intern.memo.application.service.MemoService;
import com.intern.memo.common.ApiResponse;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/memos")
@RequiredArgsConstructor
public class MemoController {
    private final MemoService memoService;
    private final MemoQueryService memoQueryService;

    @PostMapping("")
    public ResponseEntity<ApiResponse> createMemo(@AuthenticationPrincipal SecurityUser user,
                                                  @RequestBody MemoCommandRequest memoCreateRequest) {
        MemoDetail memoDetail = memoService.createMemo(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                memoCreateRequest.rawText(),
                memoCreateRequest.attachedFileIds(),
                memoCreateRequest.shareRangeType(),
                memoCreateRequest.referencingRelation()
        );

        MemoDetailResponse memoDetailResponse = MemoDetailResponse.from(memoDetail);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{memoId}").buildAndExpand(memoDetail.id()).toUri();

        return ResponseEntity.created(uri).body(ApiResponse.ofObject(memoDetailResponse));
    }

    @PutMapping("/{memoId}")
    @PreAuthorize("@memoAuthorizationManager.isOwner(#user, #memoId)")
    public ResponseEntity<ApiResponse> updateMemo(@AuthenticationPrincipal SecurityUser user,
                                                  @PathVariable Long memoId,
                                                  @RequestBody MemoCommandRequest memoUpdateRequest) {
        MemoDetail memoDetail = memoService.updateMemo(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                memoId,
                memoUpdateRequest.rawText(),
                memoUpdateRequest.attachedFileIds(),
                memoUpdateRequest.shareRangeType(),
                memoUpdateRequest.referencingRelation()
        );

        MemoDetailResponse memoDetailResponse = MemoDetailResponse.from(memoDetail);
        return ResponseEntity.ok(ApiResponse.ofObject(memoDetailResponse));
    }

    @DeleteMapping("/{memoId}")
    @PreAuthorize("@memoAuthorizationManager.isOwner(#user, #memoId)")
    public ResponseEntity<ApiResponse> deleteMemo(@AuthenticationPrincipal SecurityUser user,
                                                  @PathVariable Long memoId) {
        memoService.softDeleteMemo(
                new OfficeUser(user.getUserNo(), user.getOfficeNo())
                , memoId
        );
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{memoId}/reaction/add")
    @PreAuthorize("@memoAuthorizationManager.canAccess(#user, #memoId)")
    public ResponseEntity<ApiResponse> addReaction(@AuthenticationPrincipal SecurityUser user,
                                                      @PathVariable Long memoId,
                                                   @RequestBody ReactionCommandRequest reactionAddRequest) {
        memoService.addReaction(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                memoId,
                reactionAddRequest.emoji()
        );
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{memoId}/reaction/delete")
    @PreAuthorize("@memoAuthorizationManager.canAccess(#user, #memoId)")
    public ResponseEntity<ApiResponse> deleteReaction(@AuthenticationPrincipal SecurityUser user,
                                                      @PathVariable Long memoId, 
                                                      @RequestBody ReactionCommandRequest reactionDeleteRequest) {
        memoService.deleteReaction(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                memoId,
                reactionDeleteRequest.emoji()
        );
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{memoId}/task-list")
    @PreAuthorize("@memoAuthorizationManager.isOwner(#user, #memoId)")
    public ResponseEntity<ApiResponse> checkTaskListItem(@AuthenticationPrincipal SecurityUser user,
                                                   @PathVariable Long memoId,
                                                   @RequestBody TaskListToggleRequest taskListToggleRequest) {
        memoService.checkTaskListItem(
                memoId,
                taskListToggleRequest.taskListItemId(),
                taskListToggleRequest.checked()
        );
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{memoId}")
    @PreAuthorize("@memoAuthorizationManager.canAccess(#user, #memoId)")
    public ResponseEntity<ApiResponse> readMemo(@AuthenticationPrincipal SecurityUser user,
                                                @PathVariable Long memoId) {
        MemoDetail memoDetail = memoQueryService.readMemoDetail(memoId);
        MemoDetailResponse memoDetailResponse = MemoDetailResponse.from(memoDetail);

        return ResponseEntity.ok(ApiResponse.ofObject(memoDetailResponse));
    }

    //무한 스크롤로 동작합니다.
    @GetMapping("")
    public ResponseEntity<ApiResponse> readMemos(@AuthenticationPrincipal SecurityUser user,
                                                 MemoQueryFilter memoQueryFilter,
                                                 Pageable pageable) {
        List<MemoDetail> memoDetails = memoQueryService.queryMemoDetails(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                memoQueryFilter,
                pageable
        );

        List<MemoDetailResponse> memoDetailResponses = memoDetails.stream().map(MemoDetailResponse::from).toList();

        return ResponseEntity.ok(ApiResponse.ofObject(memoDetailResponses));
    }
}
