import {
    applyStaticTranslations,
    formatGameStatus,
    formatRoundSummary,
    getLang,
    setLang,
    t,
    translateServerError,
} from './i18n.js';
import { renderChainTile, renderHandTile, renderMiniTile } from './tiles.js';
import { DominoSocket } from './ws.js';

const SESSION_KEY = 'kozel_active_session';
const NICKNAME_KEY = 'kozel_nickname';

const els = {
    wsPill: document.getElementById('ws-status-pill'),
    langButtons: Array.from(document.querySelectorAll('.lang-btn')),
    toasts: document.getElementById('toast-container'),

    screenHome: document.getElementById('screen-home'),
    screenLobby: document.getElementById('screen-lobby'),
    screenTable: document.getElementById('screen-table'),

    resumeBanner: document.getElementById('resume-banner'),
    resumeDetails: document.getElementById('resume-details'),
    resumeBtn: document.getElementById('resume-btn'),
    dismissResumeBtn: document.getElementById('dismiss-resume-btn'),

    nicknameInput: document.getElementById('nickname-input'),
    roomCodeInput: document.getElementById('room-code-input'),
    createRoomBtn: document.getElementById('create-room-btn'),
    joinRoomBtn: document.getElementById('join-room-btn'),
    segButtons: Array.from(document.querySelectorAll('.seg-btn')),

    lobbyRoomCode: document.getElementById('lobby-room-code'),
    copyCodeBtn: document.getElementById('copy-code-btn'),
    copyLinkBtn: document.getElementById('copy-link-btn'),
    lobbySeatCount: document.getElementById('lobby-seat-count'),
    lobbyStatusText: document.getElementById('lobby-status-text'),
    lobbyPlayersList: document.getElementById('lobby-players-list'),
    leaveLobbyBtn: document.getElementById('leave-lobby-btn'),
    startGameBtn: document.getElementById('start-game-btn'),
    lobbyGuestHint: document.getElementById('lobby-guest-hint'),

    tableRoomCode: document.getElementById('table-room-code'),
    boneyardCount: document.getElementById('boneyard-count'),
    goatThresholdVal: document.getElementById('goat-threshold-val'),
    leaveTableBtn: document.getElementById('leave-table-btn'),
    opponentsRow: document.getElementById('opponents-row'),
    turnBanner: document.getElementById('turn-banner'),
    turnStatusText: document.getElementById('turn-status-text'),

    dropLeftBtn: document.getElementById('drop-left-btn'),
    leftEndBadge: document.getElementById('left-end-badge'),
    dropRightBtn: document.getElementById('drop-right-btn'),
    rightEndBadge: document.getElementById('right-end-badge'),
    leftEndText: document.getElementById('left-end-text'),
    rightEndText: document.getElementById('right-end-text'),
    chainScroll: document.getElementById('chain-scroll'),
    chainTrack: document.getElementById('chain-track'),
    dropCenterBtn: document.getElementById('drop-center-btn'),

    roundSummaryCard: document.getElementById('round-summary-card'),
    roundReasonBadge: document.getElementById('round-reason-badge'),
    roundSummaryTitle: document.getElementById('round-summary-title'),
    roundScoreboard: document.getElementById('round-scoreboard'),
    nextRoundBtn: document.getElementById('next-round-btn'),
    nextRoundWait: document.getElementById('next-round-wait'),

    selfName: document.getElementById('self-name'),
    selfHostBadge: document.getElementById('self-host-badge'),
    selfGoatBadge: document.getElementById('self-goat-badge'),
    selfPointsVal: document.getElementById('self-points-val'),
    selfHandCount: document.getElementById('self-hand-count'),

    placeOpenBtn: document.getElementById('place-open-btn'),
    placeLeftBtn: document.getElementById('place-left-btn'),
    placeRightBtn: document.getElementById('place-right-btn'),
    drawBtn: document.getElementById('draw-btn'),
    passBtn: document.getElementById('pass-btn'),
    handTiles: document.getElementById('hand-tiles'),

    rulesModal: document.getElementById('rules-modal'),
    rulesOpenBtn: document.getElementById('rules-open-btn'),
    rulesCloseBtn: document.getElementById('rules-close-btn'),
    rulesBackdrop: document.getElementById('rules-backdrop'),
};

