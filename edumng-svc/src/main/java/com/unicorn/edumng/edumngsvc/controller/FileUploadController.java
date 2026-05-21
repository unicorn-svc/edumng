package com.unicorn.edumng.edumngsvc.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

/**
 * 파일 업로드 컨트롤러 (S3 호환)
 *
 * <p>커리큘럼·로고·서명 등 파일을 MinIO에 업로드하고 fileId를 반환한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "File Upload", description = "파일 업로드")
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileUploadController {

    private final S3Client s3Client;

    @Value("${app.s3.bucket:edumng-files}")
    private String bucket;

    @Operation(summary = "파일 업로드", description = "multipart 파일을 S3 호환 스토리지에 업로드한다.")
    @PostMapping("/upload")
    public ResponseEntity<FileUploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", defaultValue = "general") String category) throws IOException {
        String extension = "";
        String originalName = file.getOriginalFilename();
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf('.'));
        }
        String fileId = UUID.randomUUID().toString().replace("-", "");
        String objectKey = category + "/" + fileId + extension;

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .contentType(file.getContentType())
                        .build(),
                RequestBody.fromBytes(file.getBytes())
        );

        log.info("파일 업로드 완료: bucket={}, key={}", bucket, objectKey);

        return ResponseEntity.ok(FileUploadResponse.builder()
                .fileId(fileId)
                .objectKey(objectKey)
                .size(file.getSize())
                .build());
    }

    @Getter
    @Builder
    public static class FileUploadResponse {
        private String fileId;
        private String objectKey;
        private long size;
    }
}
