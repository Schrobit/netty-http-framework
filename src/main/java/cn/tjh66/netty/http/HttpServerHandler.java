package cn.tjh66.netty.http;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.*;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HTTP服务器处理器
 * 负责处理HTTP请求，解析请求内容，并调用路由器进行请求分发
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class HttpServerHandler extends SimpleChannelInboundHandler<FullHttpRequest> {
    
    private static final Logger logger = LoggerFactory.getLogger(HttpServerHandler.class);
    
    private final Router router;
    private final boolean enableCors;
    private final String corsOrigin;
    
    /**
     * 构造HTTP服务器处理器
     * 
     * @param router 路由器
     */
    public HttpServerHandler(Router router) {
        this(router, true, "*");
    }
    
    /**
     * 构造HTTP服务器处理器
     * 
     * @param router 路由器
     * @param enableCors 是否启用CORS
     * @param corsOrigin CORS允许的源
     */
    public HttpServerHandler(Router router, boolean enableCors, String corsOrigin) {
        this.router = router;
        this.enableCors = enableCors;
        this.corsOrigin = corsOrigin;
    }
    
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest nettyRequest) throws Exception {
        // 记录请求日志
        logger.info("Received {} request: {}", nettyRequest.method(), nettyRequest.uri());
        
        // 创建响应对象
        HttpResponse response = new HttpResponse(ctx);
        
        // 处理CORS预检请求
        if (enableCors && nettyRequest.method() == HttpMethod.OPTIONS) {
            handleCorsPreflightRequest(response);
            return;
        }
        
        // 添加CORS头部
        if (enableCors) {
            addCorsHeaders(response);
        }
        
        try {
            // 解析请求体
            String body = "";
            if (nettyRequest.content().isReadable()) {
                ByteBuf content = nettyRequest.content();
                body = content.toString(CharsetUtil.UTF_8);
            }
            
            // 创建请求对象
            HttpRequest request = new HttpRequest(nettyRequest, body);
            
            // 路由请求
            boolean handled = router.route(request, response);
            
            if (!handled) {
                // 没有找到匹配的路由
                response.notFound("Route not found: " + request.getMethod() + " " + request.getPath());
            }
            
            // 如果响应还没有发送，则发送
            if (!response.isSent()) {
                response.send();
            }
            
        } catch (Exception e) {
            logger.error("Error processing request: {}", e.getMessage(), e);
            if (!response.isSent()) {
                response.internalServerError("Internal server error").send();
            }
        }
    }
    
    /**
     * 处理CORS预检请求
     * 
     * @param response HTTP响应
     */
    private void handleCorsPreflightRequest(HttpResponse response) {
        response.status(HttpResponseStatus.OK)
                .setHeader("Access-Control-Allow-Origin", corsOrigin)
                .setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, PATCH, OPTIONS")
                .setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With")
                .setHeader("Access-Control-Max-Age", "86400")
                .send();
    }
    
    /**
     * 添加CORS头部
     * 
     * @param response HTTP响应
     */
    private void addCorsHeaders(HttpResponse response) {
        response.setHeader("Access-Control-Allow-Origin", corsOrigin)
                .setHeader("Access-Control-Allow-Credentials", "true")
                .setHeader("Access-Control-Expose-Headers", "Content-Length, Content-Type");
    }
    
    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) {
        ctx.flush();
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        logger.error("Exception caught in HTTP handler", cause);
        
        // 尝试发送错误响应
        try {
            HttpResponse response = new HttpResponse(ctx);
            if (!response.isSent()) {
                response.internalServerError("Internal server error").send();
            }
        } catch (Exception e) {
            logger.error("Failed to send error response", e);
        } finally {
            ctx.close();
        }
    }
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        logger.debug("Channel active: {}", ctx.channel().remoteAddress());
        super.channelActive(ctx);
    }
    
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        logger.debug("Channel inactive: {}", ctx.channel().remoteAddress());
        super.channelInactive(ctx);
    }
}