const appState = {
    maxPlayers: 4,
    wsStatus: 'connecting',
    game: null,
    selectedTileId: null,
    lastChainLength: 0,
    lastChainLeftId: null,
    lastChainRightId: null,
    autoReconnecting: false,
};

function loadSavedSession() {
    try {
        const raw = window.sessionStorage.getItem(SESSION_KEY);
        return raw ? JSON.parse(raw) : null;
    } catch {
        return null;
    }
}

function saveSession(roomCode, rejoinToken) {
    try {
        window.sessionStorage.setItem(SESSION_KEY, JSON.stringify({ roomCode, rejoinToken }));
    } catch {
        // Ignore storage errors
    }
}

function clearSavedSession() {
    try {
        window.sessionStorage.removeItem(SESSION_KEY);
    } catch {
        // Ignore storage errors
    }
}

function showToast(text, isError = false) {
    const toast = document.createElement('div');
    toast.className = `toast${isError ? ' toast-error' : ''}`;
    toast.textContent = text;
    els.toasts.appendChild(toast);
    window.setTimeout(() => {
        toast.remove();
    }, 3600);
}

function renderWsStatus() {
    if (appState.wsStatus === 'open') {
        els.wsPill.textContent = t('ws.connected');
        els.wsPill.className = 'pill pill-ok';
    } else if (appState.wsStatus === 'connecting') {
        els.wsPill.textContent = t('ws.connecting');
        els.wsPill.className = 'pill pill-warn';
    } else {
        els.wsPill.textContent = t('ws.reconnecting');
        els.wsPill.className = 'pill pill-warn';
    }
}

function applyLanguage() {
    const lang = getLang();
    els.langButtons.forEach((btn) => {
        const isActive = btn.dataset.lang === lang;
        btn.classList.toggle('active', isActive);
        btn.setAttribute('aria-pressed', String(isActive));
    });
    applyStaticTranslations();
    renderWsStatus();
    render();
}

const socket = new DominoSocket({
    onStatus(status) {
        appState.wsStatus = status;
        renderWsStatus();
        if (status === 'open') {
            const saved = loadSavedSession();
            if (saved && saved.roomCode && saved.rejoinToken) {
                appState.autoReconnecting = true;
                socket.send({
                    type: 'RECONNECT',
                    roomCode: saved.roomCode,
                    rejoinToken: saved.rejoinToken,
                });
            }
        }
        renderResumeBanner();
    },

    onEvent(event) {
        if (event.type === 'ERROR') {
            const silentCodes = new Set(['ROOM_NOT_FOUND', 'RECONNECT_FAILED']);
            if (appState.autoReconnecting && silentCodes.has(event.code)) {
                appState.autoReconnecting = false;
                clearSavedSession();
                renderResumeBanner();
                return;
            }
            appState.autoReconnecting = false;
            showToast(translateServerError(event.code, event.message), true);
            return;
        }

        appState.autoReconnecting = false;

        if (event.type === 'PLAYER_LEFT' && !event.state) {
            clearSavedSession();
            appState.game = null;
            appState.selectedTileId = null;
            render();
            showToast(t('toast.leftRoom'));
            return;
        }

        if (event.rejoinToken && event.state?.roomCode) {
            saveSession(event.state.roomCode, event.rejoinToken);
        }

        if (event.type === 'TILE_DRAWN' && event.drawnTile) {
            showToast(t('toast.drewTile', { a: event.drawnTile.a, b: event.drawnTile.b }));
        } else if (event.type === 'PLAYER_DISCONNECTED' && event.state) {
            const who = findPlayerName(event.state, event.actorPlayerId);
            if (who) {
                showToast(t('toast.disconnected', { name: who }));
            }
        } else if (event.type === 'PLAYER_RECONNECTED' && event.state && event.actorPlayerId !== event.state.yourPlayerId) {
            const who = findPlayerName(event.state, event.actorPlayerId);
            if (who) {
                showToast(t('toast.reconnected', { name: who }));
            }
        }

        if (event.state) {
            appState.game = event.state;
            // Clear tile selection if selected tile is no longer in hand or no longer playable
            if (appState.selectedTileId !== null) {
                const stillPlayable = (event.state.actions?.moves || [])
                    .some((m) => m.tileId === appState.selectedTileId);
                if (!stillPlayable) {
                    appState.selectedTileId = null;
                }
            }
            render();
        }
    },
});

