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

export function renderChainTile(placed, animate) {
    const el = document.createElement('div');
    if (placed.doublet) {
        el.className = `domino domino-v domino-chain-double is-double${animate ? ' domino-placed' : ''}`;
        el.setAttribute('aria-label', `${placed.leftValue}-${placed.rightValue}`);
        el.appendChild(createHalf(placed.leftValue, 'v'));
        el.appendChild(createHalf(placed.rightValue, 'v'));
    } else {
        el.className = `domino domino-h${animate ? ' domino-placed' : ''}`;
        el.setAttribute('aria-label', `${placed.leftValue}-${placed.rightValue}`);
        el.appendChild(createHalf(placed.leftValue, 'h'));
        el.appendChild(createHalf(placed.rightValue, 'h'));
    }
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
