// 全局异常处理器：统一捕获和处理所有控制器层抛出的异常，转换为标准化的 Result 响应格式
package org.example.atoa.common;

// 导入 JSR-303 约束违反异常，用于处理路径参数和请求参数的校验错误
import jakarta.validation.ConstraintViolationException;
// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;
// 导入 Spring 数据访问异常基类，捕获所有数据库相关异常
import org.springframework.dao.DataAccessException;
// 导入数据完整性违反异常，如唯一约束冲突、外键约束等
import org.springframework.dao.DataIntegrityViolationException;
// 导入查询超时异常，数据库查询执行时间超过阈值时抛出
import org.springframework.dao.QueryTimeoutException;
// 导入临时数据访问资源异常，表示数据库暂时不可用（如连接池耗尽）
import org.springframework.dao.TransientDataAccessResourceException;
// 导入 HTTP 状态码枚举，用于设置响应的状态码
import org.springframework.http.HttpStatus;
// 导入 Spring Security 访问拒绝异常，已认证但无权限时抛出
import org.springframework.security.access.AccessDeniedException;
// 导入 Spring Security 错误凭证异常，用户名或密码错误时抛出
import org.springframework.security.authentication.BadCredentialsException;
// 导入字段错误类，包含校验失败的字段名和默认错误消息
import org.springframework.validation.FieldError;
// 导入方法参数校验异常，@Valid 注解校验失败时抛出
import org.springframework.web.bind.MethodArgumentNotValidException;
// 导入异常处理器注解，标记方法为特定异常的处理方法
import org.springframework.web.bind.annotation.ExceptionHandler;
// 导入响应状态注解，设置 HTTP 响应状态码
import org.springframework.web.bind.annotation.ResponseStatus;
// 导入 REST 控制器增强注解，使异常处理方法的返回值自动序列化为 JSON
import org.springframework.web.bind.annotation.RestControllerAdvice;
// 导入文件上传大小超限异常
import org.springframework.web.multipart.MaxUploadSizeExceededException;
// 导入资源未找到异常，请求路径不存在时抛出
import org.springframework.web.servlet.resource.NoResourceFoundException;

// 导入 SQL 异常，用于提取底层数据库错误信息
import java.sql.SQLException;
// 导入流收集器，用于将校验错误消息拼接为字符串
import java.util.stream.Collectors;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 标记为 REST 控制器增强，自动捕获所有 @RestController 抛出的异常
@RestControllerAdvice
// 全局异常处理器类，将各类异常转换为统一的 Result 响应格式
public class GlobalExceptionHandler {

    // 处理业务异常，返回 400 状态码和业务错误消息
    @ExceptionHandler(BusinessException.class)
    // 设置 HTTP 响应状态码为 400（错误请求）
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleBusinessException(BusinessException e) {
        // 记录业务异常的警告日志，包含错误码和消息
        log.warn("Business exception [{}]: {}", e.getCode(), e.getMessage());
        // 返回包含业务错误码和消息的 Result 响应
        return Result.error(e.getCode(), e.getMessage());
    }

    // 处理请求体参数校验异常（@Valid 注解触发），返回 400 和所有字段校验错误消息
    @ExceptionHandler(MethodArgumentNotValidException.class)
    // 设置 HTTP 响应状态码为 400
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleValidationException(MethodArgumentNotValidException e) {
        // 提取所有字段校验错误消息，用逗号拼接为一条字符串
        String message = e.getBindingResult().getFieldErrors().stream()
                // 将每个 FieldError 转换为其默认错误消息
                .map(FieldError::getDefaultMessage)
                // 用逗号和空格拼接所有错误消息
                .collect(Collectors.joining(", "));
        // 记录校验错误的警告日志
        log.warn("Validation error: {}", message);
        // 返回 400 错误请求响应
        return Result.badRequest(message);
    }

    // 处理路径参数和请求参数的约束违反异常（@Validated 注解触发）
    @ExceptionHandler(ConstraintViolationException.class)
    // 设置 HTTP 响应状态码为 400
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleConstraintViolationException(ConstraintViolationException e) {
        // 记录约束违反的警告日志
        log.warn("Constraint violation: {}", e.getMessage());
        // 返回 400 错误请求响应
        return Result.badRequest(e.getMessage());
    }

    // 处理 Spring Security 错误凭证异常（用户名或密码错误）
    @ExceptionHandler(BadCredentialsException.class)
    // 设置 HTTP 响应状态码为 401（未授权）
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<?> handleBadCredentialsException(BadCredentialsException e) {
        // 返回 401 未授权响应，不暴露具体的安全细节
        return Result.unauthorized("用户名或密码错误");
    }

    // 处理 Spring Security 访问拒绝异常（已认证但无权限）
    @ExceptionHandler(AccessDeniedException.class)
    // 设置 HTTP 响应状态码为 403（禁止访问）
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<?> handleAccessDeniedException(AccessDeniedException e) {
        // 返回 403 禁止访问响应
        return Result.forbidden("无权限访问");
    }