function findPlayerName(game, playerId) {
    const found = (game.players || []).find((p) => p.playerId === playerId);
    return found ? found.nickname : null;
}

function sendOrWarn(payload) {
    if (!socket.send(payload)) {
        showToast(t('toast.notConnected'), true);
    }
}

function currentNickname() {
    const raw = els.nicknameInput.value.trim();
    if (raw) {
        try {
            window.localStorage.setItem(NICKNAME_KEY, raw);
        } catch {
            // Ignore
        }
    }
    return raw;
}

function renderResumeBanner() {
    const saved = loadSavedSession();
    if (!appState.game && saved && saved.roomCode && saved.rejoinToken) {
        els.resumeDetails.textContent = t('resume.detailsRoom', { roomCode: saved.roomCode });
        els.resumeBanner.classList.remove('hidden');
    } else {
        els.resumeBanner.classList.add('hidden');
    }
}

function render() {
    const game = appState.game;
    if (!game) {
        els.screenHome.classList.remove('hidden');
        els.screenLobby.classList.add('hidden');
        els.screenTable.classList.add('hidden');
        renderResumeBanner();
        return;
    }

    if (game.phase === 'LOBBY') {
        els.screenHome.classList.add('hidden');
        els.screenLobby.classList.remove('hidden');
        els.screenTable.classList.add('hidden');
        renderLobby(game);
        return;
    }

    els.screenHome.classList.add('hidden');
    els.screenLobby.classList.add('hidden');
    els.screenTable.classList.remove('hidden');
    renderTable(game);
}

function renderLobby(game) {
    els.lobbyRoomCode.textContent = game.roomCode;
    els.lobbySeatCount.textContent = `${game.players.length} / ${game.maxPlayers}`;
    els.lobbyStatusText.textContent = formatGameStatus(game);

    els.lobbyPlayersList.innerHTML = '';
    for (const player of game.players) {
        const li = document.createElement('li');
        li.className = 'lobby-player-item';

        const left = document.createElement('div');
        left.className = 'lobby-player-main';

        const seat = document.createElement('span');
        seat.className = 'seat-pill';
        seat.textContent = String(player.seat + 1);
        left.appendChild(seat);

        const name = document.createElement('strong');
        name.textContent = player.nickname + (player.playerId === game.yourPlayerId ? t('badge.youSuffix') : '');
        left.appendChild(name);

        if (player.host) {
            const hostBadge = document.createElement('span');
            hostBadge.className = 'badge badge-gold';
            hostBadge.textContent = t('badge.host');
            left.appendChild(hostBadge);
        }

        const status = document.createElement('span');
        status.className = `badge ${player.connected ? 'badge-ok' : 'badge-away'}`;
        status.textContent = player.connected ? t('badge.online') : t('badge.reconnecting');

        li.appendChild(left);
        li.appendChild(status);
        els.lobbyPlayersList.appendChild(li);
    }

    if (game.youAreHost) {
        els.startGameBtn.classList.remove('hidden');
        els.startGameBtn.disabled = !game.actions?.canStart;
        els.lobbyGuestHint.classList.add('hidden');
    } else {
        els.startGameBtn.classList.add('hidden');
        els.lobbyGuestHint.classList.remove('hidden');
    }
}

