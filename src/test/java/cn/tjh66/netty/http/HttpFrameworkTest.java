package cn.tjh66.netty.http;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * HTTP框架测试类
 * 测试框架的基本功能
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class HttpFrameworkTest {
    
    private Application app;
    private int testPort = 8081;
    
    @BeforeEach
    void setUp() {
        app = Application.create(testPort);
    }
    
    @AfterEach
    void tearDown() {
        if (app != null) {
            app.shutdown();
        }
    }
    
    @Test
    void testApplicationCreation() {
        assertNotNull(app);
        assertNotNull(app.getServer());
        assertNotNull(app.getRouter());
    }
    
    @Test
    void testRouteRegistration() {
        // 注册路由
        app.get("/test", (request, response) -> {
            response.text("Test").send();
        });
        
        app.post("/users", (request, response) -> {
            response.created("User created").send();
        });
        
        // 验证路由已注册
        Map<io.netty.handler.codec.http.HttpMethod, java.util.List<String>> routes = app.getRouter().getRoutes();
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.GET).contains("/test"));
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.POST).contains("/users"));
    }
    
    @Test
    void testMiddlewareRegistration() {
        // 添加全局中间件
        app.use((request, response) -> {
            response.setHeader("X-Test", "true");
            return true;
        });
        
        // 添加路径特定中间件
        app.use("/api/*", (request, response) -> {
            response.setHeader("X-API", "true");
            return true;
        });
        
        // 这里我们只能测试中间件是否成功注册，实际效果需要集成测试
        assertDoesNotThrow(() -> {
            app.get("/test", (request, response) -> {
                response.text("OK").send();
            });
        });
    }
    
    @Test
    void testRestResourceRegistration() {
        Application.RestController controller = new Application.RestController() {
            @Override
            public void index(HttpRequest request, HttpResponse response) {
                response.ok("All resources").send();
            }
            
            @Override
            public void show(HttpRequest request, HttpResponse response) {
                String id = request.getPathParam("id");
                response.ok("Resource: " + id).send();
            }
        };
        
        assertDoesNotThrow(() -> {
            app.resource("/api/resources", controller);
        });
        
        // 验证REST路由已注册
        Map<io.netty.handler.codec.http.HttpMethod, java.util.List<String>> routes = app.getRouter().getRoutes();
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.GET).contains("/api/resources"));
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.GET).contains("/api/resources/{id}"));
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.POST).contains("/api/resources"));
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.PUT).contains("/api/resources/{id}"));
        assertTrue(routes.get(io.netty.handler.codec.http.HttpMethod.DELETE).contains("/api/resources/{id}"));
    }
    
    @Test
    void testServerConfiguration() {
        HttpServer.ServerConfig config = new HttpServer.ServerConfig()
            .workerThreads(4)
            .maxContentLength(1024 * 1024)
            .enableCors(false)
            .idleTimeoutSeconds(60);
        
        assertEquals(4, config.getWorkerThreads());
        assertEquals(1024 * 1024, config.getMaxContentLength());
        assertFalse(config.isEnableCors());
        assertEquals(60, config.getIdleTimeoutSeconds());
    }
    
    @Test
    void testJsonUtils() throws Exception {
        // 测试对象转JSON
        Map<String, Object> data = new HashMap<>();
        data.put("name", "Test");
        data.put("value", 123);
        
        String json = JsonUtils.toJson(data);
        assertNotNull(json);
        assertTrue(json.contains("Test"));
        assertTrue(json.contains("123"));
        
        // 测试JSON转对象
        Map<String, Object> parsed = JsonUtils.toMap(json);
        assertEquals("Test", parsed.get("name"));
        assertEquals(123, parsed.get("value"));
        
        // 测试JSON有效性
        assertTrue(JsonUtils.isValidJson(json));
        assertFalse(JsonUtils.isValidJson("invalid json"));
    }
    
    @Test
    void testValidationUtils() {
        // 测试邮箱验证
        assertTrue(ValidationUtils.isValidEmail("test@example.com"));
        assertFalse(ValidationUtils.isValidEmail("invalid-email"));
        
        // 测试手机号验证
        assertTrue(ValidationUtils.isValidPhone("13800138000"));
        assertFalse(ValidationUtils.isValidPhone("123456"));
        
        // 测试URL验证
        assertTrue(ValidationUtils.isValidUrl("https://example.com"));
        assertFalse(ValidationUtils.isValidUrl("not-a-url"));
        
        // 测试验证器
        ValidationUtils.ValidationResult result = ValidationUtils.validator()
            .notEmpty("test", "field")
            .email("test@example.com", "email")
            .range(25, 1, 100, "age")
            .build();
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
        
        // 测试验证失败
        ValidationUtils.ValidationResult failResult = ValidationUtils.validator()
            .notEmpty("", "field")
            .email("invalid", "email")
            .build();
        
        assertFalse(failResult.isValid());
        assertFalse(failResult.getErrors().isEmpty());
    }
    
    @Test
    void testRouterPathMatching() {
        Router router = new Router();
        
        // 测试简单路径
        router.get("/users", (request, response) -> {
            response.text("Users").send();
        });
        
        // 测试路径参数
        router.get("/users/{id}", (request, response) -> {
            response.text("User: " + request.getPathParam("id")).send();
        });
        
        // 测试通配符
        router.get("/api/*", (request, response) -> {
            response.text("API").send();
        });
        
        // 验证路由已注册
        Map<io.netty.handler.codec.http.HttpMethod, java.util.List<String>> routes = router.getRoutes();
        assertEquals(3, routes.get(io.netty.handler.codec.http.HttpMethod.GET).size());
    }
    
    @Test
    void testHttpRequestMethods() {
        // 创建模拟的Netty请求
        io.netty.handler.codec.http.HttpRequest nettyRequest = 
            new io.netty.handler.codec.http.DefaultHttpRequest(
                io.netty.handler.codec.http.HttpVersion.HTTP_1_1,
                io.netty.handler.codec.http.HttpMethod.GET,
                "/test?param1=value1&param2=value2"
            );
        
        nettyRequest.headers().set("Content-Type", "application/json");
        nettyRequest.headers().set("Authorization", "Bearer token123");
        
        HttpRequest request = new HttpRequest(nettyRequest, "{\"name\":\"test\"}");
        
        // 测试基本方法
        assertEquals(io.netty.handler.codec.http.HttpMethod.GET, request.getMethod());
        assertEquals("/test?param1=value1&param2=value2", request.getUri());
        assertEquals("/test", request.getPath());
        assertEquals("{\"name\":\"test\"}", request.getBody());
        
        // 测试头部
        assertEquals("application/json", request.getHeader("content-type"));
        assertEquals("Bearer token123", request.getHeader("authorization"));
        
        // 测试查询参数
        assertEquals("value1", request.getQueryParam("param1"));
        assertEquals("value2", request.getQueryParam("param2"));
        
        // 测试内容类型检查
        assertTrue(request.isJsonRequest());
        assertFalse(request.isFormRequest());
    }
    
    @Test
    void testServerStartStop() throws Exception {
        // 这个测试需要实际启动服务器，所以使用异步方式
        CompletableFuture<Void> serverFuture = CompletableFuture.runAsync(() -> {
            try {
                app.get("/test", (request, response) -> {
                    response.text("Test OK").send();
                });
                app.start();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        
        // 等待服务器启动
        Thread.sleep(1000);
        
        // 验证服务器正在运行
        assertTrue(app.getServer().isRunning());
        
        // 关闭服务器
        app.shutdown();
        
        // 等待关闭完成
        Thread.sleep(500);
        
        assertFalse(app.getServer().isRunning());
    }
}