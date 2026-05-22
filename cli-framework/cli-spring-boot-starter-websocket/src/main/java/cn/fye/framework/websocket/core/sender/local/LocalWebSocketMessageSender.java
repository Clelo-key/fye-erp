package cn.fye.framework.websocket.core.sender.local;

import cn.fye.framework.websocket.core.sender.AbstractWebSocketMessageSender;
import cn.fye.framework.websocket.core.sender.WebSocketMessageSender;
import cn.fye.framework.websocket.core.session.WebSocketSessionManager;

/**
 * 本地的 {@link WebSocketMessageSender} 实现类
 *
 * 注意：仅仅适合单机场景！！！
 *
 * @author 开源
 */
public class LocalWebSocketMessageSender extends AbstractWebSocketMessageSender {

    public LocalWebSocketMessageSender(WebSocketSessionManager sessionManager) {
        super(sessionManager);
    }

}