function renderTable(game) {
    els.tableRoomCode.textContent = game.roomCode;
    els.boneyardCount.textContent = String(game.boneyardCount);
    els.goatThresholdVal.textContent = String(game.goatThreshold);

    const self = game.players.find((p) => p.playerId === game.yourPlayerId);
    const opponents = game.players.filter((p) => p.playerId !== game.yourPlayerId);
    const goatSet = new Set(game.goatPlayerIds || []);

    // Opponents
    els.opponentsRow.innerHTML = '';
    for (const opp of opponents) {
        const card = document.createElement('article');
        const isCurrent = game.phase === 'PLAYING' && game.currentPlayerId === opp.playerId;
        card.className = `opponent-card${isCurrent ? ' active-turn' : ''}${opp.abandoned ? ' abandoned' : ''}`;

        const top = document.createElement('div');
        top.className = 'opponent-top';

        const name = document.createElement('span');
        name.className = 'opponent-name';
        name.textContent = opp.nickname;
        top.appendChild(name);

        const stateBadge = document.createElement('span');
        if (opp.abandoned) {
            stateBadge.className = 'badge badge-danger';
            stateBadge.textContent = t('badge.left');
        } else if (goatSet.has(opp.playerId)) {
            stateBadge.className = 'badge badge-danger';
            stateBadge.textContent = t('badge.kozel');
        } else if (!opp.connected) {
            stateBadge.className = 'badge badge-away';
            stateBadge.textContent = t('badge.away');
        } else if (isCurrent) {
            stateBadge.className = 'badge badge-gold';
            stateBadge.textContent = t('badge.turn');
        } else {
            stateBadge.className = 'badge badge-ok';
            stateBadge.textContent = t('badge.online');
        }
        top.appendChild(stateBadge);

        const stats = document.createElement('div');
        stats.className = 'opponent-stats';

        const tilesCount = document.createElement('span');
        tilesCount.textContent = t('opponent.tiles', { count: opp.handSize });
        const pts = document.createElement('span');
        pts.textContent = t('opponent.score', { points: opp.matchPoints });
        stats.appendChild(tilesCount);
        stats.appendChild(pts);

        card.appendChild(top);
        card.appendChild(stats);
        els.opponentsRow.appendChild(card);
    }

    // Turn banner
    els.turnStatusText.textContent = formatGameStatus(game);
    els.turnBanner.className = 'turn-banner';
    if (game.turnPaused) {
        els.turnBanner.classList.add('paused');
    } else if (game.yourTurn) {
        els.turnBanner.classList.add('your-turn');
    }

    // Chain ends readout
    const chain = game.chain || [];
    els.leftEndText.textContent = game.leftEnd !== undefined && game.leftEnd !== null ? String(game.leftEnd) : '—';
    els.rightEndText.textContent = game.rightEnd !== undefined && game.rightEnd !== null ? String(game.rightEnd) : '—';

    // Determine new end animation
    const firstId = chain.length > 0 ? chain[0].tileId : null;
    const lastId = chain.length > 0 ? chain[chain.length - 1].tileId : null;
    const grewLeft = chain.length > appState.lastChainLength && firstId !== appState.lastChainLeftId;
    const grewRight = chain.length > appState.lastChainLength && lastId !== appState.lastChainRightId;

    els.chainTrack.innerHTML = '';
    chain.forEach((placed, idx) => {
        const shouldAnimate = (idx === 0 && grewLeft) || (idx === chain.length - 1 && grewRight) || (chain.length === 1 && appState.lastChainLength === 0);
        els.chainTrack.appendChild(renderChainTile(placed, shouldAnimate));
    });

    if (grewRight) {
        els.chainScroll.scrollLeft = els.chainScroll.scrollWidth;
    } else if (grewLeft) {
        els.chainScroll.scrollLeft = 0;
    }

    appState.lastChainLength = chain.length;
    appState.lastChainLeftId = firstId;
    appState.lastChainRightId = lastId;

    // Self metadata
    if (self) {
        els.selfName.textContent = self.nickname;
        els.selfPointsVal.textContent = String(self.matchPoints);
        els.selfHostBadge.classList.toggle('hidden', !self.host);
        els.selfGoatBadge.classList.toggle('hidden', !goatSet.has(self.playerId));
    }
    const hand = game.yourHand || [];
    els.selfHandCount.textContent = String(hand.length);

    // Legal moves map: tileId -> Set(null | 'LEFT' | 'RIGHT')
    const movesByTile = new Map();
    for (const m of game.actions?.moves || []) {
        if (!movesByTile.has(m.tileId)) {
            movesByTile.set(m.tileId, new Set());
        }
        movesByTile.get(m.tileId).add(m.end || 'OPEN');
    }

    const selectedMoves = appState.selectedTileId !== null ? movesByTile.get(appState.selectedTileId) : null;
    const showOpenDrop = Boolean(game.yourTurn && selectedMoves && selectedMoves.has('OPEN'));
    const showLeftDrop = Boolean(game.yourTurn && selectedMoves && selectedMoves.has('LEFT'));
    const showRightDrop = Boolean(game.yourTurn && selectedMoves && selectedMoves.has('RIGHT'));

    els.dropCenterBtn.classList.toggle('hidden', chain.length > 0 || !showOpenDrop);
    els.dropLeftBtn.classList.toggle('hidden', !showLeftDrop);
    els.dropRightBtn.classList.toggle('hidden', !showRightDrop);
    els.leftEndBadge.textContent = game.leftEnd !== undefined && game.leftEnd !== null ? String(game.leftEnd) : '-';
    els.rightEndBadge.textContent = game.rightEnd !== undefined && game.rightEnd !== null ? String(game.rightEnd) : '-';

    els.placeOpenBtn.classList.toggle('hidden', !showOpenDrop);
    els.placeLeftBtn.classList.toggle('hidden', !showLeftDrop);
    els.placeRightBtn.classList.toggle('hidden', !showRightDrop);
    els.drawBtn.classList.toggle('hidden', !game.actions?.canDraw);
    els.passBtn.classList.toggle('hidden', !game.actions?.canPass);

    // Hand tiles
    els.handTiles.innerHTML = '';
    for (const tile of hand) {
        const tileMoves = movesByTile.get(tile.id);
        const isPlayable = Boolean(game.yourTurn && tileMoves && tileMoves.size > 0);
        const isSelected = appState.selectedTileId === tile.id;

        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = `hand-tile-btn${isPlayable ? ' playable' : ''}${isSelected ? ' selected' : ''}${game.yourTurn && !isPlayable ? ' unplayable' : ''}`;
        btn.disabled = !isPlayable;
        btn.appendChild(renderHandTile(tile));

        if (isPlayable) {
            btn.addEventListener('click', () => onHandTileClick(tile.id, tileMoves));
        }
        els.handTiles.appendChild(btn);
    }

    // Round summary card
    if (game.phase === 'FINISHED' && game.round) {
        els.roundSummaryCard.classList.remove('hidden');
        renderRoundSummary(game, goatSet);
    } else {
        els.roundSummaryCard.classList.add('hidden');
    }
}

