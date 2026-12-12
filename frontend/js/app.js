import {
    applyStaticTranslations,
    formatGameStatus,
    formatRoundSummary,
    getLang,
    setLang,
    t,
    translateServerError,
} from './i18n.js';
import {
    computeBoardLayout,
    renderBoardTile,
    renderHandTile,
    renderMiniTile,
} from './tiles.js';
import { DominoSocket } from './ws.js';

const SESSION_KEY = 'kozel_active_session';
const NICKNAME_KEY = 'kozel_nickname';
const DRAG_THRESHOLD_PX = 8;
const BOARD_TURN_THRESHOLD_PX = 28;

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

    feltTable: document.getElementById('felt-table'),
    leftEndText: document.getElementById('left-end-text'),
    rightEndText: document.getElementById('right-end-text'),
    chainScroll: document.getElementById('chain-scroll'),
    chainTrack: document.getElementById('chain-track'),
    dropCenterBtn: document.getElementById('drop-center-btn'),
    boardEmptyHint: document.getElementById('board-empty-hint'),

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

    handActionHint: document.getElementById('hand-action-hint'),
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
    draggingTileId: null,
    lastChainLength: 0,
    lastChainLeftId: null,
    lastChainRightId: null,
    autoReconnecting: false,
    boardSnake: {
        horizontalDir: 1,
        verticalDir: 1,
        offsetX: 0,
    },
};

// Render caches to avoid unnecessary DOM rebuilding
const renderCache = {
    opponentsKey: null,
    handKey: null,
    handButtonsById: new Map(),
    boardTilesById: new Map(),
    lastBoardWidth: 0,
    lastChainKey: null,
    lastLayout: null,
    leftDropEl: null,
    rightDropEl: null,
    movesByTile: new Map(),
};

let activeDrag = null;
let boardDrag = null;
let suppressClickUntil = 0;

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
    renderCache.opponentsKey = null;
    renderCache.handKey = null;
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
            cancelActiveDrag();
            clearSavedSession();
            appState.game = null;
            appState.selectedTileId = null;
            resetTableCaches();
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
            if (appState.selectedTileId !== null) {
                const stillPlayable = (event.state.actions?.moves || [])
                    .some((m) => m.tileId === appState.selectedTileId);
                if (!stillPlayable) {
                    appState.selectedTileId = null;
                }
            }
            if (appState.draggingTileId !== null) {
                const stillDraggable = (event.state.actions?.moves || [])
                    .some((m) => m.tileId === appState.draggingTileId);
                if (!stillDraggable) {
                    cancelActiveDrag();
                }
            }
            render();
        }
    },
});

function resetTableCaches() {
    cancelBoardDrag();
    appState.boardSnake.offsetX = 0;
    renderCache.opponentsKey = null;
    renderCache.handKey = null;
    renderCache.handButtonsById.clear();
    renderCache.boardTilesById.clear();
    renderCache.lastBoardWidth = 0;
    renderCache.lastChainKey = null;
    renderCache.lastLayout = null;
    renderCache.movesByTile.clear();
    if (renderCache.leftDropEl) {
        renderCache.leftDropEl.remove();
        renderCache.leftDropEl = null;
    }
    if (renderCache.rightDropEl) {
        renderCache.rightDropEl.remove();
        renderCache.rightDropEl = null;
    }
    els.chainTrack.innerHTML = '';
    els.opponentsRow.innerHTML = '';
    els.handTiles.innerHTML = '';
}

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

function formatOpponentTileWord(count) {
    const lang = getLang();
    if (lang === 'uk') {
        const abs = Math.abs(count);
        const mod10 = abs % 10;
        const mod100 = abs % 100;
        if (mod10 === 1 && mod100 !== 11) return 'кістка';
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return 'кістки';
        return 'кісток';
    }
    return count === 1 ? t('opponent.tileSingular') : t('opponent.tilesLabel');
}

