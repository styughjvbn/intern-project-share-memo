package com.intern.memo.adapter.web.fileasset;


import com.intern.memo.adapter.web.fileasset.response.FileAssetResponse;
import com.intern.memo.application.dto.FileAssetResource;
import com.intern.memo.application.service.FileAssetService;
import com.intern.memo.common.ApiResponse;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.fileasset.FileAsset;
import com.intern.memo.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/file-assets")
@RequiredArgsConstructor
public class FileAssetController {
    private final FileAssetService fileAssetService;

    @PostMapping("")
    public ResponseEntity<ApiResponse> createFileAsset(@AuthenticationPrincipal SecurityUser user,
                                                       MultipartFile multipartFile) {
        FileAsset fileAsset = fileAssetService.createFileAssetWithStore(
                new OfficeUser(user.getUserNo(), user.getOfficeNo()),
                multipartFile
        );
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{fileAssetId}").buildAndExpand(fileAsset.getId()).toUri();

        return ResponseEntity.created(uri).body(ApiResponse.ofObject(FileAssetResponse.from(fileAsset)));
    }

    @DeleteMapping("/personal/detached")
    public ResponseEntity<ApiResponse> deletePersonalDetachedFileAsset(@AuthenticationPrincipal SecurityUser user) {
        List<FileAsset> deletedFileAssetIds = fileAssetService.softDeleteDetachedFileAssets(
                new OfficeUser(user.getUserNo(), user.getOfficeNo())
        );
        return ResponseEntity.ok().body(ApiResponse.ofObject(deletedFileAssetIds.size()));
    }

    @GetMapping("/personal")
    public ResponseEntity<ApiResponse> readPersonalFileAssetInfos(@AuthenticationPrincipal SecurityUser user) {
        List<FileAsset> fileAssets = fileAssetService.readPersonalFileAssets(new OfficeUser(user.getUserNo(), user.getOfficeNo()));

        return ResponseEntity.ok().body(ApiResponse.ofObject(
                fileAssets.stream().map(FileAssetResponse::from).toList()
        ));
    }

    //TODO: 메모에 포함된 파일 다운로드는 memoId와 함께 별도의 endpoint 로 요청(접근 가능한 메모의 파일 다운로드)
    //본인이 생성한 파일 다운로드만 제공
    @GetMapping("/personal/{fileAssetId}/download")
    @PreAuthorize("@fileAssetAuthorizationManager.isOwner(#user, #fileAssetId)")
    public ResponseEntity<Resource> downloadFile(@AuthenticationPrincipal SecurityUser user,
                                                 @PathVariable Long fileAssetId) {
        FileAssetResource fileDownloadResource = fileAssetService.downloadFileAsset(fileAssetId);
        String fileName = URLEncoder.encode(fileDownloadResource.filename(), StandardCharsets.UTF_8);
        
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileDownloadResource.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(fileDownloadResource.fileSize()))
                .body(fileDownloadResource.resource());
    }
}
