// 系统状态控制器：提供系统健康检查和就绪探针端点，支持 Kubernetes 健康检查
package org.example.atoa.config;

// 导入 Lombok 的 RequiredArgsConstructor 注解
import lombok.RequiredArgsConstructor;
// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;
// 导入统一响应封装类
import org.example.atoa.common.Result;
// 导入 Spring 的 ResponseEntity，用于构建包含状态码的 HTTP 响应
import org.springframework.http.ResponseEntity;
// 导入 GET 请求映射注解
import org.springframework.web.bind.annotation.GetMapping;
// 导入请求路径前缀注解
import org.springframework.web.bind.annotation.RequestMapping;
// 导入 REST 控制器注解
import org.springframework.web.bind.annotation.RestController;

// 导入 HashMap 用于存储状态信息
import java.util.HashMap;
// 导入 Map 接口
import java.util.Map;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 标记为 REST 控制器，返回值自动序列化为 JSON
@RestController
// 设置该控制器的基础路径为 /system
@RequestMapping("/system")
// 自动生成包含 dbChecker 字段的构造函数
@RequiredArgsConstructor
public class SystemStatusController {

    // 注入数据库连接检查器，用于获取数据库可用状态
    private final DatabaseConnectionChecker dbChecker;

    // 健康检查端点：返回系统整体健康状态
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        // 创建状态信息 Map
        Map<String, Object> status = new HashMap<>();
        // 查询数据库当前是否可用
        boolean dbAvailable = dbChecker.isDatabaseAvailable();

        // 根据数据库可用性设置整体状态：可用为 UP，不可用为 DEGRADED（降级）
        status.put("status", dbAvailable ? "UP" : "DEGRADED");
        // 设置数据库连接状态描述
        status.put("database", dbAvailable ? "connected" : "disconnected");
        // 记录当前时间戳，便于判断状态的新鲜度
        status.put("timestamp", java.time.LocalDateTime.now());

        // 返回成功响应，包含状态信息
        return Result.success(status);
    }

    // 就绪探针端点：判断服务是否已准备好接收流量，数据库不可用时返回 503
    @GetMapping("/ready")
    public ResponseEntity<Result<Map<String, Object>>> readiness() {
        // 创建状态信息 Map
        Map<String, Object> status = new HashMap<>();
        // 查询数据库当前是否可用
        boolean dbAvailable = dbChecker.isDatabaseAvailable();

        // 设置数据库就绪状态
        status.put("database", dbAvailable ? "ready" : "not_ready");

        // 数据库可用时返回 200 OK
        if (dbAvailable) {
            // 返回 HTTP 200 和成功状态
            return ResponseEntity.ok(Result.success(status));
        } else {
            // 数据库不可用时添加提示信息
            status.put("message", "数据库暂不可用，部分功能受限");
            // 创建 503 错误响应
            Result<Map<String, Object>> result = Result.error(503, "服务降级中");
            // 将状态信息附加到响应中
            result.setData(status);
            // 返回 HTTP 503 和降级状态
            return ResponseEntity.status(503).body(result);
        }
    }
}