function renderOpponents(game, opponents, goatSet) {
    const lang = getLang();
    const key = [
        lang,
        game.phase,
        game.currentPlayerId || '',
        opponents.map((opp) => `${opp.playerId}:${opp.nickname}:${opp.handSize}:${opp.matchPoints}:${opp.connected}:${opp.abandoned}:${goatSet.has(opp.playerId)}`).join('|'),
    ].join('::');

    if (renderCache.opponentsKey === key) {
        return;
    }
    renderCache.opponentsKey = key;

    els.opponentsRow.dataset.count = String(opponents.length);
    els.opponentsRow.innerHTML = '';

    for (const opp of opponents) {
        const card = document.createElement('article');
        const isCurrent = game.phase === 'PLAYING' && game.currentPlayerId === opp.playerId;
        card.className = `opponent-card${isCurrent ? ' active-turn' : ''}${opp.abandoned ? ' abandoned' : ''}`;
        card.dataset.playerId = opp.playerId;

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

        const counter = document.createElement('div');
        counter.className = `opponent-tile-counter${opp.handSize === 1 && game.phase === 'PLAYING' ? ' low-tiles' : ''}`;
        counter.setAttribute('aria-label', t('opponent.tiles', { count: opp.handSize }));

        const miniBacks = document.createElement('span');
        miniBacks.className = 'opp-mini-backs';
        miniBacks.setAttribute('aria-hidden', 'true');
        const shownBacks = Math.min(opp.handSize, 6);
        for (let i = 0; i < shownBacks; i++) {
            const pipBack = document.createElement('span');
            pipBack.className = 'opp-mini-back';
            miniBacks.appendChild(pipBack);
        }
        counter.appendChild(miniBacks);

        const countVal = document.createElement('strong');
        countVal.className = 'opp-tile-count-val';
        countVal.textContent = String(opp.handSize);
        counter.appendChild(countVal);

        const countLabel = document.createElement('span');
        countLabel.className = 'opp-tile-count-label';
        countLabel.textContent = formatOpponentTileWord(opp.handSize);
        counter.appendChild(countLabel);

        const pts = document.createElement('span');
        pts.className = 'opponent-score';
        pts.textContent = t('opponent.score', { points: opp.matchPoints });

        stats.appendChild(counter);
        stats.appendChild(pts);

        card.appendChild(top);
        card.appendChild(stats);
        els.opponentsRow.appendChild(card);
    }
}

function getBoardViewportWidth() {
    const w = els.chainScroll.clientWidth;
    if (w > 0) {
        return Math.max(240, w - 8);
    }
    const tableW = els.feltTable.clientWidth;
    if (tableW > 0) {
        return Math.max(240, tableW - 36);
    }
    return 640;
}

function ensureBoardDropButtons() {
    if (!renderCache.leftDropEl) {
        const leftBtn = document.createElement('button');
        leftBtn.type = 'button';
        leftBtn.id = 'drop-left-zone';
        leftBtn.className = 'board-drop-zone hidden';
        leftBtn.dataset.end = 'LEFT';
        leftBtn.addEventListener('click', () => playSelected('LEFT'));
        renderCache.leftDropEl = leftBtn;
    }
    if (!renderCache.rightDropEl) {
        const rightBtn = document.createElement('button');
        rightBtn.type = 'button';
        rightBtn.id = 'drop-right-zone';
        rightBtn.className = 'board-drop-zone hidden';
        rightBtn.dataset.end = 'RIGHT';
        rightBtn.addEventListener('click', () => playSelected('RIGHT'));
        renderCache.rightDropEl = rightBtn;
    }
    if (renderCache.leftDropEl.parentElement !== els.chainTrack) {
        els.chainTrack.appendChild(renderCache.leftDropEl);
    }
    if (renderCache.rightDropEl.parentElement !== els.chainTrack) {
        els.chainTrack.appendChild(renderCache.rightDropEl);
    }
}

