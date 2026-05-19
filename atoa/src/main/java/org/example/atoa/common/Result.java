// 统一响应封装类：封装所有 API 接口的返回格式，包含状态码、消息和数据
package org.example.atoa.common;

// 导入 Jackson 注解，序列化时忽略 null 值字段，减少响应体积
import com.fasterxml.jackson.annotation.JsonInclude;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 序列化时忽略值为 null 的字段，使响应 JSON 更简洁
@JsonInclude(JsonInclude.Include.NON_NULL)
// 统一响应封装类，泛型 T 允许 data 字段承载任意类型的数据
public class Result<T> {

    // HTTP 状态码或自定义业务状态码（如 200、400、401、403、404、500）
    private int code;
    // 响应消息，用于描述请求处理结果（如 "success"、"用户名或密码错误"）
    private String message;
    // 响应数据，泛型类型，承载具体的业务数据（如用户信息、列表数据等）
    private T data;

    // 私有构造函数，强制通过静态工厂方法创建实例，确保响应对象的一致性
    private Result() {}

    // 成功响应工厂方法（带数据），状态码 200
    public static <T> Result<T> success(T data) {
        // 创建新的 Result 实例
        Result<T> result = new Result<>();
        // 设置状态码为 200（HTTP OK）
        result.setCode(200);
        // 设置消息为 "success"
        result.setMessage("success");
        // 设置响应数据
        result.setData(data);
        // 返回构建好的成功响应
        return result;
    }

    // 成功响应工厂方法（无数据），常用于删除、更新等不需要返回数据的操作
    public static <T> Result<T> success() {
        // 委托给带数据的 success 方法，data 传 null
        return success(null);
    }

    // 错误响应工厂方法（自定义状态码和消息）
    public static <T> Result<T> error(int code, String message) {
        // 创建新的 Result 实例
        Result<T> result = new Result<>();
        // 设置自定义错误状态码
        result.setCode(code);
        // 设置错误消息
        result.setMessage(message);
        // data 默认为 null，由于 JsonInclude 注解不会序列化到 JSON 中
        return result;
    }

    // 错误响应工厂方法（默认状态码 500），用于服务器内部错误
    public static <T> Result<T> error(String message) {
        // 委托给带状态码的 error 方法，默认使用 500
        return error(500, message);
    }

    // 未认证响应工厂方法，状态码 401，用于未登录或 Token 过期场景
    public static <T> Result<T> unauthorized(String message) {
        // 委托给 error 方法，使用 401 状态码
        return error(401, message);
    }

    // 禁止访问响应工厂方法，状态码 403，用于已认证但无权限的场景
    public static <T> Result<T> forbidden(String message) {
        // 委托给 error 方法，使用 403 状态码
        return error(403, message);
    }

    // 错误请求响应工厂方法，状态码 400，用于参数校验失败等场景
    public static <T> Result<T> badRequest(String message) {
        // 委托给 error 方法，使用 400 状态码
        return error(400, message);
    }

    // 资源不存在响应工厂方法，状态码 404，用于查询不到数据的场景
    public static <T> Result<T> notFound(String message) {
        // 委托给 error 方法，使用 404 状态码
        return error(404, message);
    }
}
