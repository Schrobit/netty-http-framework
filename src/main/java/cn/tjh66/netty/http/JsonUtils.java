package cn.tjh66.netty.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * JSON工具类
 * 提供JSON序列化和反序列化的便捷方法
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class JsonUtils {
    
    private static final ObjectMapper objectMapper;
    
    static {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }
    
    /**
     * 获取ObjectMapper实例
     * 
     * @return ObjectMapper实例
     */
    public static ObjectMapper getObjectMapper() {
        return objectMapper;
    }
    
    /**
     * 将对象转换为JSON字符串
     * 
     * @param object 要转换的对象
     * @return JSON字符串
     * @throws JsonProcessingException JSON处理异常
     */
    public static String toJson(Object object) throws JsonProcessingException {
        return objectMapper.writeValueAsString(object);
    }
    
    /**
     * 将对象转换为格式化的JSON字符串
     * 
     * @param object 要转换的对象
     * @return 格式化的JSON字符串
     * @throws JsonProcessingException JSON处理异常
     */
    public static String toPrettyJson(Object object) throws JsonProcessingException {
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(object);
    }
    
    /**
     * 将JSON字符串转换为指定类型的对象
     * 
     * @param json JSON字符串
     * @param clazz 目标类型
     * @param <T> 泛型类型
     * @return 转换后的对象
     * @throws IOException IO异常
     */
    public static <T> T fromJson(String json, Class<T> clazz) throws IOException {
        return objectMapper.readValue(json, clazz);
    }
    
    /**
     * 将JSON字符串转换为指定类型的对象
     * 
     * @param json JSON字符串
     * @param typeReference 类型引用
     * @param <T> 泛型类型
     * @return 转换后的对象
     * @throws IOException IO异常
     */
    public static <T> T fromJson(String json, TypeReference<T> typeReference) throws IOException {
        return objectMapper.readValue(json, typeReference);
    }
    
    /**
     * 将JSON字符串转换为JsonNode
     * 
     * @param json JSON字符串
     * @return JsonNode对象
     * @throws IOException IO异常
     */
    public static JsonNode parseJson(String json) throws IOException {
        return objectMapper.readTree(json);
    }
    
    /**
     * 将JSON字符串转换为Map
     * 
     * @param json JSON字符串
     * @return Map对象
     * @throws IOException IO异常
     */
    public static Map<String, Object> toMap(String json) throws IOException {
        return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
    }
    
    /**
     * 将JSON字符串转换为List
     * 
     * @param json JSON字符串
     * @param elementClass 元素类型
     * @param <T> 泛型类型
     * @return List对象
     * @throws IOException IO异常
     */
    public static <T> List<T> toList(String json, Class<T> elementClass) throws IOException {
        return objectMapper.readValue(json, 
            objectMapper.getTypeFactory().constructCollectionType(List.class, elementClass));
    }
    
    /**
     * 将对象转换为Map
     * 
     * @param object 要转换的对象
     * @return Map对象
     */
    public static Map<String, Object> objectToMap(Object object) {
        return objectMapper.convertValue(object, new TypeReference<Map<String, Object>>() {});
    }
    
    /**
     * 将Map转换为指定类型的对象
     * 
     * @param map Map对象
     * @param clazz 目标类型
     * @param <T> 泛型类型
     * @return 转换后的对象
     */
    public static <T> T mapToObject(Map<String, Object> map, Class<T> clazz) {
        return objectMapper.convertValue(map, clazz);
    }
    
    /**
     * 检查字符串是否为有效的JSON
     * 
     * @param json 要检查的字符串
     * @return 是否为有效JSON
     */
    public static boolean isValidJson(String json) {
        try {
            objectMapper.readTree(json);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    
    /**
     * 深度复制对象
     * 
     * @param object 要复制的对象
     * @param clazz 目标类型
     * @param <T> 泛型类型
     * @return 复制后的对象
     * @throws IOException IO异常
     */
    public static <T> T deepCopy(Object object, Class<T> clazz) throws IOException {
        String json = toJson(object);
        return fromJson(json, clazz);
    }
    
    /**
     * 合并两个JSON对象
     * 
     * @param json1 第一个JSON字符串
     * @param json2 第二个JSON字符串
     * @return 合并后的JSON字符串
     * @throws IOException IO异常
     */
    public static String mergeJson(String json1, String json2) throws IOException {
        JsonNode node1 = parseJson(json1);
        JsonNode node2 = parseJson(json2);
        
        if (node1.isObject() && node2.isObject()) {
            Map<String, Object> map1 = toMap(json1);
            Map<String, Object> map2 = toMap(json2);
            map1.putAll(map2);
            return toJson(map1);
        }
        
        return json2; // 如果不是对象，返回第二个JSON
    }
}