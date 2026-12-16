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

const CANON_S = 44;
const CANON_L = 88;
const CANON_GAP = 5;
const CANON_HALF_SPAN = 310;
const AUTO_V_LEG_TILES = 2;
const ALL_DIRS = ['L', 'U', 'D', 'R'];

const DIR_FROM_WIRE = {
    UP: 'U',
    U: 'U',
    DOWN: 'D',
    D: 'D',
    LEFT: 'L',
    L: 'L',
    RIGHT: 'R',
    R: 'R',
    ANCHOR: 'ANCHOR',
};

const DIR_TO_WIRE = {
    U: 'UP',
    D: 'DOWN',
    L: 'LEFT',
    R: 'RIGHT',
    ANCHOR: 'ANCHOR',
};

export function toShortDir(dir) {
    if (!dir) return null;
    return DIR_FROM_WIRE[String(dir).toUpperCase()] || null;
}

export function toWireDir(dir) {
    if (!dir) return null;
    const upper = String(dir).toUpperCase();
    return DIR_TO_WIRE[upper] || (['UP', 'DOWN', 'LEFT', 'RIGHT', 'ANCHOR'].includes(upper) ? upper : null);
}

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
        return { L: 88, S: 44, gap: 5 };
    }
    if (containerWidth >= 480) {
        return { L: 76, S: 38, gap: 4 };
    }
    return { L: 68, S: 34, gap: 4 };
}

function axisOfDir(dir) {
    if (dir === 'U' || dir === 'D') return 'V';
    if (dir === 'L' || dir === 'R' || dir === 'ANCHOR') return 'H';
    return null;
}

function tileVisualConfig(isDouble, dir, isLeftArm, prevDir = null) {
    const isTurn = isDouble && prevDir && axisOfDir(prevDir) !== axisOfDir(dir);
    if (dir === 'R') {
        const useVertical = isDouble && !isTurn;
        return {
            orientation: useVertical ? 'v' : 'h',
            reversed: !isDouble && isLeftArm,
        };
    }
    if (dir === 'L') {
        const useVertical = isDouble && !isTurn;
        return {
            orientation: useVertical ? 'v' : 'h',
            reversed: !isDouble && !isLeftArm,
        };
    }
    if (dir === 'D') {
        const useHorizontal = isDouble && !isTurn;
        return {
            orientation: useHorizontal ? 'h' : 'v',
            reversed: !isDouble && isLeftArm,
        };
    }
    // dir === 'U'
    const useHorizontal = isDouble && !isTurn;
    return {
        orientation: useHorizontal ? 'h' : 'v',
        reversed: !isDouble && !isLeftArm,
    };
}

function oppositeDir(dir) {
    if (dir === 'R') return 'L';
    if (dir === 'L') return 'R';
    if (dir === 'U') return 'D';
    if (dir === 'D') return 'U';
    return null;
}

function stepGeometry(prev, dir, w, h, isLeftArm) {
    const S = CANON_S;
    const gap = CANON_GAP;

    if (prev.dir === 'ANCHOR') {
        if (dir === 'R') {
            return {
                x: prev.x + prev.w + gap,
                y: prev.y + Math.floor(prev.h / 2) - Math.floor(h / 2),
            };
        }
        if (dir === 'L') {
            return {
                x: prev.x - gap - w,
                y: prev.y + Math.floor(prev.h / 2) - Math.floor(h / 2),
            };
        }
        let cx;
        if (prev.isDouble) {
            cx = prev.x + Math.floor(prev.w / 2);
        } else if (isLeftArm) {
            cx = prev.x + Math.floor(S / 2);
        } else {
            cx = prev.x + prev.w - Math.floor(S / 2);
        }
        return {
            x: cx - Math.floor(w / 2),
            y: dir === 'D' ? prev.y + prev.h + gap : prev.y - gap - h,
        };
    }

    if (dir === 'R' || dir === 'L') {
        let cy;
        if (prev.dir === 'D') {
            cy = prev.y + prev.h - Math.floor(S / 2);
        } else if (prev.dir === 'U') {
            cy = prev.y + Math.floor(S / 2);
        } else {
            cy = prev.y + Math.floor(prev.h / 2);
        }
        return {
            x: dir === 'R' ? prev.x + prev.w + gap : prev.x - gap - w,
            y: cy - Math.floor(h / 2),
        };
    }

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
        y: dir === 'D' ? prev.y + prev.h + gap : prev.y - gap - h,
    };
}