function renderBoardChain(game, forceRelayout = false) {
    const chain = game.chain || [];
    const boardWidth = getBoardViewportWidth();
    const { horizontalDir, verticalDir, offsetX } = appState.boardSnake;
    const chainKey = `${chain.map((t) => `${t.tileId}:${t.leftValue}:${t.rightValue}`).join('|')}@${horizontalDir}:${verticalDir}:${Math.round(offsetX)}`;

    els.chainScroll.classList.toggle('has-chain', chain.length > 0);

    if (!forceRelayout && renderCache.lastChainKey === chainKey && Math.abs(renderCache.lastBoardWidth - boardWidth) < 2) {
        return;
    }

    const firstId = chain.length > 0 ? chain[0].tileId : null;
    const lastId = chain.length > 0 ? chain[chain.length - 1].tileId : null;
    const grewLeft = chain.length > appState.lastChainLength && firstId !== appState.lastChainLeftId;
    const grewRight = chain.length > appState.lastChainLength && lastId !== appState.lastChainRightId;

    const layout = computeBoardLayout(chain, boardWidth, { horizontalDir, verticalDir, offsetX });
    renderCache.lastChainKey = chainKey;
    renderCache.lastBoardWidth = boardWidth;
    renderCache.lastLayout = layout;

    els.chainTrack.style.setProperty('--board-long', `${layout.L}px`);
    els.chainTrack.style.setProperty('--board-short', `${layout.S}px`);
    els.chainTrack.style.height = `${layout.height}px`;
    els.chainTrack.classList.toggle('hidden', chain.length === 0);

    const activeTileIds = new Set();
    for (let i = 0; i < layout.tiles.length; i++) {
        const item = layout.tiles[i];
        const placed = item.tile;
        activeTileIds.add(placed.tileId);

        const shouldAnimate = (i === 0 && grewLeft)
            || (i === layout.tiles.length - 1 && grewRight)
            || (layout.tiles.length === 1 && appState.lastChainLength === 0);

        const orientSig = `${placed.leftValue}:${placed.rightValue}:${item.orientation}:${item.reversed}`;
        let cached = renderCache.boardTilesById.get(placed.tileId);

        if (!cached || cached.orientSig !== orientSig) {
            if (cached) {
                cached.slot.remove();
            }
            const slot = document.createElement('div');
            slot.className = 'chain-tile-slot';
            slot.dataset.tileId = String(placed.tileId);
            const tileEl = renderBoardTile(placed, item.orientation, item.reversed, shouldAnimate);
            slot.appendChild(tileEl);
            els.chainTrack.appendChild(slot);
            cached = { slot, orientSig };
            renderCache.boardTilesById.set(placed.tileId, cached);
        }

        cached.slot.style.left = `${item.x}px`;
        cached.slot.style.top = `${item.y}px`;
        cached.slot.style.width = `${item.w}px`;
        cached.slot.style.height = `${item.h}px`;
    }

    for (const [tileId, cached] of renderCache.boardTilesById.entries()) {
        if (!activeTileIds.has(tileId)) {
            cached.slot.remove();
            renderCache.boardTilesById.delete(tileId);
        }
    }

    ensureBoardDropButtons();

    if (layout.leftDrop) {
        renderCache.leftDropEl.style.left = `${layout.leftDrop.x}px`;
        renderCache.leftDropEl.style.top = `${layout.leftDrop.y}px`;
        renderCache.leftDropEl.style.width = `${layout.leftDrop.w}px`;
        renderCache.leftDropEl.style.height = `${layout.leftDrop.h}px`;
    }
    if (layout.rightDrop) {
        renderCache.rightDropEl.style.left = `${layout.rightDrop.x}px`;
        renderCache.rightDropEl.style.top = `${layout.rightDrop.y}px`;
        renderCache.rightDropEl.style.width = `${layout.rightDrop.w}px`;
        renderCache.rightDropEl.style.height = `${layout.rightDrop.h}px`;
    }

    appState.lastChainLength = chain.length;
    appState.lastChainLeftId = firstId;
    appState.lastChainRightId = lastId;
}

