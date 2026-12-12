export class DominoSocket {
    constructor({ onStatus, onEvent }) {
        this.onStatus = onStatus;
        this.onEvent = onEvent;
        this.ws = null;
        this.retryMs = 1000;
        this.reconnectTimer = null;
        this.closedByApp = false;
    }

    connect() {
        if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
            return;
        }
        this.closedByApp = false;
        const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const url = `${proto}//${window.location.host}/domino/ws`;
        this.onStatus('connecting');

        const socket = new WebSocket(url);
        this.ws = socket;

        socket.addEventListener('open', () => {
            this.retryMs = 1000;
            this.onStatus('open');
        });

        socket.addEventListener('message', (msg) => {
            try {
                const event = JSON.parse(msg.data);
                this.onEvent(event);
            } catch {
                // Ignore malformed payload
            }
        });

        socket.addEventListener('close', () => {
            this.ws = null;
            this.onStatus('closed');
            if (!this.closedByApp) {
                this.scheduleReconnect();
            }
        });

        socket.addEventListener('error', () => {
            if (socket.readyState === WebSocket.OPEN) {
                socket.close();
            }
        });
    }

    scheduleReconnect() {
        if (this.reconnectTimer) {
            return;
        }
        const delay = this.retryMs;
        this.retryMs = Math.min(this.retryMs * 2, 8000);
        this.reconnectTimer = window.setTimeout(() => {
            this.reconnectTimer = null;
            this.connect();
        }, delay);
    }

    isOpen() {
        return this.ws !== null && this.ws.readyState === WebSocket.OPEN;
    }

    send(payload) {
        if (!this.isOpen()) {
            return false;
        }
        this.ws.send(JSON.stringify(payload));
        return true;
    }
}
