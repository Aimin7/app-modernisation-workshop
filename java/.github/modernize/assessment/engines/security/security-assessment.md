# Security Assessment Report

**Generated:** 2026-11-27T10:31:35.5504870Z

## Summary

| Metric | Count |
|--------|-------|
| Total Findings | 12 |
| CVE Vulnerabilities | 0 |
| CWE Vulnerabilities | 12 |
| Total Rules Assessed | 59 |
| Rules Passed | 47 |

### By Severity

| Severity | Count |
|----------|-------|
| optional | 5 |
| potential | 7 |

## CWE Findings (Code-Level Vulnerabilities)

### CWE-662: Improper Synchronization

- **Category:** Concurrency & Synchronization
- **Severity:** potential
- **Story Points:** 8
- **Files:** web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java, worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java, web/src/main/java/com/microsoft/migration/assets/service/BackupMessageProcessor.java, worker/src/main/java/com/microsoft/migration/assets/worker/service/AbstractFileProcessingService.java

> The web service and worker both access the same local storage tree concurrently through Rabbit listeners and HTTP requests. LocalFileStorageService.uploadObject() copies with REPLACE_EXISTING and deleteObject() deletes files at lines 95 and 124-131, while LocalFileProcessingService.uploadThumbnail() copies thumbnails at lines 48-49 and AbstractFileProcessingService.processImage() also writes Rabbit acknowledgments and temporary files at lines 24-75. These operations are not synchronized even when the same key or thumbnail path is in use.

### CWE-820: Missing Synchronization

- **Category:** Concurrency & Synchronization
- **Severity:** potential
- **Story Points:** 8
- **Files:** web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java, worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java

> Rabbit listeners can process multiple messages concurrently and Spring web requests are also concurrent, but the local-storage implementation performs shared file writes, replacements, and deletions without synchronized methods or an explicit lock. The conflicting operations include uploadObject() and deleteObject() in LocalFileStorageService and download/upload handling in LocalFileProcessingService.

### CWE-259: Use of Hard-coded Password

- **Category:** Credentials & Secrets
- **Severity:** optional
- **Story Points:** 5
- **Files:** scripts/startapp.sh, web/src/main/resources/application.properties

> The local database startup script and application datasource configuration use a fixed database password (startapp.sh:11; application.properties:22).

### CWE-778: Insufficient Logging

- **Category:** Credentials & Secrets
- **Severity:** potential
- **Story Points:** 3
- **Files:** web/src/main/java/com/microsoft/migration/assets/config/WebMvcConfig.java, web/src/main/java/com/microsoft/migration/assets/controller/S3Controller.java

> WebMvcConfig.addInterceptors excludes /storage/view/** from the logging interceptor (lines 40-42), while S3Controller.viewObject serves stored file contents (lines 79-93). As a result, these file-read/download requests are omitted from the application's file-operation logs.

### CWE-798: Use of Hard-coded Credentials

- **Category:** Credentials & Secrets
- **Severity:** optional
- **Story Points:** 5
- **Files:** scripts/startapp.sh, web/src/main/resources/application.properties

> A fixed database username/password pair is used to provision the local database and configure the application's datasource (startapp.sh:10-11; application.properties:21-22). Secret values are intentionally omitted.

### CWE-22: Improper Limitation of a Pathname to a Restricted Directory ('Path Traversal')

- **Category:** File & Path Security
- **Severity:** optional
- **Story Points:** 8
- **Files:** web/src/main/java/com/microsoft/migration/assets/controller/S3Controller.java, web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java

> S3Controller.uploadObject (line 42) passes the uploaded MultipartFile to LocalFileStorageService.uploadObject. At lines 89-95, the original filename is cleaned and checked only for a '..' substring, then resolved against rootLocation and copied. An absolute filename is not rejected by this check, so Path.resolve can target a location outside the configured storage directory.

### CWE-36: Absolute Path Traversal

- **Category:** File & Path Security
- **Severity:** optional
- **Story Points:** 5
- **Files:** web/src/main/java/com/microsoft/migration/assets/controller/S3Controller.java, web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java

> S3Controller.uploadObject (line 42) exposes the upload flow. LocalFileStorageService.uploadObject (lines 89-95) accepts a cleaned absolute filename because validation only checks for '..'; rootLocation.resolve(filename) can therefore resolve to the absolute path and Files.copy writes the uploaded content outside the storage directory.

### CWE-477: Use of Obsolete Function

- **Category:** Code Quality
- **Severity:** optional
- **Story Points:** 1
- **Files:** web/src/main/java/com/microsoft/migration/assets/config/WebMvcConfig.java

> WebMvcConfig extends the deprecated WebMvcConfigurerAdapter and its FileOperationLoggingInterceptor extends the deprecated HandlerInterceptorAdapter.

### CWE-772: Missing Release of Resource after Effective Lifetime

- **Category:** Code Quality
- **Severity:** potential
- **Story Points:** 3
- **Files:** web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java

> LocalFileStorageService.listObjects() consumes the stream returned by Files.walk(rootLocation, 1) without closing it. The stream retains an open directory resource after the terminal collect operation.

### CWE-775: Missing Release of File Descriptor or Handle after Effective Lifetime

- **Category:** Code Quality
- **Severity:** potential
- **Story Points:** 3
- **Files:** web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java

> LocalFileStorageService.listObjects() does not close the Files.walk(rootLocation, 1) stream; its underlying directory stream/handle remains open after collecting the result.

### CWE-789: Memory Allocation with Excessive Size Value

- **Category:** Code Quality
- **Severity:** potential
- **Story Points:** 5
- **Files:** worker/src/main/java/com/microsoft/migration/assets/worker/service/AbstractFileProcessingService.java

> AbstractFileProcessingService.generateThumbnail() calls ImageIO.read(input.toFile()) on uploaded image data without validating decoded dimensions or pixel count. A compressed image with very large dimensions can cause excessive BufferedImage memory allocation despite the upload byte-size limit.

### CWE-99: Improper Control of Resource Identifiers ('Resource Injection')

- **Category:** Injection Attacks
- **Severity:** potential
- **Story Points:** 3
- **Files:** web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java

> LocalFileStorageService.uploadObject at lines 89–95 uses a client-controlled multipart filename as a filesystem resource identifier. Its traversal check rejects '..' but permits absolute Unix paths, which can resolve outside rootLocation; the uploaded data is then written with REPLACE_EXISTING, permitting overwrite of a file writable by the application. The upload is exposed through S3Controller (lines 42, 49).

