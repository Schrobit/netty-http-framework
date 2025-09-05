# Netty HTTP Framework

基于Netty构建的高性能HTTP框架，专为开发REST API而设计。

## 特性

- 🚀 **高性能**: 基于Netty NIO实现，支持高并发
- 🛠️ **易用性**: 简洁的API设计，类似Express.js的使用体验
- 🔧 **功能完整**: 支持路由、中间件、参数验证、JSON处理等
- 📝 **REST支持**: 内置REST资源路由支持
- 🔒 **CORS支持**: 内置跨域资源共享支持
- 📊 **日志记录**: 完整的请求日志和错误处理
- ⚡ **异步处理**: 支持异步请求处理

## 快速开始

### 1. 添加依赖

```xml
<dependency>
    <groupId>cn.tjh66</groupId>
    <artifactId>netty-http-framework</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 2. 创建简单的HTTP服务器

```java
import cn.tjh66.netty.http.Application;

public class SimpleServer {
    public static void main(String[] args) throws Exception {
        Application app = Application.create(8080);
        
        app.get("/", (request, response) -> {
            response.text("Hello, World!").send();
        });
        
        app.startAndWait();
    }
}
```

### 3. 运行服务器

```bash
mvn compile exec:java -Dexec.mainClass="your.package.SimpleServer"
```

访问 http://localhost:8080 即可看到 "Hello, World!" 响应。

## 核心概念

### Application

`Application` 是框架的主入口点，提供了便捷的方法来定义路由和中间件。

```java
Application app = Application.create(8080);
```

### 路由

支持所有标准HTTP方法：

```java
app.get("/users", handler);
app.post("/users", handler);
app.put("/users/{id}", handler);
app.delete("/users/{id}", handler);
app.patch("/users/{id}", handler);
```

#### 路径参数

```java
app.get("/users/{id}", (request, response) -> {
    String id = request.getPathParam("id");
    response.text("User ID: " + id).send();
});
```

#### 查询参数

```java
app.get("/search", (request, response) -> {
    String query = request.getQueryParam("q");
    response.text("Search query: " + query).send();
});
```

### 中间件

中间件可以在请求处理前执行逻辑：

```java
// 全局中间件
app.use((request, response) -> {
    System.out.println("Request: " + request.getPath());
    return true; // 继续处理
});

// 路径特定中间件
app.use("/api/*", (request, response) -> {
    String auth = request.getHeader("authorization");
    if (auth == null) {
        response.unauthorized("Authentication required").send();
        return false; // 停止处理
    }
    return true;
});
```

### 请求处理

#### JSON请求

```java
app.post("/users", (request, response) -> {
    if (request.isJsonRequest()) {
        User user = request.getBodyAsJson(User.class);
        // 处理用户数据
        response.created(user).send();
    } else {
        response.badRequest("Expected JSON").send();
    }
});
```

#### 表单请求

```java
app.post("/form", (request, response) -> {
    if (request.isFormRequest()) {
        String name = request.getQueryParam("name");
        response.ok("Hello " + name).send();
    }
});
```

### 响应处理

#### JSON响应

```java
Map<String, Object> data = new HashMap<>();
data.put("message", "Success");
response.json(data).send();

// 或使用便捷方法
response.ok(data).send();
```

#### 不同状态码

```java
response.ok(data).send();                    // 200
response.created(data).send();               // 201
response.noContent().send();                 // 204
response.badRequest("Invalid data").send();  // 400
response.unauthorized("Login required").send(); // 401
response.notFound("User not found").send();  // 404
response.internalServerError("Error").send(); // 500
```

### REST资源

框架提供了便捷的REST资源支持：

```java
public class UserController implements Application.RestController {
    @Override
    public void index(HttpRequest request, HttpResponse response) {
        // GET /users - 获取所有用户
        response.ok(userService.getAllUsers()).send();
    }
    
    @Override
    public void show(HttpRequest request, HttpResponse response) {
        // GET /users/{id} - 获取单个用户
        String id = request.getPathParam("id");
        User user = userService.getUserById(id);
        response.ok(user).send();
    }
    
