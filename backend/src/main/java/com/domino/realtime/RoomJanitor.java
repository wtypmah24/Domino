package com.domino.realtime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RoomJanitor {

    private final RoomService roomService;

    public RoomJanitor(RoomService roomService) {
        this.roomService = roomService;
    }

    @Scheduled(fixedDelay = 10_000L)
    public void sweep() {
        roomService.sweepExpired();
    }
}
