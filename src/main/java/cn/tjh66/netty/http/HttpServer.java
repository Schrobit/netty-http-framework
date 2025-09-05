package cn.tjh66.netty.http;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.cors.CorsConfig;
import io.netty.handler.codec.http.cors.CorsConfigBuilder;
import io.netty.handler.codec.http.cors.CorsHandler;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import io.netty.handler.timeout.IdleStateHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

/**
 * HTTP服务器主类
 * 基于Netty实现的高性能HTTP服务器，支持REST API开发
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class HttpServer {
    
    private static final Logger logger = LoggerFactory.getLogger(HttpServer.class);
    
    private final String host;
    private final int port;
    private final Router router;
    private final ServerConfig config;
    
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private boolean running = false;
    
    /**
     * 服务器配置类
     */
    public static class ServerConfig {
        private int bossThreads = 1;
        private int workerThreads = Runtime.getRuntime().availableProcessors() * 2;
        private int maxContentLength = 1024 * 1024; // 1MB
        private boolean enableCors = true;
        private String corsOrigin = "*";
        private boolean enableLogging = true;
        private int idleTimeoutSeconds = 300; // 5分钟
        private int backlog = 128;
        private boolean keepAlive = true;
        private boolean tcpNoDelay = true;
        
        public ServerConfig bossThreads(int bossThreads) {
            this.bossThreads = bossThreads;
            return this;
        }
        
        public ServerConfig workerThreads(int workerThreads) {
            this.workerThreads = workerThreads;
            return this;
        }
        
        public ServerConfig maxContentLength(int maxContentLength) {
            this.maxContentLength = maxContentLength;
            return this;
        }
        
        public ServerConfig enableCors(boolean enableCors) {
            this.enableCors = enableCors;
            return this;
        }
        
        public ServerConfig corsOrigin(String corsOrigin) {
            this.corsOrigin = corsOrigin;
            return this;
        }
        
        public ServerConfig enableLogging(boolean enableLogging) {
            this.enableLogging = enableLogging;
            return this;
        }
        
        public ServerConfig idleTimeoutSeconds(int idleTimeoutSeconds) {
            this.idleTimeoutSeconds = idleTimeoutSeconds;
            return this;
        }
        
        public ServerConfig backlog(int backlog) {
            this.backlog = backlog;
            return this;
        }
        
        public ServerConfig keepAlive(boolean keepAlive) {
            this.keepAlive = keepAlive;
            return this;
        }
        
        public ServerConfig tcpNoDelay(boolean tcpNoDelay) {
            this.tcpNoDelay = tcpNoDelay;
            return this;
        }
        
        // Getters
        public int getBossThreads() { return bossThreads; }
        public int getWorkerThreads() { return workerThreads; }
        public int getMaxContentLength() { return maxContentLength; }
        public boolean isEnableCors() { return enableCors; }
        public String getCorsOrigin() { return corsOrigin; }
        public boolean isEnableLogging() { return enableLogging; }
        public int getIdleTimeoutSeconds() { return idleTimeoutSeconds; }
        public int getBacklog() { return backlog; }
        public boolean isKeepAlive() { return keepAlive; }
        public boolean isTcpNoDelay() { return tcpNoDelay; }
    }
    
    /**
     * 构造HTTP服务器
     * 
     * @param port 端口号
     */
    public HttpServer(int port) {
        this("0.0.0.0", port, new Router(), new ServerConfig());
    }
    
    /**
     * 构造HTTP服务器
     * 
     * @param port 端口号
     * @param router 路由器
     */
    public HttpServer(int port, Router router) {
        this("0.0.0.0", port, router, new ServerConfig());
    }
    
    /**
     * 构造HTTP服务器
     * 
     * @param host 主机地址
     * @param port 端口号
     * @param router 路由器
     */
    public HttpServer(String host, int port, Router router) {
        this(host, port, router, new ServerConfig());
    }
    
    /**
     * 构造HTTP服务器
     * 
     * @param host 主机地址
     * @param port 端口号
     * @param router 路由器
     * @param config 服务器配置
     */
    public HttpServer(String host, int port, Router router, ServerConfig config) {
        this.host = host;
        this.port = port;
        this.router = router;
        this.config = config;
    }
    
    /**
     * 启动服务器
     * 
     * @throws InterruptedException 中断异常
     */
    public void start() throws InterruptedException {
        if (running) {
            logger.warn("Server is already running");
            return;
        }
        
        logger.info("Starting HTTP server on {}:{}", host, port);
        
        // 创建事件循环组
        bossGroup = new NioEventLoopGroup(config.getBossThreads());
        workerGroup = new NioEventLoopGroup(config.getWorkerThreads());
        
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, config.getBacklog())
                    .childOption(ChannelOption.SO_KEEPALIVE, config.isKeepAlive())
                    .childOption(ChannelOption.TCP_NODELAY, config.isTcpNoDelay())
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) throws Exception {
                            ChannelPipeline pipeline = ch.pipeline();
                            
                            // 添加日志处理器
                            if (config.isEnableLogging()) {
                                pipeline.addLast("logger", new LoggingHandler(LogLevel.DEBUG));
                            }
                            
                            // 添加空闲状态处理器
                            pipeline.addLast("idleStateHandler", 
                                new IdleStateHandler(0, 0, config.getIdleTimeoutSeconds(), TimeUnit.SECONDS));
                            
                            // HTTP编解码器
                            pipeline.addLast("httpServerCodec", new HttpServerCodec());
                            
                            // HTTP对象聚合器
                            pipeline.addLast("httpObjectAggregator", 
                                new HttpObjectAggregator(config.getMaxContentLength()));
                            
                            // 分块写处理器
                            pipeline.addLast("chunkedWriteHandler", new ChunkedWriteHandler());
                            
                            // CORS处理器
                            if (config.isEnableCors()) {
                                CorsConfig corsConfig = CorsConfigBuilder.forAnyOrigin()
                                        .allowedRequestHeaders("Content-Type", "Authorization", "X-Requested-With")
                                        .allowedRequestMethods(io.netty.handler.codec.http.HttpMethod.GET,
                                                             io.netty.handler.codec.http.HttpMethod.POST,
                                                             io.netty.handler.codec.http.HttpMethod.PUT,
                                                             io.netty.handler.codec.http.HttpMethod.DELETE,
                                                             io.netty.handler.codec.http.HttpMethod.PATCH,
                                                             io.netty.handler.codec.http.HttpMethod.OPTIONS)
                                        .allowCredentials()
                                        .build();
                                pipeline.addLast("corsHandler", new CorsHandler(corsConfig));
                            }
                            
                            // 自定义HTTP处理器
                            pipeline.addLast("httpServerHandler", 
                                new HttpServerHandler(router, config.isEnableCors(), config.getCorsOrigin()));
                        }
                    });
            
            // 绑定端口并启动服务器
            ChannelFuture future = bootstrap.bind(new InetSocketAddress(host, port)).sync();
            serverChannel = future.channel();
            running = true;
            
            logger.info("HTTP server started successfully on {}:{}", host, port);
            logger.info("Server configuration: {}", getConfigInfo());
            
        } catch (Exception e) {
            logger.error("Failed to start HTTP server", e);
            shutdown();
            throw e;
        }
    }
    
    /**
     * 启动服务器并等待关闭
     * 
     * @throws InterruptedException 中断异常
     */
    public void startAndWait() throws InterruptedException {
        start();
        waitForShutdown();
    }
    
    /**
     * 等待服务器关闭
     * 
     * @throws InterruptedException 中断异常
     */
    public void waitForShutdown() throws InterruptedException {
        if (serverChannel != null) {
            serverChannel.closeFuture().sync();
        }
    }
    
    /**
     * 关闭服务器
     */
    public void shutdown() {
        if (!running) {
            return;
        }
        
        logger.info("Shutting down HTTP server...");
        
        running = false;
        
        if (serverChannel != null) {
            serverChannel.close();
        }
        
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        
        logger.info("HTTP server shutdown completed");
    }
    
    /**
     * 检查服务器是否正在运行
     * 
     * @return 是否正在运行
     */
    public boolean isRunning() {
        return running;
    }
    
    /**
     * 获取服务器地址
     * 
     * @return 服务器地址
     */
    public String getAddress() {
        return host + ":" + port;
    }
    
    /**
     * 获取路由器
     * 
     * @return 路由器
     */
    public Router getRouter() {
        return router;
    }
    
    /**
     * 获取服务器配置信息
     * 
     * @return 配置信息字符串
     */
    private String getConfigInfo() {
        return String.format("bossThreads=%d, workerThreads=%d, maxContentLength=%d, enableCors=%s, idleTimeout=%ds",
                config.getBossThreads(), config.getWorkerThreads(), config.getMaxContentLength(),
                config.isEnableCors(), config.getIdleTimeoutSeconds());
    }
    
    /**
     * 添加JVM关闭钩子
     */
    public void addShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Received shutdown signal, stopping server...");
            shutdown();
        }));
    }
}