function getActiveBoardTileId() {
    if (appState.draggingTileId !== null) {
        return appState.draggingTileId;
    }
    return appState.selectedTileId;
}

function updateDropZones(game) {
    const chain = game.chain || [];
    const activeTileId = getActiveBoardTileId();
    const activeMoves = activeTileId !== null ? renderCache.movesByTile.get(activeTileId) : null;

    const allMoves = game.actions?.moves || [];
    const singleOpeningAvailable = chain.length === 0 && game.yourTurn && allMoves.length === 1;

    const showOpenDrop = Boolean(
        chain.length === 0
        && game.yourTurn
        && ((activeMoves && activeMoves.has('OPEN')) || singleOpeningAvailable)
    );
    const showLeftDrop = Boolean(chain.length > 0 && game.yourTurn && activeMoves && activeMoves.has('LEFT'));
    const showRightDrop = Boolean(chain.length > 0 && game.yourTurn && activeMoves && activeMoves.has('RIGHT'));

    els.dropCenterBtn.classList.toggle('hidden', !showOpenDrop);
    els.boardEmptyHint.classList.toggle('hidden', chain.length > 0 || showOpenDrop || game.phase !== 'PLAYING');

    ensureBoardDropButtons();
    renderCache.leftDropEl.classList.toggle('hidden', !showLeftDrop);
    renderCache.rightDropEl.classList.toggle('hidden', !showRightDrop);

    if (showLeftDrop && game.leftEnd !== null && game.leftEnd !== undefined) {
        renderCache.leftDropEl.textContent = String(game.leftEnd);
        renderCache.leftDropEl.setAttribute('aria-label', t('table.dropLeft', { value: game.leftEnd }));
    }
    if (showRightDrop && game.rightEnd !== null && game.rightEnd !== undefined) {
        renderCache.rightDropEl.textContent = String(game.rightEnd);
        renderCache.rightDropEl.setAttribute('aria-label', t('table.dropRight', { value: game.rightEnd }));
    }
}

function updateHandHint(game, movesByTile) {
    if (!game.yourTurn || game.turnPaused || game.phase !== 'PLAYING') {
        els.handActionHint.classList.add('hidden');
        return;
    }
    const chain = game.chain || [];
    const moves = game.actions?.moves || [];
    let hintText = '';

    if (moves.length === 0) {
        if (game.actions?.canDraw) {
            hintText = t('hand.hintDraw');
        } else if (game.actions?.canPass) {
            hintText = t('hand.hintPass');
        }
    } else if (chain.length === 0) {
        hintText = t('hand.hintOpen');
    } else if (appState.selectedTileId !== null) {
        const selectedMoves = movesByTile.get(appState.selectedTileId);
        if (selectedMoves && selectedMoves.size > 1) {
            hintText = t('hand.hintChooseEnd');
        } else {
            hintText = t('hand.hintPlay');
        }
    } else {
        hintText = t('hand.hintPlay');
    }

    if (hintText) {
        els.handActionHint.textContent = hintText;
        els.handActionHint.classList.remove('hidden');
    } else {
        els.handActionHint.classList.add('hidden');
    }
}

function updateHandClasses() {
    for (const [tileId, btn] of renderCache.handButtonsById.entries()) {
        btn.classList.toggle('selected', appState.selectedTileId === tileId);
        btn.classList.toggle('is-dragging', appState.draggingTileId === tileId);
    }
}

