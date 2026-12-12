const PIP_LAYOUT_V = {
    0: [],
    1: [4],
    2: [2, 6],
    3: [2, 4, 6],
    4: [0, 2, 6, 8],
    5: [0, 2, 4, 6, 8],
    6: [0, 2, 3, 5, 6, 8],
};

const PIP_LAYOUT_H = {
    0: [],
    1: [4],
    2: [0, 8],
    3: [0, 4, 8],
    4: [0, 2, 6, 8],
    5: [0, 2, 4, 6, 8],
    6: [0, 1, 2, 6, 7, 8],
};

function createHalf(value, orientation) {
    const half = document.createElement('div');
    half.className = 'domino-half';
    const layout = orientation === 'h' ? PIP_LAYOUT_H[value] : PIP_LAYOUT_V[value];
    const active = new Set(layout || []);
    for (let i = 0; i < 9; i++) {
        const cell = document.createElement('span');
        if (active.has(i)) {
            cell.className = 'domino-pip';
        }
        half.appendChild(cell);
    }
    return half;
}

export function renderHandTile(tile) {
    const el = document.createElement('div');
    const isDouble = tile.a === tile.b;
    el.className = `domino domino-v${isDouble ? ' is-double' : ''}`;
    el.setAttribute('aria-label', `${tile.a}-${tile.b}`);
    el.appendChild(createHalf(tile.a, 'v'));
    el.appendChild(createHalf(tile.b, 'v'));
    return el;
}

export function renderBoardTile(placed, orientation, reversed, animate) {
    const el = document.createElement('div');
    const isV = orientation === 'v';
    el.className = `domino ${isV ? 'domino-board-v' : 'domino-board-h'}${placed.doublet ? ' is-double' : ''}${animate ? ' domino-placed' : ''}`;
    const firstVal = reversed ? placed.rightValue : placed.leftValue;
    const secondVal = reversed ? placed.leftValue : placed.rightValue;
    el.setAttribute('aria-label', `${placed.leftValue}-${placed.rightValue}`);
    el.appendChild(createHalf(firstVal, isV ? 'v' : 'h'));
    el.appendChild(createHalf(secondVal, isV ? 'v' : 'h'));
    return el;
}

export function renderMiniTile(tile) {
    const el = document.createElement('div');
    const isDouble = tile.a === tile.b;
    el.className = `domino domino-v domino-mini${isDouble ? ' is-double' : ''}`;
    el.setAttribute('aria-label', `${tile.a}-${tile.b}`);
    el.appendChild(createHalf(tile.a, 'v'));
    el.appendChild(createHalf(tile.b, 'v'));
    return el;
}

export function getBoardTileMetrics(containerWidth) {
    if (containerWidth >= 760) {
        return { L: 62, S: 32, gap: 4, vLegTiles: 2 };
    }
    if (containerWidth >= 480) {
        return { L: 52, S: 28, gap: 3, vLegTiles: 2 };
    }
    if (containerWidth >= 320) {
        return { L: 42, S: 22, gap: 3, vLegTiles: 2 };
    }
    return { L: 36, S: 20, gap: 2, vLegTiles: 2 };
}

function tileVisualConfig(isDouble, dir, isLeftArm) {
    if (dir === 'R') {
        return {
            orientation: isDouble ? 'v' : 'h',
            reversed: !isDouble && isLeftArm,
        };
    }
    if (dir === 'L') {
        return {
            orientation: isDouble ? 'v' : 'h',
            reversed: !isDouble && !isLeftArm,
        };
    }
    if (dir === 'D') {
        return {
            orientation: isDouble ? 'h' : 'v',
            reversed: !isDouble && isLeftArm,
        };
    }
    // dir === 'U'
    return {
        orientation: isDouble ? 'h' : 'v',
        reversed: !isDouble && !isLeftArm,
    };
}