function rectsOverlap(a, b, pad = 2) {
    return (
        a.x < b.x + b.w + pad
        && a.x + a.w + pad > b.x
        && a.y < b.y + b.h + pad
        && a.y + a.h + pad > b.y
    );
}

function wouldCollide(prev, dir, w, h, isLeftArm, placedBoxes) {
    const pos = stepGeometry(prev, dir, w, h, isLeftArm);
    const candidate = { x: pos.x, y: pos.y, w, h };
    for (const box of placedBoxes) {
        if (box === prev) continue;
        if (rectsOverlap(candidate, box, 2)) {
            return true;
        }
    }
    return false;
}

function forbiddenDirection(prevDir, isLeftArm) {
    if (!prevDir || prevDir === 'ANCHOR') {
        return isLeftArm ? 'R' : 'L';
    }
    return oppositeDir(prevDir);
}

function armTurnStats(armTiles, isLeftArm) {
    const defaultHoriz = isLeftArm ? 'L' : 'R';
    if (armTiles.length === 0) {
        return {
            lastDir: 'ANCHOR',
            runCount: 0,
            prevHorizDir: defaultHoriz,
        };
    }
    const lastDir = armTiles[armTiles.length - 1].dir;
    let runCount = 0;
    for (let i = armTiles.length - 1; i >= 0; i--) {
        if (armTiles[i].dir === lastDir) {
            runCount += 1;
        } else {
            break;
        }
    }
    let prevHorizDir = defaultHoriz;
    for (let i = armTiles.length - 1; i >= 0; i--) {
        const d = armTiles[i].dir;
        if (d === 'L' || d === 'R') {
            prevHorizDir = d;
            break;
        }
    }
    return { lastDir, runCount, prevHorizDir };
}

function dimsFor(isDouble, dir, isLeftArm, prevDir = null) {
    const cfg = tileVisualConfig(isDouble, dir, isLeftArm, prevDir);
    return {
        cfg,
        w: cfg.orientation === 'v' ? CANON_S : CANON_L,
        h: cfg.orientation === 'v' ? CANON_L : CANON_S,
    };
}

