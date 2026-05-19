// 文件控制器：提供文件上传和下载的 REST API 端点
// 该控制器负责处理文件的上传和下载请求
// 上传时将文件保存到本地文件系统，下载时从本地文件系统读取并返回文件流
package org.example.atoa.controller;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入统一响应封装类 Result，用于包装所有 API 的返回结果
import org.example.atoa.common.Result;
// 导入文件存储服务，处理文件的上传、下载和存储管理
import org.example.atoa.service.FileStorageService;
// 导入 Spring 的 Resource 接口，表示文件系统资源
import org.springframework.core.io.Resource;
// 导入 Spring 的 UrlResource 类，通过 URL 访问文件系统资源
import org.springframework.core.io.UrlResource;
// 导入 HTTP 响应头常量类，用于设置 Content-Disposition 等响应头
import org.springframework.http.HttpHeaders;
// 导入 HTTP 媒体类型类，用于设置响应的 Content-Type
import org.springframework.http.MediaType;
// 导入 Spring 的 ResponseEntity 类，用于构建包含状态码、响应头和响应体的 HTTP 响应
import org.springframework.http.ResponseEntity;
// 导入 Spring Security 的 Authentication 接口，表示当前认证用户的信息
import org.springframework.security.core.Authentication;
// 导入 Spring Web 的注解，包括 RequestMapping、GetMapping、PostMapping 等
import org.springframework.web.bind.annotation.*;
// 导入 Spring 的 MultipartFile 接口，表示上传的文件
import org.springframework.web.multipart.MultipartFile;

// 导入 Java NIO 的 Files 工具类，用于文件操作（如探测文件类型）
import java.nio.file.Files;
// 导入 Java NIO 的 Path 类，表示文件系统路径
import java.nio.file.Path;
// 导入 Map 集合类，用于构建上传接口的返回数据
import java.util.Map;

// 使用 RestController 注解标记该类为 REST 控制器
@RestController
// 使用 RequestMapping 注解定义该控制器的基础路径为 /files
@RequestMapping("/files")
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 文件控制器类：处理文件上传和下载的 HTTP 请求
public class FileController {

    // 文件存储服务实例，通过构造函数注入，处理文件的存储和加载
    private final FileStorageService fileStorageService;

    // 文件上传接口
    // 接收上传的文件，保存到本地文件系统，返回文件的访问 URL 和原始文件名
    // @param authentication Spring Security 自动注入的当前认证用户信息，用于确定文件存储目录
    // @param file 上传的文件，通过 multipart/form-data 方式提交
    // @return Result<Map<String, String>> 统一响应，包含文件的 URL 和原始文件名
    @PostMapping("/upload")
    public Result<Map<String, String>> uploadFile(
            Authentication authentication,
            @RequestParam("file") MultipartFile file) {
        // 从 Authentication 对象中获取用户ID，用于按用户分目录存储文件
        Long userId = (Long) authentication.getPrincipal();
        // 调用文件存储服务保存文件，返回文件的访问 URL
        String fileUrl = fileStorageService.storeFile(file, userId);
        // 返回统一响应，包含文件的 URL 和原始文件名
        return Result.success(Map.of("url", fileUrl, "filename", file.getOriginalFilename()));
    }

    // 文件下载接口
    // 根据用户ID和文件名从本地文件系统读取文件，以流的方式返回给客户端
    // @param userId 文件所属用户的ID，作为路径变量
    // @param filename 文件名，作为路径变量
    // @return ResponseEntity<Resource> 包含文件资源的 HTTP 响应，支持 Content-Type 和 Content-Disposition
    @GetMapping("/{userId}/{filename}")
    public ResponseEntity<Resource> downloadFile(
            @PathVariable Long userId,
            @PathVariable String filename) {
        try {
            // 调用文件存储服务加载文件路径，根据用户ID和文件名定位文件
            Path filePath = fileStorageService.loadFile(userId, filename);
            // 使用 UrlResource 将文件路径转换为可访问的资源对象
            Resource resource = new UrlResource(filePath.toUri());

            // 检查资源是否存在且可读，如果不存在或不可读则返回 404
            if (!resource.exists() || !resource.isReadable()) {
                // 文件不存在或不可读，返回 HTTP 404 Not Found 响应
                return ResponseEntity.notFound().build();
            }

            // 使用 Files.probeContentType 探测文件的 MIME 类型
            String contentType = Files.probeContentType(filePath);
            // 如果无法探测到文件类型，则使用默认的二进制流类型
            if (contentType == null) {
                // 设置默认的 Content-Type 为 application/octet-stream（通用二进制流）
                contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }

            // 构建并返回 HTTP 200 OK 响应，包含文件资源
            return ResponseEntity.ok()
                    // 设置响应的 Content-Type 为探测到的文件类型
                    .contentType(MediaType.parseMediaType(contentType))
                    // 设置 Content-Disposition 响应头，指示浏览器以附件方式下载文件
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + resource.getFilename() + "\"")
                    // 设置响应体为文件资源
                    .body(resource);
        } catch (Exception e) {
            // 捕获文件读取过程中的异常，返回 HTTP 404 Not Found 响应
            return ResponseEntity.notFound().build();
        }
    }
}