function stepGeometry(prev, dir, w, h, S, gap) {
    if (dir === 'R') {
        let cy;
        if (prev.dir === 'D') {
            cy = prev.y + prev.h - Math.floor(S / 2);
        } else if (prev.dir === 'U') {
            cy = prev.y + Math.floor(S / 2);
        } else {
            cy = prev.y + Math.floor(prev.h / 2);
        }
        return {
            x: prev.x + prev.w + gap,
            y: cy - Math.floor(h / 2),
        };
    }
    if (dir === 'L') {
        let cy;
        if (prev.dir === 'D') {
            cy = prev.y + prev.h - Math.floor(S / 2);
        } else if (prev.dir === 'U') {
            cy = prev.y + Math.floor(S / 2);
        } else {
            cy = prev.y + Math.floor(prev.h / 2);
        }
        return {
            x: prev.x - gap - w,
            y: cy - Math.floor(h / 2),
        };
    }
    if (dir === 'D') {
        let cx;
        if (prev.dir === 'R') {
            cx = prev.x + prev.w - Math.floor(S / 2);
        } else if (prev.dir === 'L') {
            cx = prev.x + Math.floor(S / 2);
        } else {
            cx = prev.x + Math.floor(prev.w / 2);
        }
        return {
            x: cx - Math.floor(w / 2),
            y: prev.y + prev.h + gap,
        };
    }
    // dir === 'U'
    let cx;
    if (prev.dir === 'R') {
        cx = prev.x + prev.w - Math.floor(S / 2);
    } else if (prev.dir === 'L') {
        cx = prev.x + Math.floor(S / 2);
    } else {
        cx = prev.x + Math.floor(prev.w / 2);
    }
    return {
        x: cx - Math.floor(w / 2),
        y: prev.y - gap - h,
    };
}

function advanceArmStep(state, tileW, tileH, isDouble, bounds, metrics) {
    const { L, S, gap, vLegTiles } = metrics;
    let { prev, dir, prevHorizDir, vRemaining, verticalTurnDir, countInHoriz } = state;

    if (dir === 'R' || dir === 'L') {
        const candidate = stepGeometry(prev, dir, tileW, tileH, S, gap);
        const fits = dir === 'R'
            ? (candidate.x + tileW <= bounds.maxX)
            : (candidate.x >= bounds.minX);

        if (!fits && (countInHoriz > 0 || prev.dir === 'ANCHOR')) {
            prevHorizDir = dir;
            dir = verticalTurnDir;
            vRemaining = vLegTiles;
            countInHoriz = 0;
        }
    }

    const pos = stepGeometry(prev, dir, tileW, tileH, S, gap);
    const placed = {
        x: pos.x,
        y: pos.y,
        w: tileW,
        h: tileH,
        dir,
        isDouble,
    };

    let nextDir = dir;
    if (dir === 'D' || dir === 'U') {
        vRemaining -= 1;
        if (vRemaining <= 0) {
            nextDir = prevHorizDir === 'R' ? 'L' : 'R';
            countInHoriz = 0;
        }
    } else {
        countInHoriz += 1;
    }

    return {
        placed,
        nextState: {
            prev: placed,
            dir: nextDir,
            prevHorizDir,
            vRemaining,
            verticalTurnDir,
            countInHoriz,
        },
    };
}

/**
 * Bidirectional serpentine domino layout anchored on the opening tile.
 * - Both open ends grow outward independently without rotating or reversing existing tiles.
 * - When an arm reaches a horizontal boundary, it makes a 90-degree turn vertically,
 *   grows vertically, and turns 90 degrees horizontally in the opposite direction.
 * - Right arm turns downward ('D'); left arm turns upward ('U'), keeping arms disjoint.
 */