function computeNextEndDecision(prev, armTiles, requestedDir, autoVertical, isLeftArm, placedBoxes, isDoubleForCheck = false) {
    const forbidden = forbiddenDirection(prev.dir, isLeftArm);
    const stats = armTurnStats(armTiles, isLeftArm);
    const defaultDir = isLeftArm ? 'L' : 'R';
    const preferredVert = isLeftArm ? 'U' : 'D';

    let dir = requestedDir && requestedDir !== forbidden ? requestedDir : (stats.lastDir === 'ANCHOR' ? defaultDir : stats.lastDir);
    if (dir === forbidden) {
        dir = defaultDir;
    }

    let nextAutoVertical = Boolean(autoVertical);

    // 1. Auto-complete a 2-tile vertical serpentine leg back into horizontal opposite direction
    if ((dir === 'U' || dir === 'D') && nextAutoVertical && stats.lastDir === dir && stats.runCount >= AUTO_V_LEG_TILES) {
        const turnHoriz = stats.prevHorizDir === 'R' ? 'L' : 'R';
        const d1 = dimsFor(isDoubleForCheck, turnHoriz, isLeftArm, prev.dir);
        if (turnHoriz !== forbidden && !wouldCollide(prev, turnHoriz, d1.w, d1.h, isLeftArm, placedBoxes)) {
            dir = turnHoriz;
            nextAutoVertical = false;
        }
    }

    // 2. Auto-turn vertically when a horizontal leg crosses the canonical serpentine boundary
    if ((dir === 'R' || dir === 'L') && (stats.runCount > 0 || prev.dir === 'ANCHOR')) {
        const d = dimsFor(isDoubleForCheck, dir, isLeftArm, prev.dir);
        const pos = stepGeometry(prev, dir, d.w, d.h, isLeftArm);
        const fitsBounds = dir === 'R'
            ? (pos.x + d.w <= CANON_HALF_SPAN)
            : (pos.x >= -CANON_HALF_SPAN);

        if (!fitsBounds) {
            const altVert = preferredVert === 'D' ? 'U' : 'D';
            for (const candidateVert of [preferredVert, altVert]) {
                if (candidateVert === forbidden) continue;
                const dv = dimsFor(isDoubleForCheck, candidateVert, isLeftArm, prev.dir);
                if (!wouldCollide(prev, candidateVert, dv.w, dv.h, isLeftArm, placedBoxes)) {
                    dir = candidateVert;
                    nextAutoVertical = true;
                    break;
                }
            }
        }
    }

    // 3. Collision safety: if chosen direction overlaps an existing tile, pick a non-colliding valid direction
    const chosenDims = dimsFor(isDoubleForCheck, dir, isLeftArm, prev.dir);
    if (wouldCollide(prev, dir, chosenDims.w, chosenDims.h, isLeftArm, placedBoxes)) {
        const fallbacks = [
            stats.lastDir !== 'ANCHOR' ? stats.lastDir : defaultDir,
            preferredVert,
            preferredVert === 'D' ? 'U' : 'D',
            'L',
            'R',
        ];
        for (const fb of fallbacks) {
            if (!fb || fb === forbidden) continue;
            const df = dimsFor(isDoubleForCheck, fb, isLeftArm, prev.dir);
            if (!wouldCollide(prev, fb, df.w, df.h, isLeftArm, placedBoxes)) {
                dir = fb;
                nextAutoVertical = false;
                break;
            }
        }
    }

    return { dir, autoVertical: nextAutoVertical };
}

function computeAllowedDirs(prev, isLeftArm, placedBoxes, isDoubleForCheck = false) {
    const forbidden = forbiddenDirection(prev.dir, isLeftArm);
    const allowed = {};
    for (const d of ALL_DIRS) {
        if (d === forbidden) {
            allowed[d] = false;
            continue;
        }
        const dims = dimsFor(isDoubleForCheck, d, isLeftArm, prev.dir);
        allowed[d] = !wouldCollide(prev, d, dims.w, dims.h, isLeftArm, placedBoxes);
    }
    return allowed;
}

/**
 * Computes a viewport-independent serpentine domino layout in canonical coordinates
 * and scales it to the target tile size metrics.
 *
 * Every already-placed tile keeps its locked placement direction so direction changes
 * only affect subsequent tiles and never rotate, reverse, or rearrange the existing chain.
 */