function renderHand(game, hand, movesByTile) {
    const lang = getLang();
    const handKey = [
        lang,
        game.yourTurn,
        hand.map((tile) => {
            const m = movesByTile.get(tile.id);
            const mStr = m ? Array.from(m).sort().join(',') : '';
            return `${tile.id}:${tile.a}-${tile.b}:${mStr}`;
        }).join('|'),
    ].join('::');

    if (renderCache.handKey === handKey) {
        updateHandClasses();
        return;
    }
    renderCache.handKey = handKey;
    renderCache.handButtonsById.clear();
    els.handTiles.innerHTML = '';

    for (const tile of hand) {
        const tileMoves = movesByTile.get(tile.id);
        const isPlayable = Boolean(game.yourTurn && tileMoves && tileMoves.size > 0);
        const isSelected = appState.selectedTileId === tile.id;
        const isDragging = appState.draggingTileId === tile.id;

        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = `hand-tile-btn${isPlayable ? ' playable' : ''}${isSelected ? ' selected' : ''}${isDragging ? ' is-dragging' : ''}${game.yourTurn && !isPlayable ? ' unplayable' : ''}`;
        btn.disabled = !isPlayable;
        btn.dataset.tileId = String(tile.id);
        btn.appendChild(renderHandTile(tile));

        if (isPlayable) {
            btn.addEventListener('click', () => {
                if (Date.now() < suppressClickUntil) {
                    return;
                }
                onHandTileClick(tile.id, tileMoves);
            });
            btn.addEventListener('pointerdown', (e) => onHandTilePointerDown(e, tile, tileMoves, btn));
        }

        renderCache.handButtonsById.set(tile.id, btn);
        els.handTiles.appendChild(btn);
    }
}

function renderTable(game) {
    els.tableRoomCode.textContent = game.roomCode;
    els.boneyardCount.textContent = String(game.boneyardCount);
    els.goatThresholdVal.textContent = String(game.goatThreshold);

    const self = game.players.find((p) => p.playerId === game.yourPlayerId);
    const opponents = game.players.filter((p) => p.playerId !== game.yourPlayerId);
    const goatSet = new Set(game.goatPlayerIds || []);

    renderOpponents(game, opponents, goatSet);

    // Turn banner
    els.turnStatusText.textContent = formatGameStatus(game);
    els.turnBanner.className = 'turn-banner';
    if (game.turnPaused) {
        els.turnBanner.classList.add('paused');
    } else if (game.yourTurn) {
        els.turnBanner.classList.add('your-turn');
    }

    // Chain ends readout
    els.leftEndText.textContent = game.leftEnd !== undefined && game.leftEnd !== null ? String(game.leftEnd) : '—';
    els.rightEndText.textContent = game.rightEnd !== undefined && game.rightEnd !== null ? String(game.rightEnd) : '—';

    // Legal moves map: tileId -> Set('OPEN' | 'LEFT' | 'RIGHT')
    const movesByTile = new Map();
    for (const m of game.actions?.moves || []) {
        if (!movesByTile.has(m.tileId)) {
            movesByTile.set(m.tileId, new Set());
        }
        movesByTile.get(m.tileId).add(m.end || 'OPEN');
    }
    renderCache.movesByTile = movesByTile;

    renderBoardChain(game, false);
    updateDropZones(game);

    // Self metadata
    if (self) {
        els.selfName.textContent = self.nickname;
        els.selfPointsVal.textContent = String(self.matchPoints);
        els.selfHostBadge.classList.toggle('hidden', !self.host);
        els.selfGoatBadge.classList.toggle('hidden', !goatSet.has(self.playerId));
    }
    const hand = game.yourHand || [];
    els.selfHandCount.textContent = String(hand.length);

    if (game.actions?.canDraw) {
        els.drawBtn.classList.remove('hidden');
        els.drawBtn.textContent = game.boneyardCount > 0
            ? t('hand.drawCount', { count: game.boneyardCount })
            : t('hand.draw');
    } else {
        els.drawBtn.classList.add('hidden');
    }
    els.passBtn.classList.toggle('hidden', !game.actions?.canPass);

    updateHandHint(game, movesByTile);
    renderHand(game, hand, movesByTile);

    // Round summary card
    if (game.phase === 'FINISHED' && game.round) {
        els.roundSummaryCard.classList.remove('hidden');
        renderRoundSummary(game, goatSet);
    } else {
        els.roundSummaryCard.classList.add('hidden');
    }
}