function onHandTileClick(tileId, tileMoves) {
    if (appState.selectedTileId === tileId) {
        // Second click on selected tile auto-places if only 1 legal move
        if (tileMoves.size === 1) {
            const only = Array.from(tileMoves)[0];
            playSelected(only === 'OPEN' ? null : only);
            return;
        }
        appState.selectedTileId = null;
        render();
        return;
    }
    appState.selectedTileId = tileId;
    render();
}

function playSelected(end) {
    if (appState.selectedTileId === null) {
        return;
    }
    sendOrWarn({
        type: 'PLAY_TILE',
        tileId: appState.selectedTileId,
        end,
    });
    appState.selectedTileId = null;
}

function renderRoundSummary(game, goatSet) {
    const round = game.round;
    els.roundReasonBadge.textContent = round.reason === 'EMPTY_HAND'
        ? t('round.reasonEmpty')
        : t('round.reasonBlocked');
    els.roundSummaryTitle.textContent = formatRoundSummary(game);

    if (game.youAreHost) {
        els.nextRoundBtn.classList.remove('hidden');
        els.nextRoundBtn.disabled = !game.actions?.canStart;
        els.nextRoundBtn.textContent = game.matchOver ? t('round.startNewMatch') : t('round.nextRound');
        els.nextRoundWait.classList.add('hidden');
    } else {
        els.nextRoundBtn.classList.add('hidden');
        els.nextRoundWait.classList.remove('hidden');
        els.nextRoundWait.textContent = game.matchOver
            ? t('round.waitNewMatch')
            : t('round.waitNextRound');
    }

    const winners = new Set(round.winnerIds || []);
    const revealedById = new Map((game.revealedHands || []).map((rh) => [rh.playerId, rh]));

    els.roundScoreboard.innerHTML = '';
    for (const player of game.players) {
        const isWinner = winners.has(player.playerId);
        const isGoat = goatSet.has(player.playerId);
        const revealed = revealedById.get(player.playerId);
        const delta = (round.pointsAwarded || {})[player.playerId] ?? 0;

        const row = document.createElement('div');
        row.className = `score-row${isWinner ? ' is-winner' : ''}${isGoat ? ' is-goat' : ''}`;

        const top = document.createElement('div');
        top.className = 'score-row-top';

        const name = document.createElement('strong');
        name.textContent = player.nickname + (player.playerId === game.yourPlayerId ? t('badge.youSuffix') : '');
        top.appendChild(name);

        if (isGoat) {
            const b = document.createElement('span');
            b.className = 'badge badge-danger';
            b.textContent = t('badge.kozel');
            top.appendChild(b);
        } else if (isWinner) {
            const b = document.createElement('span');
            b.className = 'badge badge-ok';
            b.textContent = round.tie ? t('round.tie') : t('round.winner');
            top.appendChild(b);
        }

        const nums = document.createElement('div');
        nums.className = 'score-row-numbers';
        const pipText = document.createElement('span');
        pipText.textContent = t('round.handPips', { pips: revealed ? revealed.pips : 0, delta });
        const totalText = document.createElement('span');
        totalText.textContent = t('round.matchScore', { points: player.matchPoints, threshold: game.goatThreshold });
        nums.appendChild(pipText);
        nums.appendChild(totalText);

        row.appendChild(top);
        row.appendChild(nums);

        if (revealed && revealed.tiles && revealed.tiles.length > 0) {
            const tilesWrap = document.createElement('div');
            tilesWrap.className = 'revealed-tiles-wrap';
            for (const tile of revealed.tiles) {
                tilesWrap.appendChild(renderMiniTile(tile));
            }
            row.appendChild(tilesWrap);
        }

        els.roundScoreboard.appendChild(row);
    }
}