export function computeBoardLayout(chain, containerWidth, options = {}) {
    const safeWidth = Math.max(240, Math.floor(containerWidth || 640));
    const metrics = getBoardTileMetrics(safeWidth);
    const { L, S, gap } = metrics;
    const dropLong = Math.max(32, Math.round(L * 0.72));
    const dropShort = S;
    const offsetX = Number.isFinite(options.offsetX) ? options.offsetX : 0;

    if (!chain || chain.length === 0) {
        return {
            tiles: [],
            leftDrop: null,
            rightDrop: null,
            width: safeWidth,
            height: 0,
            L,
            S,
            anchorTileId: null,
        };
    }

    let anchorIdx = -1;
    if (options.anchorTileId !== null && options.anchorTileId !== undefined) {
        anchorIdx = chain.findIndex((t) => t.tileId === options.anchorTileId);
    }
    if (anchorIdx === -1) {
        anchorIdx = Math.floor((chain.length - 1) / 2);
    }

    const edgePad = 8;
    const doubleOverhang = Math.ceil((L - S) / 2);
    const dropReserve = dropLong + gap + doubleOverhang;
    const halfSpan = Math.max(L + gap, Math.floor(safeWidth / 2) - edgePad - dropReserve);
    const bounds = { minX: -halfSpan, maxX: halfSpan };

    const anchorTile = chain[anchorIdx];
    const anchorW = anchorTile.doublet ? S : L;
    const anchorH = anchorTile.doublet ? L : S;
    const anchorPlaced = {
        tile: anchorTile,
        x: -Math.floor(anchorW / 2),
        y: -Math.floor(anchorH / 2),
        w: anchorW,
        h: anchorH,
        orientation: anchorTile.doublet ? 'v' : 'h',
        reversed: false,
        dir: 'ANCHOR',
    };

    const placedByIndex = new Array(chain.length);
    placedByIndex[anchorIdx] = anchorPlaced;

    // RIGHT ARM: anchorIdx + 1 .. chain.length - 1 (R -> D -> L -> D -> R ...)
    let rightState = {
        prev: anchorPlaced,
        dir: 'R',
        prevHorizDir: 'R',
        vRemaining: 0,
        verticalTurnDir: 'D',
        countInHoriz: 0,
    };

    for (let i = anchorIdx + 1; i < chain.length; i++) {
        const tile = chain[i];
        // Check if turn is triggered before deciding visual orientation
        const prelimCfg = tileVisualConfig(tile.doublet, rightState.dir, false);
        const prelimW = prelimCfg.orientation === 'v' ? S : L;
        const prelimH = prelimCfg.orientation === 'v' ? L : S;

        let stepDir = rightState.dir;
        if (stepDir === 'R' || stepDir === 'L') {
            const candidate = stepGeometry(rightState.prev, stepDir, prelimW, prelimH, S, gap);
            const fits = stepDir === 'R'
                ? (candidate.x + prelimW <= bounds.maxX)
                : (candidate.x >= bounds.minX);
            if (!fits && (rightState.countInHoriz > 0 || rightState.prev.dir === 'ANCHOR')) {
                stepDir = rightState.verticalTurnDir;
            }
        }

        const cfg = tileVisualConfig(tile.doublet, stepDir, false);
        const w = cfg.orientation === 'v' ? S : L;
        const h = cfg.orientation === 'v' ? L : S;
        const res = advanceArmStep(rightState, w, h, tile.doublet, bounds, metrics);
        rightState = res.nextState;

        placedByIndex[i] = {
            tile,
            x: res.placed.x,
            y: res.placed.y,
            w: res.placed.w,
            h: res.placed.h,
            orientation: cfg.orientation,
            reversed: cfg.reversed,
            dir: res.placed.dir,
        };
    }

    // LEFT ARM: anchorIdx - 1 .. 0 (L -> U -> R -> U -> L ...)
    let leftState = {
        prev: anchorPlaced,
        dir: 'L',
        prevHorizDir: 'L',
        vRemaining: 0,
        verticalTurnDir: 'U',
        countInHoriz: 0,
    };

    for (let i = anchorIdx - 1; i >= 0; i--) {
        const tile = chain[i];
        const prelimCfg = tileVisualConfig(tile.doublet, leftState.dir, true);
        const prelimW = prelimCfg.orientation === 'v' ? S : L;
        const prelimH = prelimCfg.orientation === 'v' ? L : S;

        let stepDir = leftState.dir;
        if (stepDir === 'R' || stepDir === 'L') {
            const candidate = stepGeometry(leftState.prev, stepDir, prelimW, prelimH, S, gap);
            const fits = stepDir === 'R'
                ? (candidate.x + prelimW <= bounds.maxX)
                : (candidate.x >= bounds.minX);
            if (!fits && (leftState.countInHoriz > 0 || leftState.prev.dir === 'ANCHOR')) {
                stepDir = leftState.verticalTurnDir;
            }
        }

        const cfg = tileVisualConfig(tile.doublet, stepDir, true);
        const w = cfg.orientation === 'v' ? S : L;
        const h = cfg.orientation === 'v' ? L : S;
        const res = advanceArmStep(leftState, w, h, tile.doublet, bounds, metrics);
        leftState = res.nextState;

        placedByIndex[i] = {
            tile,
            x: res.placed.x,
            y: res.placed.y,
            w: res.placed.w,
            h: res.placed.h,
            orientation: cfg.orientation,
            reversed: cfg.reversed,
            dir: res.placed.dir,
        };
    }

    // Drop zones placed at the exact next-tile growth position for each open end
    const computeArmDrop = (armState) => {
        let dropDir = armState.dir;
        if (dropDir === 'R' || dropDir === 'L') {
            const fullCheck = stepGeometry(armState.prev, dropDir, L, S, S, gap);
            const fitsFull = dropDir === 'R'
                ? (fullCheck.x + L <= bounds.maxX)
                : (fullCheck.x >= bounds.minX);
            if (!fitsFull && (armState.countInHoriz > 0 || armState.prev.dir === 'ANCHOR')) {
                dropDir = armState.verticalTurnDir;
            }
        }
        const isVert = dropDir === 'U' || dropDir === 'D';
        const dw = isVert ? dropShort : dropLong;
        const dh = isVert ? dropLong : dropShort;
        const pos = stepGeometry(armState.prev, dropDir, dw, dh, S, gap);
        return { x: pos.x, y: pos.y, w: dw, h: dh, dir: dropDir };
    };

    const leftDrop = computeArmDrop(leftState);
    const rightDrop = computeArmDrop(rightState);

    // Shift to screen coordinates: keep anchor centered by default, allow clamped horizontal offset,
    // and ensure zero horizontal overflow across all tiles + drop zones.
    let minAllX = Math.min(leftDrop.x, rightDrop.x);
    let maxAllX = Math.max(leftDrop.x + leftDrop.w, rightDrop.x + rightDrop.w);
    let minY = Math.min(leftDrop.y, rightDrop.y);
    let maxY = Math.max(leftDrop.y + leftDrop.h, rightDrop.y + rightDrop.h);

    for (const p of placedByIndex) {
        if (p.x < minAllX) minAllX = p.x;
        if (p.x + p.w > maxAllX) maxAllX = p.x + p.w;
        if (p.y < minY) minY = p.y;
        if (p.y + p.h > maxY) maxY = p.y + p.h;
    }

    let shiftX = Math.floor(safeWidth / 2) + Math.round(offsetX);
    shiftX = Math.max(shiftX, edgePad - minAllX);
    shiftX = Math.min(shiftX, safeWidth - edgePad - maxAllX);

    const shiftY = 8 - minY;

    for (const p of placedByIndex) {
        p.x += shiftX;
        p.y += shiftY;
    }
    leftDrop.x += shiftX;
    leftDrop.y += shiftY;
    rightDrop.x += shiftX;
    rightDrop.y += shiftY;

    return {
        tiles: placedByIndex,
        leftDrop,
        rightDrop,
        width: safeWidth,
        height: (maxY - minY) + 16,
        L,
        S,
        anchorTileId: anchorTile.tileId,
    };
}
