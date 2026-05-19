// 业务异常类：封装业务逻辑中可预见的异常，携带错误码和错误消息供全局异常处理器使用
package org.example.atoa.common;

// 业务异常类，继承 RuntimeException（非受检异常），用于在业务逻辑中主动抛出可预见的错误
public class BusinessException extends RuntimeException {

    // 错误码，对应 HTTP 状态码或自定义业务错误码
    private final int code;

    // 仅提供错误消息的构造函数，默认错误码为 400（错误请求）
    public BusinessException(String message) {
        // 调用父类 RuntimeException 的构造函数设置异常消息
        super(message);
        // 默认设置错误码为 400
        this.code = 400;
    }

    // 提供错误码和错误消息的构造函数，支持自定义错误码
    public BusinessException(int code, String message) {
        // 调用父类 RuntimeException 的构造函数设置异常消息
        super(message);
        // 设置自定义错误码
        this.code = code;
    }

    // 获取错误码，供全局异常处理器读取并返回给前端
    public int getCode() {
        return code;
    }
}
