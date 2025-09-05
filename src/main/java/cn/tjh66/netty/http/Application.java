package cn.tjh66.netty.http;

import io.netty.handler.codec.http.HttpMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * HTTP应用程序类
 * 提供高级API和便捷方法来构建REST API应用
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class Application {
    
    private static final Logger logger = LoggerFactory.getLogger(Application.class);
    
    private final HttpServer server;
    private final Router router;
    private final ExecutorService executorService;
    
    /**
     * 构造应用程序
     * 
     * @param port 端口号
     */
    public Application(int port) {
        this.router = new Router();
        this.server = new HttpServer(port, router);
        this.executorService = Executors.newCachedThreadPool();
        setupDefaultMiddlewares();
    }
    
    /**
     * 构造应用程序
     * 
     * @param host 主机地址
     * @param port 端口号
     */
    public Application(String host, int port) {
        this.router = new Router();
        this.server = new HttpServer(host, port, router);
        this.executorService = Executors.newCachedThreadPool();
        setupDefaultMiddlewares();
    }
    
    /**
     * 构造应用程序
     * 
     * @param port 端口号
     * @param config 服务器配置
     */
    public Application(int port, HttpServer.ServerConfig config) {
        this.router = new Router();
        this.server = new HttpServer("0.0.0.0", port, router, config);
        this.executorService = Executors.newCachedThreadPool();
        setupDefaultMiddlewares();
    }
    
    /**
     * 设置默认中间件
     */
    private void setupDefaultMiddlewares() {
        // 请求日志中间件
        use((request, response) -> {
            long startTime = System.currentTimeMillis();
            logger.info("[{}] {} {} - Started", 
                Thread.currentThread().getName(),
                request.getMethod(), 
                request.getPath());
            
            // 在响应发送后记录完成日志
            CompletableFuture.runAsync(() -> {
                try {
                    Thread.sleep(10); // 等待响应发送完成
                    long duration = System.currentTimeMillis() - startTime;
                    logger.info("[{}] {} {} - Completed in {}ms", 
                        Thread.currentThread().getName(),
                        request.getMethod(), 
                        request.getPath(),
                        duration);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, executorService);
            
            return true; // 继续处理
        });
        
        // 异常处理中间件
        use((request, response) -> {
            try {
                return true; // 继续处理
            } catch (Exception e) {
                logger.error("Unhandled exception in request processing", e);
                if (!response.isSent()) {
                    response.internalServerError("Internal server error").send();
                }
                return false; // 停止处理
            }
        });
    }
    
    /**
     * 添加全局中间件
     * 
     * @param middleware 中间件
     * @return 当前应用程序
     */
    public Application use(Router.Middleware middleware) {
        router.use(middleware);
        return this;
    }
    
    /**
     * 添加路径特定中间件
     * 
     * @param path 路径
     * @param middleware 中间件
     * @return 当前应用程序
     */
    public Application use(String path, Router.Middleware middleware) {
        router.middleware(path, middleware);
        return this;
    }
    
    /**
     * 添加GET路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application get(String path, Router.RouteHandler handler) {
        router.get(path, handler);
        return this;
    }
    
    /**
     * 添加POST路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application post(String path, Router.RouteHandler handler) {
        router.post(path, handler);
        return this;
    }
    
    /**
     * 添加PUT路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application put(String path, Router.RouteHandler handler) {
        router.put(path, handler);
        return this;
    }
    
    /**
     * 添加DELETE路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application delete(String path, Router.RouteHandler handler) {
        router.delete(path, handler);
        return this;
    }
    
    /**
     * 添加PATCH路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application patch(String path, Router.RouteHandler handler) {
        router.patch(path, handler);
        return this;
    }
    
    /**
     * 添加OPTIONS路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application options(String path, Router.RouteHandler handler) {
        router.options(path, handler);
        return this;
    }
    
    /**
     * 添加HEAD路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前应用程序
     */
    public Application head(String path, Router.RouteHandler handler) {
        router.head(path, handler);
        return this;
    }
    
    /**
     * 创建REST资源路由
     * 
     * @param basePath 基础路径
     * @param controller REST控制器
     * @return 当前应用程序
     */
    public Application resource(String basePath, RestController controller) {
        // GET /resource - 获取所有资源
        get(basePath, controller::index);
        
        // GET /resource/{id} - 获取单个资源
        get(basePath + "/{id}", controller::show);
        
        // POST /resource - 创建资源
        post(basePath, controller::create);
        
        // PUT /resource/{id} - 更新资源
        put(basePath + "/{id}", controller::update);
        
        // DELETE /resource/{id} - 删除资源
        delete(basePath + "/{id}", controller::destroy);
        
        return this;
    }
    
    /**
     * REST控制器接口
     */
    public interface RestController {
        /**
         * 获取所有资源
         */
        default void index(HttpRequest request, HttpResponse response) throws Exception {
            response.notFound("Method not implemented").send();
        }
        
        /**
         * 获取单个资源
         */
        default void show(HttpRequest request, HttpResponse response) throws Exception {
            response.notFound("Method not implemented").send();
        }
        
        /**
         * 创建资源
         */
        default void create(HttpRequest request, HttpResponse response) throws Exception {
            response.notFound("Method not implemented").send();
        }
        
        /**
         * 更新资源
         */
        default void update(HttpRequest request, HttpResponse response) throws Exception {
            response.notFound("Method not implemented").send();
        }
        
        /**
         * 删除资源
         */
        default void destroy(HttpRequest request, HttpResponse response) throws Exception {
            response.notFound("Method not implemented").send();
        }
    }
    
    /**
     * 启动应用程序
     * 
     * @throws InterruptedException 中断异常
     */
    public void start() throws InterruptedException {
        server.addShutdownHook();
        server.start();
    }
    
    /**
     * 启动应用程序并等待关闭
     * 
     * @throws InterruptedException 中断异常
     */
    public void startAndWait() throws InterruptedException {
        server.addShutdownHook();
        server.startAndWait();
    }
    
    /**
     * 关闭应用程序
     */
    public void shutdown() {
        server.shutdown();
        executorService.shutdown();
    }
    
    /**
     * 获取服务器实例
     * 
     * @return HTTP服务器
     */
    public HttpServer getServer() {
        return server;
    }
    
    /**
     * 获取路由器实例
     * 
     * @return 路由器
     */
    public Router getRouter() {
        return router;
    }
    
    /**
     * 打印所有路由信息
     */
    public void printRoutes() {
        logger.info("Registered routes:");
        Map<HttpMethod, java.util.List<String>> routes = router.getRoutes();
        for (Map.Entry<HttpMethod, java.util.List<String>> entry : routes.entrySet()) {
            HttpMethod method = entry.getKey();
            for (String path : entry.getValue()) {
                logger.info("  {} {}", method, path);
            }
        }
    }
    
    /**
     * 创建应用程序实例的静态方法
     * 
     * @param port 端口号
     * @return 应用程序实例
     */
    public static Application create(int port) {
        return new Application(port);
    }
    
    /**
     * 创建应用程序实例的静态方法
     * 
     * @param host 主机地址
     * @param port 端口号
     * @return 应用程序实例
     */
    public static Application create(String host, int port) {
        return new Application(host, port);
    }
}