    @Override
    public void create(HttpRequest request, HttpResponse response) {
        // POST /users - 创建用户
        User user = request.getBodyAsJson(User.class);
        User created = userService.createUser(user);
        response.created(created).send();
    }
    
    @Override
    public void update(HttpRequest request, HttpResponse response) {
        // PUT /users/{id} - 更新用户
        String id = request.getPathParam("id");
        User user = request.getBodyAsJson(User.class);
        User updated = userService.updateUser(id, user);
        response.ok(updated).send();
    }
    
    @Override
    public void destroy(HttpRequest request, HttpResponse response) {
        // DELETE /users/{id} - 删除用户
        String id = request.getPathParam("id");
        userService.deleteUser(id);
        response.noContent().send();
    }
}

// 注册REST资源
app.resource("/api/users", new UserController());
```

### 参数验证

框架提供了强大的参数验证功能：

```java
app.post("/users", (request, response) -> {
    User user = request.getBodyAsJson(User.class);
    
    ValidationUtils.ValidationResult validation = ValidationUtils.validator()
        .notEmpty(user.getName(), "name")
        .maxLength(user.getName(), 50, "name")
        .email(user.getEmail(), "email")
        .range(user.getAge(), 1, 150, "age")
        .build();
    
    if (!validation.isValid()) {
        response.badRequest(validation.getAllErrors()).send();
        return;
    }
    
    // 验证通过，处理请求
    response.created(userService.createUser(user)).send();
});
```

### 服务器配置

```java
HttpServer.ServerConfig config = new HttpServer.ServerConfig()
    .workerThreads(8)
    .maxContentLength(2 * 1024 * 1024) // 2MB
    .enableCors(true)
    .idleTimeoutSeconds(300);

Application app = new Application(8080, config);
```

## 工具类

### JsonUtils

```java
// 对象转JSON
String json = JsonUtils.toJson(object);

// JSON转对象
User user = JsonUtils.fromJson(json, User.class);

// 检查JSON有效性
boolean valid = JsonUtils.isValidJson(json);
```

### ValidationUtils

```java
// 邮箱验证
boolean isEmail = ValidationUtils.isValidEmail("test@example.com");

// 手机号验证
boolean isPhone = ValidationUtils.isValidPhone("13800138000");

// 自定义验证
ValidationUtils.ValidationResult result = ValidationUtils.validator()
    .notEmpty(value, "field")
    .custom(value, v -> v.toString().length() > 5, "field", "Too short")
    .build();
```

## 示例项目

查看 `ExampleApplication.java` 获取完整的示例代码，包括：

- 用户CRUD操作
- 参数验证
- 错误处理
- 中间件使用
- JSON处理

## 运行示例

```bash
# 编译项目
mvn compile

# 运行示例应用
mvn exec:java -Dexec.mainClass="cn.tjh66.netty.http.example.ExampleApplication"
```

服务器启动后，可以测试以下端点：

- `GET /` - 框架信息
- `GET /health` - 健康检查
- `GET /api/users` - 获取所有用户
- `POST /api/users` - 创建用户
- `GET /api/users/1` - 获取ID为1的用户
- `PUT /api/users/1` - 更新ID为1的用户
- `DELETE /api/users/1` - 删除ID为1的用户

## 性能特性

- **高并发**: 基于Netty的NIO实现，支持数万并发连接
- **低延迟**: 零拷贝技术，减少内存分配
- **可扩展**: 支持集群部署和负载均衡
- **内存效率**: 对象池化和缓存机制

## 许可证

MIT License

## 作者

- **Schrobit** - admin@tjh66.cn

## 贡献

欢迎提交Issue和Pull Request来改进这个项目。

## 更新日志

### v1.0.0
- 初始版本发布
- 基础HTTP服务器功能
- 路由和中间件支持
- REST资源支持
- JSON处理和参数验证
- CORS支持
- 完整的示例应用