// Event bindings
els.langButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
        if (setLang(btn.dataset.lang)) {
            applyLanguage();
        }
    });
});

els.segButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
        els.segButtons.forEach((b) => b.classList.remove('active'));
        btn.classList.add('active');
        appState.maxPlayers = Number(btn.dataset.players || '4');
    });
});

els.createRoomBtn.addEventListener('click', () => {
    const nickname = currentNickname();
    if (!nickname) {
        showToast(t('toast.enterNickname'), true);
        els.nicknameInput.focus();
        return;
    }
    sendOrWarn({
        type: 'CREATE_ROOM',
        nickname,
        maxPlayers: appState.maxPlayers,
    });
});

els.joinRoomBtn.addEventListener('click', () => {
    const nickname = currentNickname();
    const roomCode = els.roomCodeInput.value.trim().toUpperCase();
    if (!nickname) {
        showToast(t('toast.enterNickname'), true);
        els.nicknameInput.focus();
        return;
    }
    if (!roomCode) {
        showToast(t('toast.enterRoomCode'), true);
        els.roomCodeInput.focus();
        return;
    }
    sendOrWarn({
        type: 'JOIN_ROOM',
        nickname,
        roomCode,
    });
});

els.roomCodeInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
        els.joinRoomBtn.click();
    }
});