function isPointInRect(x, y, rect, pad = 0) {
    return x >= rect.left - pad
        && x <= rect.right + pad
        && y >= rect.top - pad
        && y <= rect.bottom + pad;
}

function findDropTargetAtPoint(clientX, clientY, tileMoves) {
    if (!tileMoves || tileMoves.size === 0) {
        return null;
    }

    if (tileMoves.has('OPEN') && !els.dropCenterBtn.classList.contains('hidden')) {
        const centerRect = els.dropCenterBtn.getBoundingClientRect();
        const feltRect = els.feltTable.getBoundingClientRect();
        if (isPointInRect(clientX, clientY, centerRect, 24) || isPointInRect(clientX, clientY, feltRect, 0)) {
            return 'OPEN';
        }
        return null;
    }

    const canLeft = tileMoves.has('LEFT') && renderCache.leftDropEl && !renderCache.leftDropEl.classList.contains('hidden');
    const canRight = tileMoves.has('RIGHT') && renderCache.rightDropEl && !renderCache.rightDropEl.classList.contains('hidden');

    if (canLeft && !canRight) {
        const leftRect = renderCache.leftDropEl.getBoundingClientRect();
        const feltRect = els.feltTable.getBoundingClientRect();
        if (isPointInRect(clientX, clientY, leftRect, 28) || isPointInRect(clientX, clientY, feltRect, 0)) {
            return 'LEFT';
        }
        return null;
    }

    if (canRight && !canLeft) {
        const rightRect = renderCache.rightDropEl.getBoundingClientRect();
        const feltRect = els.feltTable.getBoundingClientRect();
        if (isPointInRect(clientX, clientY, rightRect, 28) || isPointInRect(clientX, clientY, feltRect, 0)) {
            return 'RIGHT';
        }
        return null;
    }

    if (canLeft && canRight) {
        const leftRect = renderCache.leftDropEl.getBoundingClientRect();
        const rightRect = renderCache.rightDropEl.getBoundingClientRect();
        const hitLeft = isPointInRect(clientX, clientY, leftRect, 34);
        const hitRight = isPointInRect(clientX, clientY, rightRect, 34);

        if (hitLeft && hitRight) {
            const leftDist = Math.hypot(
                clientX - (leftRect.left + leftRect.width / 2),
                clientY - (leftRect.top + leftRect.height / 2)
            );
            const rightDist = Math.hypot(
                clientX - (rightRect.left + rightRect.width / 2),
                clientY - (rightRect.top + rightRect.height / 2)
            );
            return leftDist <= rightDist ? 'LEFT' : 'RIGHT';
        }
        if (hitLeft) return 'LEFT';
        if (hitRight) return 'RIGHT';
    }

    return null;
}

function setDropHoverVisual(targetEnd) {
    els.dropCenterBtn.classList.toggle('is-hover', targetEnd === 'OPEN');
    if (renderCache.leftDropEl) {
        renderCache.leftDropEl.classList.toggle('is-hover', targetEnd === 'LEFT');
    }
    if (renderCache.rightDropEl) {
        renderCache.rightDropEl.classList.toggle('is-hover', targetEnd === 'RIGHT');
    }
}

function onHandTilePointerDown(e, tile, tileMoves, btn) {
    if (e.pointerType === 'mouse' && e.button !== 0) {
        return;
    }
    if (activeDrag) {
        cancelActiveDrag();
    }

    activeDrag = {
        pointerId: e.pointerId,
        tile,
        tileMoves,
        btn,
        startX: e.clientX,
        startY: e.clientY,
        active: false,
        ghostEl: null,
        hoveredEnd: null,
    };

    window.addEventListener('pointermove', onDragPointerMove);
    window.addEventListener('pointerup', onDragPointerUp);
    window.addEventListener('pointercancel', onDragPointerCancel);
}

