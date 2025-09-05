package cn.tjh66.netty.http;

import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.QueryStringDecoder;
import io.netty.handler.codec.http.multipart.HttpPostRequestDecoder;
import io.netty.handler.codec.http.multipart.InterfaceHttpData;
import io.netty.handler.codec.http.multipart.Attribute;
import io.netty.handler.codec.http.multipart.FileUpload;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * HTTP请求封装类
 * 提供便捷的方法来访问请求参数、头部信息、请求体等
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class HttpRequest {
    private final io.netty.handler.codec.http.HttpRequest nettyRequest;
    private final String body;
    private final Map<String, String> headers;
    private final Map<String, List<String>> queryParams;
    private final Map<String, String> pathParams;
    private final Map<String, Object> formData;
    private final List<FileUpload> files;
    private final ObjectMapper objectMapper;
    
    /**
     * 构造HTTP请求对象
     * 
     * @param nettyRequest Netty原始请求对象
     * @param body 请求体内容
     */
    public HttpRequest(io.netty.handler.codec.http.HttpRequest nettyRequest, String body) {
        this.nettyRequest = nettyRequest;
        this.body = body;
        this.headers = new HashMap<>();
        this.queryParams = new HashMap<>();
        this.pathParams = new HashMap<>();
        this.formData = new HashMap<>();
        this.files = new ArrayList<>();
        this.objectMapper = new ObjectMapper();
        
        parseHeaders();
        parseQueryParams();
    }
    
    /**
     * 解析请求头
     */
    private void parseHeaders() {
        nettyRequest.headers().forEach(entry -> 
            headers.put(entry.getKey().toLowerCase(), entry.getValue()));
    }
    
    /**
     * 解析查询参数
     */
    private void parseQueryParams() {
        QueryStringDecoder decoder = new QueryStringDecoder(nettyRequest.uri());
        decoder.parameters().forEach((key, values) -> 
            queryParams.put(key, new ArrayList<>(values)));
    }
    
    /**
     * 获取HTTP方法
     * 
     * @return HTTP方法
     */
    public HttpMethod getMethod() {
        return nettyRequest.method();
    }
    
    /**
     * 获取请求URI
     * 
     * @return 请求URI
     */
    public String getUri() {
        return nettyRequest.uri();
    }
    
    /**
     * 获取请求路径（不包含查询参数）
     * 
     * @return 请求路径
     */
    public String getPath() {
        QueryStringDecoder decoder = new QueryStringDecoder(nettyRequest.uri());
        return decoder.path();
    }
    
    /**
     * 获取请求体
     * 
     * @return 请求体字符串
     */
    public String getBody() {
        return body;
    }
    
    /**
     * 获取请求头值
     * 
     * @param name 头部名称
     * @return 头部值
     */
    public String getHeader(String name) {
        return headers.get(name.toLowerCase());
    }
    
    /**
     * 获取所有请求头
     * 
     * @return 请求头映射
     */
    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }
    
    /**
     * 获取查询参数值
     * 
     * @param name 参数名
     * @return 参数值
     */
    public String getQueryParam(String name) {
        List<String> values = queryParams.get(name);
        return values != null && !values.isEmpty() ? values.get(0) : null;
    }
    
    /**
     * 获取查询参数的所有值
     * 
     * @param name 参数名
     * @return 参数值列表
     */
    public List<String> getQueryParams(String name) {
        return queryParams.getOrDefault(name, Collections.emptyList());
    }
    
    /**
     * 获取所有查询参数
     * 
     * @return 查询参数映射
     */
    public Map<String, List<String>> getAllQueryParams() {
        return Collections.unmodifiableMap(queryParams);
    }
    
    /**
     * 设置路径参数
     * 
     * @param name 参数名
     * @param value 参数值
     */
    public void setPathParam(String name, String value) {
        pathParams.put(name, value);
    }
    
    /**
     * 获取路径参数值
     * 
     * @param name 参数名
     * @return 参数值
     */
    public String getPathParam(String name) {
        return pathParams.get(name);
    }
    
    /**
     * 获取所有路径参数
     * 
     * @return 路径参数映射
     */
    public Map<String, String> getPathParams() {
        return Collections.unmodifiableMap(pathParams);
    }
    
    /**
     * 将请求体解析为JSON对象
     * 
     * @param clazz 目标类型
     * @param <T> 泛型类型
     * @return 解析后的对象
     * @throws IOException 解析异常
     */
    public <T> T getBodyAsJson(Class<T> clazz) throws IOException {
        if (body == null || body.trim().isEmpty()) {
            return null;
        }
        return objectMapper.readValue(body, clazz);
    }
    
    /**
     * 将请求体解析为JsonNode
     * 
     * @return JsonNode对象
     * @throws IOException 解析异常
     */
    public JsonNode getBodyAsJsonNode() throws IOException {
        if (body == null || body.trim().isEmpty()) {
            return null;
        }
        return objectMapper.readTree(body);
    }
    
    /**
     * 获取Content-Type
     * 
     * @return Content-Type值
     */
    public String getContentType() {
        return getHeader("content-type");
    }
    
    /**
     * 判断是否为JSON请求
     * 
     * @return 是否为JSON请求
     */
    public boolean isJsonRequest() {
        String contentType = getContentType();
        return contentType != null && contentType.toLowerCase().contains("application/json");
    }
    
    /**
     * 判断是否为表单请求
     * 
     * @return 是否为表单请求
     */
    public boolean isFormRequest() {
        String contentType = getContentType();
        return contentType != null && 
               (contentType.toLowerCase().contains("application/x-www-form-urlencoded") ||
                contentType.toLowerCase().contains("multipart/form-data"));
    }
    
    /**
     * 获取原始Netty请求对象
     * 
     * @return Netty请求对象
     */
    public io.netty.handler.codec.http.HttpRequest getNettyRequest() {
        return nettyRequest;
    }
}