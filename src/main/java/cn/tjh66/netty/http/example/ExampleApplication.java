package cn.tjh66.netty.http.example;

import cn.tjh66.netty.http.*;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 示例应用程序
 * 展示如何使用Netty HTTP框架构建REST API
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class ExampleApplication {
    
    /**
     * 用户实体类
     */
    public static class User {
        private Long id;
        private String name;
        private String email;
        private Integer age;
        private Date createdAt;
        
        public User() {}
        
        public User(Long id, String name, String email, Integer age) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.age = age;
            this.createdAt = new Date();
        }
        
        // Getters and Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        
        public Integer getAge() { return age; }
        public void setAge(Integer age) { this.age = age; }
        
        public Date getCreatedAt() { return createdAt; }
        public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    }
    
    /**
     * 用户服务类
     */
    public static class UserService {
        private final Map<Long, User> users = new ConcurrentHashMap<>();
        private final AtomicLong idGenerator = new AtomicLong(1);
        
        public UserService() {
            // 初始化一些示例数据
            createUser(new User(null, "张三", "zhangsan@example.com", 25));
            createUser(new User(null, "李四", "lisi@example.com", 30));
            createUser(new User(null, "王五", "wangwu@example.com", 28));
        }
        
        /**
         * 获取所有用户
         */
        public List<User> getAllUsers() {
            return new ArrayList<>(users.values());
        }
        
        /**
         * 根据ID获取用户
         */
        public User getUserById(Long id) {
            return users.get(id);
        }
        
        /**
         * 创建用户
         */
        public User createUser(User user) {
            user.setId(idGenerator.getAndIncrement());
            user.setCreatedAt(new Date());
            users.put(user.getId(), user);
            return user;
        }
        
        /**
         * 更新用户
         */
        public User updateUser(Long id, User user) {
            User existingUser = users.get(id);
            if (existingUser != null) {
                user.setId(id);
                user.setCreatedAt(existingUser.getCreatedAt());
                users.put(id, user);
                return user;
            }
            return null;
        }
        
        /**
         * 删除用户
         */
        public boolean deleteUser(Long id) {
            return users.remove(id) != null;
        }
    }
    
    /**
     * 用户控制器
     */
    public static class UserController implements Application.RestController {
        private final UserService userService = new UserService();
        
        @Override
        public void index(HttpRequest request, HttpResponse response) throws Exception {
            List<User> users = userService.getAllUsers();
            response.ok(users).send();
        }
        
        @Override
        public void show(HttpRequest request, HttpResponse response) throws Exception {
            String idStr = request.getPathParam("id");
            
            // 验证ID参数
            ValidationUtils.ValidationResult validation = ValidationUtils.validator()
                .notEmpty(idStr, "id")
                .custom(idStr, id -> {
                    try {
                        Long.parseLong((String) id);
                        return true;
                    } catch (NumberFormatException e) {
                        return false;
                    }
                }, "id", "id must be a valid number")
                .build();
            
            if (!validation.isValid()) {
                response.badRequest(validation.getAllErrors()).send();
                return;
            }
            
            Long id = Long.parseLong(idStr);
            User user = userService.getUserById(id);
            
            if (user == null) {
                response.notFound("User not found with id: " + id).send();
            } else {
                response.ok(user).send();
            }
        }
        
        @Override
        public void create(HttpRequest request, HttpResponse response) throws Exception {
            if (!request.isJsonRequest()) {
                response.badRequest("Content-Type must be application/json").send();
                return;
            }
            
            try {
                User user = request.getBodyAsJson(User.class);
                
                // 验证用户数据
                ValidationUtils.ValidationResult validation = ValidationUtils.validator()
                    .notEmpty(user.getName(), "name")
                    .maxLength(user.getName(), 50, "name")
                    .notEmpty(user.getEmail(), "email")
                    .email(user.getEmail(), "email")
                    .notNull(user.getAge(), "age")
                    .range(user.getAge(), 1, 150, "age")
                    .build();
                
                if (!validation.isValid()) {
                    response.badRequest(validation.getAllErrors()).send();
                    return;
                }
                
                User createdUser = userService.createUser(user);
                response.created(createdUser).send();
                
            } catch (Exception e) {
                response.badRequest("Invalid JSON format").send();
            }
        }
        
        @Override
        public void update(HttpRequest request, HttpResponse response) throws Exception {
            String idStr = request.getPathParam("id");
            
            // 验证ID参数
            ValidationUtils.ValidationResult idValidation = ValidationUtils.validator()
                .notEmpty(idStr, "id")
                .custom(idStr, id -> {
                    try {
                        Long.parseLong((String) id);
                        return true;
                    } catch (NumberFormatException e) {
                        return false;
                    }
                }, "id", "id must be a valid number")
                .build();
            
            if (!idValidation.isValid()) {
                response.badRequest(idValidation.getAllErrors()).send();
                return;
            }
            
            if (!request.isJsonRequest()) {
                response.badRequest("Content-Type must be application/json").send();
                return;
            }
            
            try {
                Long id = Long.parseLong(idStr);
                User user = request.getBodyAsJson(User.class);
                
                // 验证用户数据
                ValidationUtils.ValidationResult validation = ValidationUtils.validator()
                    .notEmpty(user.getName(), "name")
                    .maxLength(user.getName(), 50, "name")
                    .notEmpty(user.getEmail(), "email")
                    .email(user.getEmail(), "email")
                    .notNull(user.getAge(), "age")
                    .range(user.getAge(), 1, 150, "age")
                    .build();
                
                if (!validation.isValid()) {
                    response.badRequest(validation.getAllErrors()).send();
                    return;
                }
                
                User updatedUser = userService.updateUser(id, user);
                if (updatedUser == null) {
                    response.notFound("User not found with id: " + id).send();
                } else {
                    response.ok(updatedUser).send();
                }
                
            } catch (Exception e) {
                response.badRequest("Invalid JSON format").send();
            }
        }
        
        @Override
        public void destroy(HttpRequest request, HttpResponse response) throws Exception {
            String idStr = request.getPathParam("id");
            
            // 验证ID参数
            ValidationUtils.ValidationResult validation = ValidationUtils.validator()
                .notEmpty(idStr, "id")
                .custom(idStr, id -> {
                    try {
                        Long.parseLong((String) id);
                        return true;
                    } catch (NumberFormatException e) {
                        return false;
                    }
                }, "id", "id must be a valid number")
                .build();
            
            if (!validation.isValid()) {
                response.badRequest(validation.getAllErrors()).send();
                return;
            }
            
            Long id = Long.parseLong(idStr);
            boolean deleted = userService.deleteUser(id);
            
            if (deleted) {
                response.noContent().send();
            } else {
                response.notFound("User not found with id: " + id).send();
            }
        }
    }
    
    public static void main(String[] args) {
        try {
            // 创建应用程序实例
            Application app = Application.create(8080);
            
            // 添加CORS中间件
            app.use((request, response) -> {
                response.setHeader("Access-Control-Allow-Origin", "*")
                        .setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
                        .setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
                return true;
            });
            
            // 添加认证中间件示例
            app.use("/api/*", (request, response) -> {
                String authHeader = request.getHeader("authorization");
                // 这里可以添加实际的认证逻辑
                // if (authHeader == null || !isValidToken(authHeader)) {
                //     response.unauthorized("Authentication required").send();
                //     return false;
                // }
                return true;
            });
            
            // 根路径
            app.get("/", (request, response) -> {
                Map<String, Object> info = new HashMap<>();
                info.put("name", "Netty HTTP Framework");
                info.put("version", "1.0.0");
                info.put("author", "Schrobit");
                info.put("email", "admin@tjh66.cn");
                info.put("description", "A complete HTTP framework based on Netty for developing REST APIs");
                response.ok(info).send();
            });
            
            // 健康检查端点
            app.get("/health", (request, response) -> {
                Map<String, Object> health = new HashMap<>();
                health.put("status", "UP");
                health.put("timestamp", new Date());
                health.put("uptime", System.currentTimeMillis());
                response.ok(health).send();
            });
            
            // API信息端点
            app.get("/api", (request, response) -> {
                Map<String, Object> apiInfo = new HashMap<>();
                apiInfo.put("version", "v1");
                apiInfo.put("endpoints", Arrays.asList(
                    "GET /api/users - 获取所有用户",
                    "GET /api/users/{id} - 获取指定用户",
                    "POST /api/users - 创建用户",
                    "PUT /api/users/{id} - 更新用户",
                    "DELETE /api/users/{id} - 删除用户"
                ));
                response.ok(apiInfo).send();
            });
            
            // 注册用户资源路由
            app.resource("/api/users", new UserController());
            
            // 测试JSON解析端点
            app.post("/api/test/json", (request, response) -> {
                try {
                    JsonNode jsonNode = request.getBodyAsJsonNode();
                    Map<String, Object> result = new HashMap<>();
                    result.put("received", jsonNode);
                    result.put("isValid", JsonUtils.isValidJson(request.getBody()));
                    response.ok(result).send();
                } catch (Exception e) {
                    response.badRequest("Invalid JSON: " + e.getMessage()).send();
                }
            });
            
            // 404处理
            app.use((request, response) -> {
                if (!response.isSent()) {
                    response.notFound("API endpoint not found: " + request.getMethod() + " " + request.getPath()).send();
                }
                return false;
            });
            
            // 打印所有注册的路由
            app.printRoutes();
            
            System.out.println("\n=== Netty HTTP Framework Example ===\n");
            System.out.println("Server starting on http://localhost:8080");
            System.out.println("\nAvailable endpoints:");
            System.out.println("  GET    /              - 框架信息");
            System.out.println("  GET    /health        - 健康检查");
            System.out.println("  GET    /api           - API信息");
            System.out.println("  GET    /api/users     - 获取所有用户");
            System.out.println("  GET    /api/users/{id} - 获取指定用户");
            System.out.println("  POST   /api/users     - 创建用户");
            System.out.println("  PUT    /api/users/{id} - 更新用户");
            System.out.println("  DELETE /api/users/{id} - 删除用户");
            System.out.println("  POST   /api/test/json - 测试JSON解析");
            System.out.println("\nPress Ctrl+C to stop the server\n");
            
            // 启动服务器
            app.startAndWait();
            
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}