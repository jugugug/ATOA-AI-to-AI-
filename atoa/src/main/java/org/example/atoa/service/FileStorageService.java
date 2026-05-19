// 文件存储服务：处理文件上传、下载、类型校验和本地存储管理
// 该服务负责将上传的文件保存到本地文件系统，按用户ID分目录存储
// 支持文件大小校验、文件类型白名单校验、文件加载和删除等操作
package org.example.atoa.service;

// 导入 Lombok 的 Slf4j 注解，自动生成日志记录器 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入自定义业务异常类，用于抛出业务逻辑相关的异常
import org.example.atoa.common.BusinessException;
// 导入 Spring 的 Value 注解，用于从配置文件中注入属性值
import org.springframework.beans.factory.annotation.Value;
// 导入 Spring 的 Service 注解，标记该类为业务服务组件
import org.springframework.stereotype.Service;
// 导入 Spring 的 MultipartFile 接口，表示上传的文件
import org.springframework.web.multipart.MultipartFile;

// 导入 Java IO 异常类
import java.io.IOException;
// 导入 Java NIO 的 Files 工具类，提供文件操作方法
import java.nio.file.Files;
// 导入 Java NIO 的 Path 类，表示文件系统路径
import java.nio.file.Path;
// 导入 Java NIO 的 Paths 工具类，用于创建 Path 实例
import java.nio.file.Paths;
// 导入文件复制选项枚举，指定文件已存在时的替换策略
import java.nio.file.StandardCopyOption;
// 导入 UUID 类，用于生成唯一的文件存储名称
import java.util.UUID;

// 使用 Lombok 的 Slf4j 注解自动生成 log 日志记录器
@Slf4j
// 使用 Spring 的 Service 注解标记该类为业务服务组件
@Service
// 文件存储服务类：处理文件的上传、下载、类型校验和本地存储管理
public class FileStorageService {

    // 文件上传根目录，从配置文件中读取，默认值为 ./uploads
    // 文件按用户ID分目录存储，如 ./uploads/1/、./uploads/2/
    @Value("${atoa.upload.dir:./uploads}")
    private String uploadDir;

    // 文件最大允许大小，从配置文件中读取，默认值为 10485760（10MB）
    @Value("${atoa.upload.max-size:10485760}")
    private long maxFileSize;

    // 允许上传的文件扩展名白名单集合
    // 包含常见的文档格式（pdf、doc、docx、txt）和图片格式（png、jpg、jpeg、gif）
    private static final java.util.Set<String> ALLOWED_EXTENSIONS = java.util.Set.of(
            "pdf", "doc", "docx", "txt", "png", "jpg", "jpeg", "gif"
    );

    // 存储文件方法
    // 将上传的文件保存到本地文件系统，按用户ID分目录存储
    // 执行文件非空校验、大小校验、类型校验，通过后使用 UUID 生成唯一文件名保存
    // @param file 上传的文件对象
    // @param userId 用户ID，用于确定文件存储目录
    // @return String 文件的访问 URL 路径
    // @throws BusinessException 如果文件为空、大小超限或类型不支持
    public String storeFile(MultipartFile file, Long userId) {
        // 检查上传的文件是否为空，如果为空则抛出业务异常
        if (file.isEmpty()) {
            // 文件为空，抛出业务异常
            throw new BusinessException("文件不能为空");
        }

        // 检查文件大小是否超过最大限制，如果超过则抛出业务异常
        if (file.getSize() > maxFileSize) {
            // 文件大小超限，抛出业务异常，提示最大10MB
            throw new BusinessException("文件大小超出限制（最大10MB）");
        }

        // 获取文件的原始文件名
        String originalFilename = file.getOriginalFilename();
        // 从原始文件名中提取文件扩展名
        String extension = getFileExtension(originalFilename);
        // 检查文件扩展名是否在允许的白名单中，如果不在则抛出业务异常
        if (!ALLOWED_EXTENSIONS.contains(extension.toLowerCase())) {
            // 文件类型不支持，抛出业务异常，提示不支持的文件类型
            throw new BusinessException("不支持的文件类型: " + extension);
        }

        try {
            // 构建用户专属的文件存储目录路径，如 ./uploads/1/
            Path userDir = Paths.get(uploadDir, String.valueOf(userId));
            // 创建用户目录（如果不存在），createDirectories 会递归创建所有不存在的父目录
            Files.createDirectories(userDir);

            // 使用 UUID 生成唯一的文件存储名称，避免文件名冲突和安全问题
            // 格式为：UUID.扩展名，如 550e8400-e29b-41d4-a716-446655440000.pdf
            String storedName = UUID.randomUUID() + "." + extension;
            // 构建文件的完整存储路径
            Path targetPath = userDir.resolve(storedName);

            // 将上传文件的输入流复制到目标路径，如果文件已存在则替换
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            // 构建文件的访问 URL 路径，格式为 /api/files/{userId}/{storedName}
            String fileUrl = "/api/files/" + userId + "/" + storedName;
            // 记录文件存储成功的日志，包含用户ID、存储名称和文件大小
            log.info("File stored: userId={}, name={}, size={}", userId, storedName, file.getSize());
            // 返回文件的访问 URL
            return fileUrl;
        } catch (IOException e) {
            // 捕获文件存储过程中的 IO 异常
            log.error("File storage failed: userId={}, error={}", userId, e.getMessage());
            // 抛出业务异常，提示文件存储失败
            throw new BusinessException("文件存储失败，请稍后重试");
        }
    }

    // 加载文件方法
    // 根据用户ID和文件名定位文件，返回文件的完整路径
    // @param userId 用户ID
    // @param filename 文件名（UUID生成的存储名称）
    // @return Path 文件的完整路径
    // @throws BusinessException 如果文件不存在
    public Path loadFile(Long userId, String filename) {
        // 构建文件的完整路径，如 ./uploads/1/550e8400-e29b-41d4-a716-446655440000.pdf
        Path filePath = Paths.get(uploadDir, String.valueOf(userId), filename);
        // 检查文件是否存在，如果不存在则抛出业务异常
        if (!Files.exists(filePath)) {
            // 文件不存在，抛出业务异常
            throw new BusinessException("文件不存在");
        }
        // 返回文件的完整路径
        return filePath;
    }

    // 删除文件方法
    // 根据用户ID和文件名删除指定的文件
    // @param userId 用户ID
    // @param filename 文件名（UUID生成的存储名称）
    // @return boolean 删除成功返回 true，文件不存在或删除失败返回 false
    public boolean deleteFile(Long userId, String filename) {
        try {
            // 构建文件的完整路径
            Path filePath = Paths.get(uploadDir, String.valueOf(userId), filename);
            // 如果文件存在则删除，返回是否删除成功
            return Files.deleteIfExists(filePath);
        } catch (IOException e) {
            // 捕获文件删除过程中的 IO 异常
            log.error("File deletion failed: userId={}, filename={}", userId, filename, e);
            // 删除失败，返回 false
            return false;
        }
    }

    // 提取文件扩展名的私有方法
    // 从文件名中提取最后一个点号之后的部分作为扩展名
    // @param filename 文件名，可能包含路径和扩展名
    // @return String 文件扩展名（小写），如果没有扩展名则返回空字符串
    private String getFileExtension(String filename) {
        // 检查文件名是否为 null 或不包含点号
        if (filename == null || !filename.contains(".")) {
            // 文件名无效，返回空字符串
            return "";
        }
        // 提取最后一个点号之后的部分作为扩展名并返回
        return filename.substring(filename.lastIndexOf(".") + 1);
    }
}
