package cn.tjh66.netty.http;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.*;
import io.netty.util.CharsetUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * HTTP响应封装类
 * 提供便捷的方法来构建和发送HTTP响应
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class HttpResponse {
    private final ChannelHandlerContext ctx;
    private final ObjectMapper objectMapper;
    private HttpResponseStatus status;
    private final Map<String, String> headers;
    private String content;
    private byte[] binaryContent;
    private boolean sent;
    
    /**
     * 构造HTTP响应对象
     * 
     * @param ctx Netty通道上下文
     */
    public HttpResponse(ChannelHandlerContext ctx) {
        this.ctx = ctx;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.status = HttpResponseStatus.OK;
        this.headers = new HashMap<>();
        this.sent = false;
        
        // 设置默认头部
        setHeader("Server", "Netty-HTTP-Framework/1.0");
        setHeader("Content-Type", "application/json; charset=UTF-8");
    }
    
    /**
     * 设置响应状态码
     * 
     * @param status HTTP状态码
     * @return 当前响应对象
     */
    public HttpResponse status(HttpResponseStatus status) {
        this.status = status;
        return this;
    }
    
    /**
     * 设置响应状态码
     * 
     * @param statusCode 状态码数值
     * @return 当前响应对象
     */
    public HttpResponse status(int statusCode) {
        this.status = HttpResponseStatus.valueOf(statusCode);
        return this;
    }
    
    /**
     * 设置响应头
     * 
     * @param name 头部名称
     * @param value 头部值
     * @return 当前响应对象
     */
    public HttpResponse setHeader(String name, String value) {
        headers.put(name, value);
        return this;
    }
    
    /**
     * 设置Content-Type
     * 
     * @param contentType Content-Type值
     * @return 当前响应对象
     */
    public HttpResponse contentType(String contentType) {
        return setHeader("Content-Type", contentType);
    }
    
    /**
     * 发送JSON响应
     * 
     * @param object 要序列化的对象
     * @return 当前响应对象
     */
    public HttpResponse json(Object object) {
        try {
            this.content = objectMapper.writeValueAsString(object);
            setHeader("Content-Type", "application/json; charset=UTF-8");
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialize object to JSON", e);
        }
        return this;
    }
    
    /**
     * 发送文本响应
     * 
     * @param text 文本内容
     * @return 当前响应对象
     */
    public HttpResponse text(String text) {
        this.content = text;
        setHeader("Content-Type", "text/plain; charset=UTF-8");
        return this;
    }
    
    /**
     * 发送HTML响应
     * 
     * @param html HTML内容
     * @return 当前响应对象
     */
    public HttpResponse html(String html) {
        this.content = html;
        setHeader("Content-Type", "text/html; charset=UTF-8");
        return this;
    }
    
    /**
     * 发送二进制响应
     * 
     * @param data 二进制数据
     * @param contentType Content-Type
     * @return 当前响应对象
     */
    public HttpResponse binary(byte[] data, String contentType) {
        this.binaryContent = data;
        setHeader("Content-Type", contentType);
        return this;
    }
    
    /**
     * 发送重定向响应
     * 
     * @param location 重定向地址
     * @return 当前响应对象
     */
    public HttpResponse redirect(String location) {
        status(HttpResponseStatus.FOUND);
        setHeader("Location", location);
        return this;
    }
    
    /**
     * 发送成功响应
     * 
     * @param data 响应数据
     * @return 当前响应对象
     */
    public HttpResponse ok(Object data) {
        return status(HttpResponseStatus.OK).json(createSuccessResponse(data));
    }
    
    /**
     * 发送创建成功响应
     * 
     * @param data 响应数据
     * @return 当前响应对象
     */
    public HttpResponse created(Object data) {
        return status(HttpResponseStatus.CREATED).json(createSuccessResponse(data));
    }
    
    /**
     * 发送无内容响应
     * 
     * @return 当前响应对象
     */
    public HttpResponse noContent() {
        return status(HttpResponseStatus.NO_CONTENT);
    }
    
    /**
     * 发送错误请求响应
     * 
     * @param message 错误消息
     * @return 当前响应对象
     */
    public HttpResponse badRequest(String message) {
        return status(HttpResponseStatus.BAD_REQUEST).json(createErrorResponse(400, message));
    }
    
    /**
     * 发送未授权响应
     * 
     * @param message 错误消息
     * @return 当前响应对象
     */
    public HttpResponse unauthorized(String message) {
        return status(HttpResponseStatus.UNAUTHORIZED).json(createErrorResponse(401, message));
    }
    
    /**
     * 发送禁止访问响应
     * 
     * @param message 错误消息
     * @return 当前响应对象
     */
    public HttpResponse forbidden(String message) {
        return status(HttpResponseStatus.FORBIDDEN).json(createErrorResponse(403, message));
    }
    
    /**
     * 发送未找到响应
     * 
     * @param message 错误消息
     * @return 当前响应对象
     */
    public HttpResponse notFound(String message) {
        return status(HttpResponseStatus.NOT_FOUND).json(createErrorResponse(404, message));
    }
    
    /**
     * 发送服务器内部错误响应
     * 
     * @param message 错误消息
     * @return 当前响应对象
     */
    public HttpResponse internalServerError(String message) {
        return status(HttpResponseStatus.INTERNAL_SERVER_ERROR).json(createErrorResponse(500, message));
    }
    
    /**
     * 发送响应到客户端
     */
    public void send() {
        if (sent) {
            return;
        }
        
        byte[] responseBytes;
        if (binaryContent != null) {
            responseBytes = binaryContent;
        } else if (content != null) {
            responseBytes = content.getBytes(StandardCharsets.UTF_8);
        } else {
            responseBytes = new byte[0];
        }
        
        FullHttpResponse response = new DefaultFullHttpResponse(
            HttpVersion.HTTP_1_1,
            status,
            Unpooled.wrappedBuffer(responseBytes)
        );
        
        // 设置Content-Length
        response.headers().set(HttpHeaderNames.CONTENT_LENGTH, responseBytes.length);
        
        // 设置自定义头部
        headers.forEach((name, value) -> response.headers().set(name, value));
        
        // 发送响应并关闭连接
        ctx.writeAndFlush(response).addListener(future -> {
            if (!future.isSuccess()) {
                ctx.close();
            }
        });
        
        sent = true;
    }
    
    /**
     * 创建成功响应格式
     * 
     * @param data 响应数据
     * @return 响应对象
     */
    private Map<String, Object> createSuccessResponse(Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("code", status.code());
        response.put("message", "Success");
        response.put("data", data);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
    
    /**
     * 创建错误响应格式
     * 
     * @param code 错误码
     * @param message 错误消息
     * @return 响应对象
     */
    private Map<String, Object> createErrorResponse(int code, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("code", code);
        response.put("message", message);
        response.put("data", null);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
    
    /**
     * 检查响应是否已发送
     * 
     * @return 是否已发送
     */
    public boolean isSent() {
        return sent;
    }
}