function onDragPointerMove(e) {
    if (!activeDrag || e.pointerId !== activeDrag.pointerId) {
        return;
    }

    if (!activeDrag.active) {
        const dist = Math.hypot(e.clientX - activeDrag.startX, e.clientY - activeDrag.startY);
        if (dist < DRAG_THRESHOLD_PX) {
            return;
        }
        activeDrag.active = true;
        appState.draggingTileId = activeDrag.tile.id;
        appState.selectedTileId = activeDrag.tile.id;

        const ghost = document.createElement('div');
        ghost.className = 'drag-ghost';
        ghost.appendChild(renderHandTile(activeDrag.tile));
        document.body.appendChild(ghost);
        activeDrag.ghostEl = ghost;

        els.feltTable.classList.add('drag-active');
        updateHandClasses();
        if (appState.game) {
            updateDropZones(appState.game);
            updateHandHint(appState.game, renderCache.movesByTile);
        }
    }

    if (activeDrag.ghostEl) {
        activeDrag.ghostEl.style.left = `${e.clientX}px`;
        activeDrag.ghostEl.style.top = `${e.clientY}px`;
    }

    const hovered = findDropTargetAtPoint(e.clientX, e.clientY, activeDrag.tileMoves);
    if (hovered !== activeDrag.hoveredEnd) {
        activeDrag.hoveredEnd = hovered;
        setDropHoverVisual(hovered);
    }
}

function finishActiveDrag(commit) {
    if (!activeDrag) {
        return;
    }

    window.removeEventListener('pointermove', onDragPointerMove);
    window.removeEventListener('pointerup', onDragPointerUp);
    window.removeEventListener('pointercancel', onDragPointerCancel);

    const drag = activeDrag;
    activeDrag = null;

    if (drag.ghostEl) {
        drag.ghostEl.remove();
    }
    els.feltTable.classList.remove('drag-active');
    setDropHoverVisual(null);

    if (drag.active) {
        suppressClickUntil = Date.now() + 250;
        const targetEnd = commit ? drag.hoveredEnd : null;
        appState.draggingTileId = null;

        if (targetEnd) {
            playTile(drag.tile.id, targetEnd === 'OPEN' ? null : targetEnd);
            return;
        }
        updateHandClasses();
        if (appState.game) {
            updateDropZones(appState.game);
            updateHandHint(appState.game, renderCache.movesByTile);
        }
    }
}

function onDragPointerUp(e) {
    if (!activeDrag || e.pointerId !== activeDrag.pointerId) {
        return;
    }
    finishActiveDrag(true);
}

function onDragPointerCancel(e) {
    if (!activeDrag || e.pointerId !== activeDrag.pointerId) {
        return;
    }
    finishActiveDrag(false);
}

function cancelActiveDrag() {
    finishActiveDrag(false);
}

function onBoardPointerDown(e) {
    if (e.pointerType === 'mouse' && e.button !== 0) {
        return;
    }
    if (activeDrag) {
        return;
    }
    const target = e.target;
    if (target && target.closest && target.closest('.board-drop-zone, #drop-center-btn')) {
        return;
    }
    if (!appState.game || (appState.game.chain || []).length === 0) {
        return;
    }
    if (boardDrag) {
        cancelBoardDrag();
    }

    boardDrag = {
        pointerId: e.pointerId,
        startX: e.clientX,
        startY: e.clientY,
        startOffsetX: appState.boardSnake.offsetX,
        lastFlipX: e.clientX,
        lastFlipY: e.clientY,
        active: false,
    };

    window.addEventListener('pointermove', onBoardPointerMove);
    window.addEventListener('pointerup', onBoardPointerEnd);
    window.addEventListener('pointercancel', onBoardPointerEnd);
}

