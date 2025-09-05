package cn.tjh66.netty.http;

import io.netty.handler.codec.http.HttpMethod;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HTTP路由管理器
 * 负责管理URL路径和处理器的映射关系，支持路径参数和通配符
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class Router {
    
    /**
     * 路由处理器接口
     */
    @FunctionalInterface
    public interface RouteHandler {
        void handle(HttpRequest request, HttpResponse response) throws Exception;
    }
    
    /**
     * 中间件接口
     */
    @FunctionalInterface
    public interface Middleware {
        boolean handle(HttpRequest request, HttpResponse response) throws Exception;
    }
    
    /**
     * 路由信息类
     */
    private static class RouteInfo {
        private final String path;
        private final Pattern pattern;
        private final List<String> paramNames;
        private final RouteHandler handler;
        private final List<Middleware> middlewares;
        
        public RouteInfo(String path, RouteHandler handler) {
            this.path = path;
            this.handler = handler;
            this.middlewares = new ArrayList<>();
            this.paramNames = new ArrayList<>();
            this.pattern = compilePattern(path);
        }
        
        /**
         * 编译路径模式，支持路径参数 {id} 和通配符 *
         */
        private Pattern compilePattern(String path) {
            String regex = path;
            
            // 处理路径参数 {param}
            Pattern paramPattern = Pattern.compile("\\{([^}]+)\\}");
            Matcher matcher = paramPattern.matcher(path);
            while (matcher.find()) {
                String paramName = matcher.group(1);
                paramNames.add(paramName);
                regex = regex.replace("{" + paramName + "}", "([^/]+)");
            }
            
            // 处理通配符
            regex = regex.replace("*", ".*");
            
            // 确保完全匹配
            if (!regex.endsWith("$")) {
                regex += "$";
            }
            if (!regex.startsWith("^")) {
                regex = "^" + regex;
            }
            
            return Pattern.compile(regex);
        }
        
        /**
         * 匹配路径并提取参数
         */
        public boolean matches(String requestPath, HttpRequest request) {
            Matcher matcher = pattern.matcher(requestPath);
            if (matcher.matches()) {
                // 提取路径参数
                for (int i = 0; i < paramNames.size(); i++) {
                    String paramName = paramNames.get(i);
                    String paramValue = matcher.group(i + 1);
                    request.setPathParam(paramName, paramValue);
                }
                return true;
            }
            return false;
        }
        
        public void addMiddleware(Middleware middleware) {
            middlewares.add(middleware);
        }
        
        public List<Middleware> getMiddlewares() {
            return middlewares;
        }
        
        public RouteHandler getHandler() {
            return handler;
        }
        
        public String getPath() {
            return path;
        }
    }
    
    private final Map<HttpMethod, List<RouteInfo>> routes;
    private final List<Middleware> globalMiddlewares;
    
    /**
     * 构造路由管理器
     */
    public Router() {
        this.routes = new ConcurrentHashMap<>();
        this.globalMiddlewares = new ArrayList<>();
        
        // 初始化支持的HTTP方法
        for (HttpMethod method : Arrays.asList(
            HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, 
            HttpMethod.DELETE, HttpMethod.PATCH, HttpMethod.HEAD, 
            HttpMethod.OPTIONS)) {
            routes.put(method, new ArrayList<>());
        }
    }
    
    /**
     * 添加全局中间件
     * 
     * @param middleware 中间件
     * @return 当前路由器
     */
    public Router use(Middleware middleware) {
        globalMiddlewares.add(middleware);
        return this;
    }
    
    /**
     * 添加GET路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router get(String path, RouteHandler handler) {
        return addRoute(HttpMethod.GET, path, handler);
    }
    
    /**
     * 添加POST路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router post(String path, RouteHandler handler) {
        return addRoute(HttpMethod.POST, path, handler);
    }
    
    /**
     * 添加PUT路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router put(String path, RouteHandler handler) {
        return addRoute(HttpMethod.PUT, path, handler);
    }
    
    /**
     * 添加DELETE路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router delete(String path, RouteHandler handler) {
        return addRoute(HttpMethod.DELETE, path, handler);
    }
    
    /**
     * 添加PATCH路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router patch(String path, RouteHandler handler) {
        return addRoute(HttpMethod.PATCH, path, handler);
    }
    
    /**
     * 添加OPTIONS路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router options(String path, RouteHandler handler) {
        return addRoute(HttpMethod.OPTIONS, path, handler);
    }
    
    /**
     * 添加HEAD路由
     * 
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router head(String path, RouteHandler handler) {
        return addRoute(HttpMethod.HEAD, path, handler);
    }
    
    /**
     * 添加路由
     * 
     * @param method HTTP方法
     * @param path 路径
     * @param handler 处理器
     * @return 当前路由器
     */
    public Router addRoute(HttpMethod method, String path, RouteHandler handler) {
        RouteInfo routeInfo = new RouteInfo(path, handler);
        routes.get(method).add(routeInfo);
        return this;
    }
    
    /**
     * 为指定路径添加中间件
     * 
     * @param path 路径
     * @param middleware 中间件
     * @return 当前路由器
     */
    public Router middleware(String path, Middleware middleware) {
        // 为所有匹配路径的路由添加中间件
        for (List<RouteInfo> methodRoutes : routes.values()) {
            for (RouteInfo route : methodRoutes) {
                if (route.getPath().equals(path) || path.equals("*")) {
                    route.addMiddleware(middleware);
                }
            }
        }
        return this;
    }
    
    /**
     * 路由请求
     * 
     * @param request HTTP请求
     * @param response HTTP响应
     * @return 是否找到匹配的路由
     */
    public boolean route(HttpRequest request, HttpResponse response) {
        HttpMethod method = request.getMethod();
        String path = request.getPath();
        
        List<RouteInfo> methodRoutes = routes.get(method);
        if (methodRoutes == null) {
            return false;
        }
        
        // 查找匹配的路由
        for (RouteInfo routeInfo : methodRoutes) {
            if (routeInfo.matches(path, request)) {
                try {
                    // 执行全局中间件
                    for (Middleware middleware : globalMiddlewares) {
                        if (!middleware.handle(request, response)) {
                            return true; // 中间件中断了请求处理
                        }
                        if (response.isSent()) {
                            return true;
                        }
                    }
                    
                    // 执行路由特定中间件
                    for (Middleware middleware : routeInfo.getMiddlewares()) {
                        if (!middleware.handle(request, response)) {
                            return true; // 中间件中断了请求处理
                        }
                        if (response.isSent()) {
                            return true;
                        }
                    }
                    
                    // 执行路由处理器
                    routeInfo.getHandler().handle(request, response);
                    return true;
                } catch (Exception e) {
                    // 处理异常
                    if (!response.isSent()) {
                        response.internalServerError("Internal server error: " + e.getMessage()).send();
                    }
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * 获取所有路由信息
     * 
     * @return 路由信息映射
     */
    public Map<HttpMethod, List<String>> getRoutes() {
        Map<HttpMethod, List<String>> result = new HashMap<>();
        for (Map.Entry<HttpMethod, List<RouteInfo>> entry : routes.entrySet()) {
            List<String> paths = new ArrayList<>();
            for (RouteInfo routeInfo : entry.getValue()) {
                paths.add(routeInfo.getPath());
            }
            result.put(entry.getKey(), paths);
        }
        return result;
    }
}