els.resumeBtn.addEventListener('click', () => {
    const saved = loadSavedSession();
    if (!saved) {
        return;
    }
    sendOrWarn({
        type: 'RECONNECT',
        roomCode: saved.roomCode,
        rejoinToken: saved.rejoinToken,
    });
});

els.dismissResumeBtn.addEventListener('click', () => {
    clearSavedSession();
    renderResumeBanner();
});

els.copyCodeBtn.addEventListener('click', async () => {
    const code = appState.game?.roomCode;
    if (!code) return;
    try {
        await navigator.clipboard.writeText(code);
        showToast(t('toast.copiedCode', { code }));
    } catch {
        showToast(t('toast.roomCodeFallback', { code }));
    }
});

els.copyLinkBtn.addEventListener('click', async () => {
    const code = appState.game?.roomCode;
    if (!code) return;
    const invite = `${window.location.origin}/domino/?room=${encodeURIComponent(code)}`;
    try {
        await navigator.clipboard.writeText(invite);
        showToast(t('toast.copiedLink'));
    } catch {
        showToast(invite);
    }
});

els.startGameBtn.addEventListener('click', () => sendOrWarn({ type: 'START_GAME' }));
els.nextRoundBtn.addEventListener('click', () => sendOrWarn({ type: 'START_GAME' }));
els.leaveLobbyBtn.addEventListener('click', () => sendOrWarn({ type: 'LEAVE_ROOM' }));
els.leaveTableBtn.addEventListener('click', () => sendOrWarn({ type: 'LEAVE_ROOM' }));

els.dropCenterBtn.addEventListener('click', () => playSelected(null));
els.placeOpenBtn.addEventListener('click', () => playSelected(null));
els.dropLeftBtn.addEventListener('click', () => playSelected('LEFT'));
els.placeLeftBtn.addEventListener('click', () => playSelected('LEFT'));
els.dropRightBtn.addEventListener('click', () => playSelected('RIGHT'));
els.placeRightBtn.addEventListener('click', () => playSelected('RIGHT'));
els.drawBtn.addEventListener('click', () => sendOrWarn({ type: 'DRAW_TILE' }));
els.passBtn.addEventListener('click', () => sendOrWarn({ type: 'PASS_TURN' }));

function toggleRules(open) {
    els.rulesModal.classList.toggle('hidden', !open);
}

els.rulesOpenBtn.addEventListener('click', () => toggleRules(true));
els.rulesCloseBtn.addEventListener('click', () => toggleRules(false));
els.rulesBackdrop.addEventListener('click', () => toggleRules(false));

// Initialize inputs from query param & saved nickname
(() => {
    const params = new URLSearchParams(window.location.search);
    const roomParam = params.get('room');
    if (roomParam) {
        els.roomCodeInput.value = roomParam.trim().toUpperCase();
    }
    try {
        const savedNick = window.localStorage.getItem(NICKNAME_KEY);
        if (savedNick) {
            els.nicknameInput.value = savedNick;
        }
    } catch {
        // Ignore
    }
    applyLanguage();
    socket.connect();
})();