    // 处理数据完整性违反异常（唯一约束冲突、外键约束等），返回 409 冲突状态码
    @ExceptionHandler(DataIntegrityViolationException.class)
    // 设置 HTTP 响应状态码为 409（冲突）
    @ResponseStatus(HttpStatus.CONFLICT)
    public Result<?> handleDataIntegrityViolation(DataIntegrityViolationException e) {
        // 记录数据完整性违反的警告日志，提取最具体的异常原因
        log.warn("Data integrity violation: {}", e.getMostSpecificCause().getMessage());
        // 从原始数据库错误消息中提取用户友好的提示信息
        String msg = extractUserFriendlyDbMessage(e.getMostSpecificCause().getMessage());
        // 返回 409 冲突响应
        return Result.error(409, msg);
    }

    // 处理数据库查询超时异常，返回 504 网关超时状态码
    @ExceptionHandler(QueryTimeoutException.class)
    // 设置 HTTP 响应状态码为 504（网关超时）
    @ResponseStatus(HttpStatus.GATEWAY_TIMEOUT)
    public Result<?> handleQueryTimeout(QueryTimeoutException e) {
        // 记录查询超时的错误日志，包含完整堆栈信息以便排查
        log.error("Database query timeout", e);
        // 返回 504 超时响应
        return Result.error(504, "数据库查询超时，请稍后重试");
    }

    // 处理临时数据访问资源异常（数据库连接池耗尽等），返回 503 服务不可用状态码
    @ExceptionHandler(TransientDataAccessResourceException.class)
    // 设置 HTTP 响应状态码为 503（服务不可用）
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Result<?> handleTransientDataAccess(TransientDataAccessResourceException e) {
        // 记录临时数据访问错误的错误日志
        log.error("Transient database access error", e);
        // 返回 503 服务不可用响应
        return Result.error(503, "数据库暂时不可用，请稍后重试");
    }

    // 处理通用数据访问异常（数据库连接失败等），返回 503 服务不可用状态码
    @ExceptionHandler(DataAccessException.class)
    // 设置 HTTP 响应状态码为 503
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Result<?> handleDataAccessException(DataAccessException e) {
        // 记录数据访问错误的错误日志，包含异常消息和堆栈
        log.error("Database access error: {}", e.getMessage(), e);
        // 返回 503 服务不可用响应
        return Result.error(503, "数据服务暂不可用，请稍后重试");
    }

    // 处理文件上传大小超限异常，返回 413 请求体过大状态码
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    // 设置 HTTP 响应状态码为 413（请求体过大）
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public Result<?> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        // 返回 413 文件过大响应
        return Result.error(413, "文件大小超出限制");
    }

    // 处理资源未找到异常（请求路径不存在），返回 404 状态码
    @ExceptionHandler(NoResourceFoundException.class)
    // 设置 HTTP 响应状态码为 404
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<?> handleNoResourceFound(NoResourceFoundException e) {
        // 返回 404 资源不存在响应
        return Result.notFound("请求的资源不存在");
    }

    // 兜底异常处理器，捕获所有未被上述方法处理的异常，返回 500 状态码
    @ExceptionHandler(Exception.class)
    // 设置 HTTP 响应状态码为 500（服务器内部错误）
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<?> handleException(Exception e) {
        // 记录未预期异常的错误日志，包含异常类名、消息和完整堆栈
        log.error("Unexpected error: {} - {}", e.getClass().getSimpleName(), e.getMessage(), e);
        // 返回 500 通用错误响应，不暴露内部实现细节
        return Result.error("服务器内部错误，请稍后重试");
    }

    // 从原始数据库错误消息中提取用户友好的提示信息，避免暴露数据库结构细节
    private String extractUserFriendlyDbMessage(String rawMessage) {
        // 原始消息为空时返回默认提示
        if (rawMessage == null) return "数据操作冲突";
        // 检测唯一约束冲突（重复键）
        if (rawMessage.contains("Duplicate entry") || rawMessage.contains("duplicate key")) {
            // 返回用户友好的唯一约束冲突提示
            return "数据已存在，请检查后重试";
        }
        // 检测外键约束冲突
        if (rawMessage.contains("foreign key") || rawMessage.contains("FOREIGN KEY")) {
            // 返回用户友好的外键约束冲突提示
            return "关联数据不存在，请检查后重试";
        }
        // 检测字段长度超限
        if (rawMessage.contains("Data too long")) {
            // 返回用户友好的字段长度超限提示
            return "输入数据过长，请缩减后重试";
        }
        // 检测非空约束违反
        if (rawMessage.contains("cannot be null") || rawMessage.contains("NULL")) {
            // 返回用户友好的非空约束提示
            return "必填字段不能为空";
        }
        // 其他未识别的数据库错误，返回通用提示
        return "数据操作失败，请稍后重试";
    }
}
