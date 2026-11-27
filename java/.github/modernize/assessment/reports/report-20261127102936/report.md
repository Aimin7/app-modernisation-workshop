# assets-manager-parent

## Summary

| Metric | Value |
|--------|-------|
| Total Issues | 20 |
| Mandatory Blockers | 6 |
| Potential Issues | 7 |

## Component Information

| Property | Value |
|----------|-------|
| Language | Java |
| Frameworks | Spring Boot, Spring |
| Build tools | Maven |
| JDK version | 8 |

## Cloud Readiness Issues

| Issue Name | Criticality | Story Points | Occurrences |
|------------|-------------|--------------|-------------|
| File system - Java NIO | Mandatory | 3 | [14](#File_system_-_Java_NIO) |
| Local JDBC Calls | Mandatory | 5 | [2](#Local_JDBC_Calls) |
| No Dockerfile found | Mandatory | 3 | 1 |
| Localhost Usage | Optional | 3 | [2](#Localhost_Usage) |

### Issue Details

<details id="File_system_-_Java_NIO">
<summary><b>File system - Java NIO</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java (line 17, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/AbstractFileProcessingService.java (line 17, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/AbstractFileProcessingService.java (line 16, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/FileProcessor.java (line 3, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java (line 10, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java (line 7, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java (line 8, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java (line 9, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/S3FileProcessingService.java (line 16, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/S3FileProcessingService.java (line 15, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/S3FileProcessingService.java (line 17, col 0)`
- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java (line 16, col 0)`
- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java (line 43, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java (line 27, col 0)`

</details>

<details id="Local_JDBC_Calls">
<summary><b>Local JDBC Calls</b> — affected files</summary>

- `worker/src/main/resources/application.properties (line 17, col 0)`
- `web/src/main/resources/application.properties (line 20, col 0)`

</details>

<details id="Localhost_Usage">
<summary><b>Localhost Usage</b> — affected files</summary>

- `web/src/main/resources/application.properties (line 14, col 0)`
- `worker/src/main/resources/application.properties (line 11, col 0)`

</details>

## Upgrade Issues

| Issue Name | Criticality | Story Points | Occurrences |
|------------|-------------|--------------|-------------|
| Spring Boot Version Has Reached the End of OSS Support | Mandatory | 8 | [11](#Spring_Boot_Version_Has_Reached_the_End_of_OSS_Support) |
| Spring Framework Version Has Reached the End of OSS Support | Mandatory | 8 | [8](#Spring_Framework_Version_Has_Reached_the_End_of_OSS_Support) |
| The java.annotation (Common Annotations) module has been removed from OpenJDK 11 | Mandatory | 2 | [2](#The_java_annotation_Common_Annotations_module_has_been_removed_from_OpenJDK_11) |
| Java Version is not the latest LTS | Optional | 8 | [1](#Java_Version_is_not_the_latest_LTS) |

### Issue Details

<details id="Spring_Boot_Version_Has_Reached_the_End_of_OSS_Support">
<summary><b>Spring Boot Version Has Reached the End of OSS Support</b> — affected files</summary>

- `web/pom.xml (line 55, col 0)`
- `web/pom.xml (line 27, col 0)`
- `web/pom.xml (line 60, col 0)`
- `web/pom.xml (line 39, col 0)`
- `web/pom.xml (line 45, col 0)`
- `web/pom.xml (line 23, col 0)`
- `web/pom.xml (line 31, col 0)`
- `worker/pom.xml (line 23, col 0)`
- `worker/pom.xml (line 49, col 0)`
- `worker/pom.xml (line 40, col 0)`
- `worker/pom.xml (line 27, col 0)`

</details>

<details id="Spring_Framework_Version_Has_Reached_the_End_of_OSS_Support">
<summary><b>Spring Framework Version Has Reached the End of OSS Support</b> — affected files</summary>

- `web/pom.xml (line 27, col 0)`
- `web/pom.xml (line 60, col 0)`
- `web/pom.xml (line 31, col 0)`
- `web/pom.xml (line 55, col 0)`
- `worker/pom.xml (line 27, col 0)`
- `worker/pom.xml (line 23, col 0)`
- `worker/pom.xml (line 40, col 0)`
- `worker/pom.xml (line 49, col 0)`

</details>

<details id="The_java_annotation_Common_Annotations_module_has_been_removed_from_OpenJDK_11">
<summary><b>The java.annotation (Common Annotations) module has been removed from OpenJDK 11</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java (line 14, col 0)`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java (line 6, col 0)`

</details>

<details id="Java_Version_is_not_the_latest_LTS">
<summary><b>Java Version is not the latest LTS</b> — affected files</summary>

- `pom.xml (line 19, col 0)`

</details>

## Security Issues

> **Note:** These issues were generated by AI and may contain inaccuracies or incomplete information. Please review carefully.

| Issue Name | Criticality | Story Points | Files |
|------------|-------------|--------------|-------|
| CWE-662: Improper Synchronization | Potential | 8 | [4](#CWE-662_Improper_Synchronization) |
| CWE-820: Missing Synchronization | Potential | 8 | [2](#CWE-820_Missing_Synchronization) |
| CWE-789: Memory Allocation with Excessive Size Value | Potential | 5 | [1](#CWE-789_Memory_Allocation_with_Excessive_Size_Value) |
| CWE-778: Insufficient Logging | Potential | 3 | [2](#CWE-778_Insufficient_Logging) |
| CWE-772: Missing Release of Resource after Effective Lifetime | Potential | 3 | [1](#CWE-772_Missing_Release_of_Resource_after_Effective_Lifetime) |
| CWE-775: Missing Release of File Descriptor or Handle after Effective Lifetime | Potential | 3 | [1](#CWE-775_Missing_Release_of_File_Descriptor_or_Handle_after_Effective_Lifetime) |
| CWE-99: Improper Control of Resource Identifiers ('Resource Injection') | Potential | 3 | [1](#CWE-99_Improper_Control_of_Resource_Identifiers_Resource_Injection) |
| CWE-22: Improper Limitation of a Pathname to a Restricted Directory ('Path Traversal') | Optional | 8 | [2](#CWE-22_Improper_Limitation_of_a_Pathname_to_a_Restricted_Directory_Path_Traversal) |
| CWE-259: Use of Hard-coded Password | Optional | 5 | [2](#CWE-259_Use_of_Hard-coded_Password) |
| CWE-798: Use of Hard-coded Credentials | Optional | 5 | [2](#CWE-798_Use_of_Hard-coded_Credentials) |
| CWE-36: Absolute Path Traversal | Optional | 5 | [2](#CWE-36_Absolute_Path_Traversal) |
| CWE-477: Use of Obsolete Function | Optional | 1 | [1](#CWE-477_Use_of_Obsolete_Function) |

### Security Issue Details

<details id="CWE-662_Improper_Synchronization">
<summary><b>CWE-662: Improper Synchronization</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java`
- `web/src/main/java/com/microsoft/migration/assets/service/BackupMessageProcessor.java`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/AbstractFileProcessingService.java`

</details>

<details id="CWE-820_Missing_Synchronization">
<summary><b>CWE-820: Missing Synchronization</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`
- `worker/src/main/java/com/microsoft/migration/assets/worker/service/LocalFileProcessingService.java`

</details>

<details id="CWE-789_Memory_Allocation_with_Excessive_Size_Value">
<summary><b>CWE-789: Memory Allocation with Excessive Size Value</b> — affected files</summary>

- `worker/src/main/java/com/microsoft/migration/assets/worker/service/AbstractFileProcessingService.java`

</details>

<details id="CWE-778_Insufficient_Logging">
<summary><b>CWE-778: Insufficient Logging</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/config/WebMvcConfig.java`
- `web/src/main/java/com/microsoft/migration/assets/controller/S3Controller.java`

</details>

<details id="CWE-772_Missing_Release_of_Resource_after_Effective_Lifetime">
<summary><b>CWE-772: Missing Release of Resource after Effective Lifetime</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`

</details>

<details id="CWE-775_Missing_Release_of_File_Descriptor_or_Handle_after_Effective_Lifetime">
<summary><b>CWE-775: Missing Release of File Descriptor or Handle after Effective Lifetime</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`

</details>

<details id="CWE-99_Improper_Control_of_Resource_Identifiers_Resource_Injection">
<summary><b>CWE-99: Improper Control of Resource Identifiers ('Resource Injection')</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`

</details>

<details id="CWE-22_Improper_Limitation_of_a_Pathname_to_a_Restricted_Directory_Path_Traversal">
<summary><b>CWE-22: Improper Limitation of a Pathname to a Restricted Directory ('Path Traversal')</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/controller/S3Controller.java`
- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`

</details>

<details id="CWE-259_Use_of_Hard-coded_Password">
<summary><b>CWE-259: Use of Hard-coded Password</b> — affected files</summary>

- `scripts/startapp.sh`
- `web/src/main/resources/application.properties`

</details>

<details id="CWE-798_Use_of_Hard-coded_Credentials">
<summary><b>CWE-798: Use of Hard-coded Credentials</b> — affected files</summary>

- `scripts/startapp.sh`
- `web/src/main/resources/application.properties`

</details>

<details id="CWE-36_Absolute_Path_Traversal">
<summary><b>CWE-36: Absolute Path Traversal</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/controller/S3Controller.java`
- `web/src/main/java/com/microsoft/migration/assets/service/LocalFileStorageService.java`

</details>

<details id="CWE-477_Use_of_Obsolete_Function">
<summary><b>CWE-477: Use of Obsolete Function</b> — affected files</summary>

- `web/src/main/java/com/microsoft/migration/assets/config/WebMvcConfig.java`

</details>

---

## Codebase Insights

> **Note:** These documents are generated by AI and may contain inaccuracies or incomplete information. Please review carefully.

1. **[Architecture Diagram](facts/architecture-diagram.md)** — Understand the big picture: system layers and component relationships
2. **[Dependency Map](facts/dependency-map.md)** — Know what the project depends on and where the risks are
3. **[API & Service Contracts](facts/api-service-contracts.md)** — See how services communicate and what contracts they expose
4. **[Data Architecture](facts/data-architecture.md)** — Explore data models, storage, and data flow patterns
5. **[Configuration Inventory](facts/configuration-inventory.md)** — Review how the application is configured across environments
6. **[Business Workflows](facts/business-workflows.md)** — Trace end-to-end business processes and domain logic

[Share feedback](https://aka.ms/ghcp-appmod/feedback)
