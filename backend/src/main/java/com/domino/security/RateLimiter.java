package com.domino.security;

import com.domino.config.DominoProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component
public final class RateLimiter {

    private final int maxMessages;
    private final long windowMillis;
    private final ConcurrentHashMap<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Autowired
    public RateLimiter(DominoProperties properties) {
        this(properties.getRateLimit().getMaxMessages(), properties.getRateLimit().getWindowMillis());
    }

    public RateLimiter(int maxMessages, long windowMillis) {
        this.maxMessages = maxMessages;
        this.windowMillis = windowMillis;
    }

    public boolean allow(String key) {
        long now = System.currentTimeMillis();
        Deque<Long> window = hits.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > windowMillis) {
                window.removeFirst();
            }
            if (window.size() >= maxMessages) {
                return false;
            }
            window.addLast(now);
            return true;
        }
    }

    public void forget(String key) {
        hits.remove(key);
    }
}