export function computeBoardLayout(chain, containerWidth, options = {}) {
    const safeWidth = Math.max(240, Math.floor(containerWidth || 640));
    const metrics = getBoardTileMetrics(safeWidth);
    const { L, S, gap } = metrics;
    const scale = S / CANON_S;

    if (!chain || chain.length === 0) {
        return {
            tiles: [],
            leftDrop: null,
            rightDrop: null,
            leftNextDir: 'LEFT',
            rightNextDir: 'RIGHT',
            leftAutoVertical: false,
            rightAutoVertical: false,
            leftAllowedDirs: { LEFT: true, UP: true, DOWN: true, RIGHT: false },
            rightAllowedDirs: { LEFT: false, UP: true, DOWN: true, RIGHT: true },
            width: safeWidth,
            height: 0,
            L,
            S,
            anchorTileId: null,
        };
    }

    let anchorIdx = chain.findIndex((t) => toShortDir(t.direction) === 'ANCHOR');
    if (anchorIdx === -1 && options.anchorTileId !== null && options.anchorTileId !== undefined) {
        anchorIdx = chain.findIndex((t) => t.tileId === options.anchorTileId);
    }
    if (anchorIdx === -1) {
        anchorIdx = Math.floor((chain.length - 1) / 2);
    }

    const anchorTile = chain[anchorIdx];
    const anchorW = anchorTile.doublet ? CANON_S : CANON_L;
    const anchorH = anchorTile.doublet ? CANON_L : CANON_S;
    const anchorPlaced = {
        tile: anchorTile,
        x: -Math.floor(anchorW / 2),
        y: -Math.floor(anchorH / 2),
        w: anchorW,
        h: anchorH,
        isDouble: Boolean(anchorTile.doublet),
        orientation: anchorTile.doublet ? 'v' : 'h',
        reversed: false,
        dir: 'ANCHOR',
    };

    const placedByIndex = new Array(chain.length);
    placedByIndex[anchorIdx] = anchorPlaced;
    const placedBoxes = [anchorPlaced];

    // Place RIGHT arm tiles (anchorIdx + 1 .. chain.length - 1) using their locked direction
    const rightArmTiles = [];
    let rightPrev = anchorPlaced;
    let fallbackRightAuto = false;
    for (let i = anchorIdx + 1; i < chain.length; i++) {
        const tile = chain[i];
        let dir = toShortDir(tile.direction);
        if (!dir || dir === 'ANCHOR') {
            const dec = computeNextEndDecision(
                rightPrev,
                rightArmTiles,
                rightPrev.dir === 'ANCHOR' ? 'R' : rightPrev.dir,
                fallbackRightAuto,
                false,
                placedBoxes,
                Boolean(tile.doublet)
            );
            dir = dec.dir;
            fallbackRightAuto = dec.autoVertical;
        }
        const { cfg, w, h } = dimsFor(Boolean(tile.doublet), dir, false, rightPrev.dir);
        const pos = stepGeometry(rightPrev, dir, w, h, false);
        const placed = {
            tile,
            x: pos.x,
            y: pos.y,
            w,
            h,
            isDouble: Boolean(tile.doublet),
            orientation: cfg.orientation,
            reversed: cfg.reversed,
            dir,
        };
        placedByIndex[i] = placed;
        placedBoxes.push(placed);
        rightArmTiles.push(placed);
        rightPrev = placed;
    }

    // Place LEFT arm tiles (anchorIdx - 1 .. 0) using their locked direction
    const leftArmTiles = [];
    let leftPrev = anchorPlaced;
    let fallbackLeftAuto = false;
    for (let i = anchorIdx - 1; i >= 0; i--) {
        const tile = chain[i];
        let dir = toShortDir(tile.direction);
        if (!dir || dir === 'ANCHOR') {
            const dec = computeNextEndDecision(
                leftPrev,
                leftArmTiles,
                leftPrev.dir === 'ANCHOR' ? 'L' : leftPrev.dir,
                fallbackLeftAuto,
                true,
                placedBoxes,
                Boolean(tile.doublet)
            );
            dir = dec.dir;
            fallbackLeftAuto = dec.autoVertical;
        }
        const { cfg, w, h } = dimsFor(Boolean(tile.doublet), dir, true, leftPrev.dir);
        const pos = stepGeometry(leftPrev, dir, w, h, true);
        const placed = {
            tile,
            x: pos.x,
            y: pos.y,
            w,
            h,
            isDouble: Boolean(tile.doublet),
            orientation: cfg.orientation,
            reversed: cfg.reversed,
            dir,
        };
        placedByIndex[i] = placed;
        placedBoxes.push(placed);
        leftArmTiles.push(placed);
        leftPrev = placed;
    }

    const reqLeftDir = toShortDir(options.leftDirection) || (leftPrev.dir === 'ANCHOR' ? 'L' : leftPrev.dir);
    const reqRightDir = toShortDir(options.rightDirection) || (rightPrev.dir === 'ANCHOR' ? 'R' : rightPrev.dir);

    const leftDecision = computeNextEndDecision(
        leftPrev,
        leftArmTiles,
        reqLeftDir,
        options.leftAutoVertical ?? fallbackLeftAuto,
        true,
        placedBoxes,
        Boolean(options.selectedIsDouble)
    );
    const rightDecision = computeNextEndDecision(
        rightPrev,
        rightArmTiles,
        reqRightDir,
        options.rightAutoVertical ?? fallbackRightAuto,
        false,
        placedBoxes,
        Boolean(options.selectedIsDouble)
    );

    const dropLong = Math.round(CANON_L * 0.74);
    const dropShort = CANON_S;

    const buildDrop = (prev, dir, isLeftArm) => {
        const isVert = dir === 'U' || dir === 'D';
        const dw = isVert ? dropShort : dropLong;
        const dh = isVert ? dropLong : dropShort;
        const pos = stepGeometry(prev, dir, dw, dh, isLeftArm);
        return { x: pos.x, y: pos.y, w: dw, h: dh, dir };
    };

    const leftDrop = buildDrop(leftPrev, leftDecision.dir, true);
    const rightDrop = buildDrop(rightPrev, rightDecision.dir, false);

    const leftAllowedShort = computeAllowedDirs(leftPrev, true, placedBoxes, Boolean(options.selectedIsDouble));
    const rightAllowedShort = computeAllowedDirs(rightPrev, false, placedBoxes, Boolean(options.selectedIsDouble));

    // Scale canonical coordinates to viewport tile metrics
    const scaledTiles = placedByIndex.map((p) => ({
        ...p,
        x: Math.round(p.x * scale),
        y: Math.round(p.y * scale),
        w: Math.round(p.w * scale),
        h: Math.round(p.h * scale),
    }));

    const scaleDrop = (d) => ({
        x: Math.round(d.x * scale),
        y: Math.round(d.y * scale),
        w: Math.round(d.w * scale),
        h: Math.round(d.h * scale),
        dir: d.dir,
    });

    const scaledLeftDrop = scaleDrop(leftDrop);
    const scaledRightDrop = scaleDrop(rightDrop);

    let minX = Math.min(scaledLeftDrop.x, scaledRightDrop.x);
    let maxX = Math.max(scaledLeftDrop.x + scaledLeftDrop.w, scaledRightDrop.x + scaledRightDrop.w);
    let minY = Math.min(scaledLeftDrop.y, scaledRightDrop.y);
    let maxY = Math.max(scaledLeftDrop.y + scaledLeftDrop.h, scaledRightDrop.y + scaledRightDrop.h);

    for (const p of scaledTiles) {
        if (p.x < minX) minX = p.x;
        if (p.x + p.w > maxX) maxX = p.x + p.w;
        if (p.y < minY) minY = p.y;
        if (p.y + p.h > maxY) maxY = p.y + p.h;
    }

    const padX = 18;
    const padY = 16;
    const contentW = (maxX - minX) + padX * 2;
    const contentH = (maxY - minY) + padY * 2;
    const canvasW = Math.max(safeWidth, contentW);

    // Center the chain horizontally inside canvasW when smaller than viewport,
    // and shift cleanly when wider so scrolling works in both directions.
    const shiftX = Math.round((canvasW - (maxX - minX)) / 2) - minX;
    const shiftY = padY - minY;

    for (const p of scaledTiles) {
        p.x += shiftX;
        p.y += shiftY;
    }
    scaledLeftDrop.x += shiftX;
    scaledLeftDrop.y += shiftY;
    scaledRightDrop.x += shiftX;
    scaledRightDrop.y += shiftY;

    const mapAllowed = (obj) => ({
        LEFT: Boolean(obj.L),
        UP: Boolean(obj.U),
        DOWN: Boolean(obj.D),
        RIGHT: Boolean(obj.R),
    });

    return {
        tiles: scaledTiles,
        leftDrop: scaledLeftDrop,
        rightDrop: scaledRightDrop,
        leftNextDir: toWireDir(leftDecision.dir),
        rightNextDir: toWireDir(rightDecision.dir),
        leftAutoVertical: leftDecision.autoVertical,
        rightAutoVertical: rightDecision.autoVertical,
        leftAllowedDirs: mapAllowed(leftAllowedShort),
        rightAllowedDirs: mapAllowed(rightAllowedShort),
        width: canvasW,
        height: contentH,
        shiftX,
        shiftY,
        L,
        S,
        gap,
        anchorTileId: anchorTile.tileId,
    };
}