package com.domino.realtime;

import com.domino.dto.ServerEvent;

public interface ClientConnection {

    String id();

    void send(ServerEvent event);

    void close(int code, String reason);

    boolean isOpen();
}