function onBoardPointerMove(e) {
    if (!boardDrag || e.pointerId !== boardDrag.pointerId) {
        return;
    }
    const dx = e.clientX - boardDrag.startX;
    const dy = e.clientY - boardDrag.startY;
    if (!boardDrag.active) {
        if (Math.hypot(dx, dy) < DRAG_THRESHOLD_PX) {
            return;
        }
        boardDrag.active = true;
        els.chainScroll.classList.add('is-panning');
    }

    appState.boardSnake.offsetX = boardDrag.startOffsetX + dx;

    const stepDx = e.clientX - boardDrag.lastFlipX;
    const stepDy = e.clientY - boardDrag.lastFlipY;
    if (Math.abs(stepDx) >= BOARD_TURN_THRESHOLD_PX && Math.abs(stepDx) >= Math.abs(stepDy) * 0.75) {
        appState.boardSnake.horizontalDir = stepDx < 0 ? -1 : 1;
        boardDrag.lastFlipX = e.clientX;
    }
    if (Math.abs(stepDy) >= BOARD_TURN_THRESHOLD_PX && Math.abs(stepDy) >= Math.abs(stepDx) * 0.75) {
        appState.boardSnake.verticalDir = stepDy < 0 ? -1 : 1;
        boardDrag.lastFlipY = e.clientY;
    }

    if (appState.game) {
        renderBoardChain(appState.game, false);
        updateDropZones(appState.game);
    }
}

function onBoardPointerEnd(e) {
    if (!boardDrag || e.pointerId !== boardDrag.pointerId) {
        return;
    }
    cancelBoardDrag();
}

function cancelBoardDrag() {
    if (!boardDrag) {
        return;
    }
    window.removeEventListener('pointermove', onBoardPointerMove);
    window.removeEventListener('pointerup', onBoardPointerEnd);
    window.removeEventListener('pointercancel', onBoardPointerEnd);
    boardDrag = null;
    els.chainScroll.classList.remove('is-panning');
}

function onHandTileClick(tileId, tileMoves) {
    if (appState.selectedTileId === tileId) {
        if (tileMoves.size === 1) {
            const only = Array.from(tileMoves)[0];
            playTile(tileId, only === 'OPEN' ? null : only);
            return;
        }
        appState.selectedTileId = null;
    } else {
        appState.selectedTileId = tileId;
    }
    updateHandClasses();
    if (appState.game) {
        updateDropZones(appState.game);
        updateHandHint(appState.game, renderCache.movesByTile);
    }
}

function playTile(tileId, end) {
    sendOrWarn({
        type: 'PLAY_TILE',
        tileId,
        end,
    });
    appState.selectedTileId = null;
    appState.draggingTileId = null;
    updateHandClasses();
    if (appState.game) {
        updateDropZones(appState.game);
        updateHandHint(appState.game, renderCache.movesByTile);
    }
}

function playSelected(end) {
    if (appState.selectedTileId !== null) {
        playTile(appState.selectedTileId, end);
        return;
    }
    const game = appState.game;
    const moves = game?.actions?.moves || [];
    if (end === null && (game?.chain || []).length === 0 && game?.yourTurn && moves.length === 1) {
        playTile(moves[0].tileId, null);
    }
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

// Responsive board relayout on viewport resize
let resizeRafId = 0;
if (typeof ResizeObserver !== 'undefined') {
    const boardObserver = new ResizeObserver(() => {
        if (resizeRafId) {
            window.cancelAnimationFrame(resizeRafId);
        }
        resizeRafId = window.requestAnimationFrame(() => {
            resizeRafId = 0;
            if (appState.game && appState.game.phase !== 'LOBBY') {
                renderBoardChain(appState.game, false);
                updateDropZones(appState.game);
            }
        });
    });
    boardObserver.observe(els.chainScroll);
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
els.drawBtn.addEventListener('click', () => sendOrWarn({ type: 'DRAW_TILE' }));
els.passBtn.addEventListener('click', () => sendOrWarn({ type: 'PASS_TURN' }));
els.chainScroll.addEventListener('pointerdown', onBoardPointerDown);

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
