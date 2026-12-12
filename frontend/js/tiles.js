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
        return { L: 68, S: 36, gap: 4, rowGap: 10 };
    }
    if (containerWidth >= 480) {
        return { L: 56, S: 30, gap: 3, rowGap: 9 };
    }
    if (containerWidth >= 320) {
        return { L: 46, S: 25, gap: 3, rowGap: 8 };
    }
    return { L: 40, S: 22, gap: 2, rowGap: 7 };
}

/**
 * Computes a serpentine (horizontal + vertical bending) 2D layout for the domino chain
 * that never overflows containerWidth horizontally.
 */
export function computeBoardLayout(chain, containerWidth) {
    const safeWidth = Math.max(240, Math.floor(containerWidth || 640));
    const { L, S, gap, rowGap } = getBoardTileMetrics(safeWidth);
    const dropLong = Math.max(34, Math.round(L * 0.72));
    const dropShort = S;

    if (!chain || chain.length === 0) {
        return {
            tiles: [],
            leftDrop: null,
            rightDrop: null,
            width: safeWidth,
            height: 0,
            L,
            S,
        };
    }

    const edgePad = 8;
    const dropReserve = dropLong + gap;
    const minRowX = edgePad + dropReserve;
    const maxRowX = Math.max(minRowX + L + gap, safeWidth - edgePad - dropReserve);

    let dir = 1; // 1 = left-to-right, -1 = right-to-left
    let rowCenterY = Math.ceil(L / 2);
    let rowMaxBottom = rowCenterY + Math.ceil(S / 2);
    let cursorX = minRowX;
    let countInRow = 0;
    let lastWasBend = false;

    const placed = [];

    for (let i = 0; i < chain.length; i++) {
        const tile = chain[i];
        const tileW = tile.doublet ? S : L;
        const tileH = tile.doublet ? L : S;

        const fitsInRow = dir === 1
            ? (cursorX + tileW <= maxRowX)
            : (cursorX - tileW >= minRowX);

        if (countInRow > 0 && !fitsInRow && !lastWasBend) {
            // Bend vertically downward to connect to the next row in opposite direction
            const prev = placed[placed.length - 1];
            const bendX = dir === 1 ? (prev.x + prev.w - S) : prev.x;
            const bendY = prev.y + prev.h + gap;
            const bendW = S;
            const bendH = L;

            placed.push({
                tile,
                x: bendX,
                y: bendY,
                w: bendW,
                h: bendH,
                orientation: 'v',
                reversed: false,
            });

            const nextDir = -dir;
            const nextRowCenterY = Math.max(
                bendY + bendH - Math.ceil(S / 2),
                rowMaxBottom + rowGap + Math.ceil(L / 2)
            );
            rowCenterY = nextRowCenterY;
            rowMaxBottom = Math.max(bendY + bendH, rowCenterY + Math.ceil(S / 2));
            dir = nextDir;
            cursorX = dir === 1 ? (bendX + bendW + gap) : (bendX - gap);
            countInRow = 0;
            lastWasBend = true;
            continue;
        }

        const x = dir === 1 ? cursorX : (cursorX - tileW);
        const y = rowCenterY - Math.floor(tileH / 2);

        placed.push({
            tile,
            x,
            y,
            w: tileW,
            h: tileH,
            orientation: tile.doublet ? 'v' : 'h',
            reversed: !tile.doublet && dir === -1,
        });

        rowMaxBottom = Math.max(rowMaxBottom, y + tileH);
        cursorX = dir === 1 ? (x + tileW + gap) : (x - gap);
        countInRow += 1;
        lastWasBend = false;
    }

    // Left open end drop zone (always to the left of chain[0])
    const first = placed[0];
    const firstCenterY = first.y + Math.floor(first.h / 2);
    const leftDrop = {
        x: first.x - gap - dropLong,
        y: firstCenterY - Math.floor(dropShort / 2),
        w: dropLong,
        h: dropShort,
    };

    // Right open end drop zone (at the tip of chain[chain.length - 1])
    const last = placed[placed.length - 1];
    const rightCenterY = lastWasBend ? rowCenterY : (last.y + Math.floor(last.h / 2));
    const rightDropX = dir === 1 ? cursorX : (cursorX - dropLong);
    const rightDrop = {
        x: rightDropX,
        y: rightCenterY - Math.floor(dropShort / 2),
        w: dropLong,
        h: dropShort,
    };

    // Center the laid-out chain horizontally while clamping both drop zones inside [edgePad, safeWidth - edgePad]
    let minTileX = Infinity;
    let maxTileX = -Infinity;
    let minY = Infinity;
    let maxY = -Infinity;

    for (const p of placed) {
        if (p.x < minTileX) minTileX = p.x;
        if (p.x + p.w > maxTileX) maxTileX = p.x + p.w;
        if (p.y < minY) minY = p.y;
        if (p.y + p.h > maxY) maxY = p.y + p.h;
    }

    minY = Math.min(minY, leftDrop.y, rightDrop.y);
    maxY = Math.max(maxY, leftDrop.y + leftDrop.h, rightDrop.y + rightDrop.h);

    const minAllX = Math.min(minTileX, leftDrop.x, rightDrop.x);
    const maxAllX = Math.max(maxTileX, leftDrop.x + leftDrop.w, rightDrop.x + rightDrop.w);

    let shiftX = Math.round((safeWidth - (maxTileX - minTileX)) / 2) - minTileX;
    shiftX = Math.max(shiftX, edgePad - minAllX);
    shiftX = Math.min(shiftX, safeWidth - edgePad - maxAllX);

    const shiftY = 6 - minY;

    for (const p of placed) {
        p.x += shiftX;
        p.y += shiftY;
    }
    leftDrop.x += shiftX;
    leftDrop.y += shiftY;
    rightDrop.x += shiftX;
    rightDrop.y += shiftY;

    return {
        tiles: placed,
        leftDrop,
        rightDrop,
        width: safeWidth,
        height: (maxY - minY) + 12,
        L,
        S,
    };
}
