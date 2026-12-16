const LANG_KEY = 'kozel_lang';
export const SUPPORTED_LANGS = ['en', 'uk'];
export const DEFAULT_LANG = 'en';

const TRANSLATIONS = {
    en: {
        'page.title': 'Kozel — Classic Domino Online',
        'brand.title': 'KOZEL',
        'brand.subtitle': 'Classic Domino',
        'topbar.languageLabel': 'Language',
        'topbar.rules': 'Rules',
        'ws.connecting': 'Connecting...',
        'ws.connected': 'Connected',
        'ws.reconnecting': 'Reconnecting...',

        'resume.title': 'Active game found',
        'resume.detailsDefault': 'Resume your seat in room',
        'resume.detailsRoom': 'Resume your seat in room {roomCode}',
        'resume.button': 'Resume Seat',
        'resume.dismiss': 'Dismiss',

        'home.eyebrow': 'Private Multiplayer • 2–4 Players',
        'home.heading': 'Play classic Kozel online with friends',
        'home.description': 'Standard 28-tile double-six set, authoritative server rules, private room codes, and instant reconnection.',
        'home.nicknameLabel': 'Your Nickname',
        'home.nicknamePlaceholder': 'e.g. Sasha',

        'home.createTitle': 'Create Private Room',
        'home.createHint': 'Start a new table and share the code with up to 3 friends.',
        'home.capacityLabel': 'Table Capacity',
        'home.capacityAria': 'Max players',
        'home.players2': '2 Players',
        'home.players3': '3 Players',
        'home.players4': '4 Players',
        'home.createBtn': 'Create Room',

        'home.joinTitle': 'Join Existing Room',
        'home.joinHint': 'Enter the 6-character room code shared by the host.',
        'home.roomCodeLabel': 'Room Code',
        'home.joinBtn': 'Join Room',

        'lobby.eyebrow': 'Private Room Lobby',
        'lobby.copyCode': 'Copy Code',
        'lobby.copyLink': 'Copy Invite Link',
        'lobby.playersSeated': 'Players Seated',
        'lobby.waitingDefault': 'Waiting for players...',
        'lobby.playersAria': 'Players in room',
        'lobby.addBotTitle': 'Add AI Player',
        'lobby.botTierAria': 'Bot difficulty',
        'lobby.addBotBtn': 'Add Bot',
        'lobby.removeBot': 'Remove',
        'lobby.leaveRoom': 'Leave Room',
        'lobby.guestHint': 'Waiting for the host to start...',
        'lobby.startGame': 'Start Game',

        'bot.tier.ALPHA_PLUS': 'Alpha-Plus (Superintellect)',
        'bot.tier.BETA_PLUS': 'Beta-Plus (Intellectual)',
        'bot.tier.GAMMA': 'Gamma (Slow-witted)',
        'bot.tier.DELTA': 'Delta (Half-cretine)',
        'bot.tier.EPSILON': 'Epsilon (Imbecile)',
        'bot.tier.EPSILON_MINUS': 'Epsilon-Minus (Degenerate)',

        'table.room': 'Room',
        'table.boneyard': 'Boneyard',
        'table.goatAt': 'Goat at',
        'table.leave': 'Leave',
        'table.opponentsAria': 'Opponents',
        'table.waiting': 'Waiting...',
        'table.chainAria': 'Domino chain',
        'table.playLeft': '← Play Left',
        'table.playRight': 'Play Right',
        'table.leftLabel': 'Left:',
        'table.rightLabel': 'Right:',
        'table.playOpenCenter': 'Drop or tap to open',
        'table.emptyWait': 'Waiting for the opening tile...',
        'table.dropLeft': 'Play {value}',
        'table.dropRight': 'Play {value}',
        'table.centerView': 'Center',
        'table.dirBarAria': 'Chain growth direction controls',
        'table.leftDirAria': 'Left end growth direction',
        'table.rightDirAria': 'Right end growth direction',
        'table.leftEndShort': 'Left',
        'table.rightEndShort': 'Right',
        'table.dirBlocked': 'Blocked by existing tiles or cannot reverse onto previous tile',

        'round.complete': 'Round Complete',
        'round.finished': 'Round Finished',
        'round.nextRound': 'Next Round',
        'round.startNewMatch': 'Start New Match',
        'round.waitNextRoundDefault': 'Waiting for host to start next round...',
        'round.waitNextRound': 'Waiting for host to start the next round...',
        'round.waitNewMatch': 'Match over — waiting for host to start a new match...',
        'round.reasonEmpty': 'Out of Tiles',
        'round.reasonBlocked': 'Blocked Game',
        'round.tie': 'Tie',
        'round.winner': 'Winner',
        'round.handPips': 'Hand pips: {pips} (+{delta})',
        'round.matchScore': 'Match: {points} / {threshold}',

        'hand.aria': 'Your hand',
        'hand.youDefault': 'You',
        'hand.score': 'Score:',
        'hand.tiles': 'Tiles:',
        'hand.placeOpen': 'Place Opening Tile',
        'hand.placeLeft': '← Left',
        'hand.placeRight': 'Right →',
        'hand.draw': 'Draw Tile',
        'hand.drawCount': 'Draw ({count})',
        'hand.pass': 'Pass Turn',
        'hand.hintOpen': 'Tap or drag the opening tile onto the board',
        'hand.hintPlay': 'Drag a glowing tile to an end, or tap to play',
        'hand.hintChooseEnd': 'Tap or drop on a highlighted end on the board',
        'hand.hintDraw': 'No matching tile — draw from the boneyard',
        'hand.hintPass': 'No moves left — pass your turn',

        'badge.youSuffix': ' (You)',
        'badge.host': 'Host',
        'badge.ai': 'AI',
        'badge.kozel': 'KOZEL',
        'badge.online': 'Online',
        'badge.reconnecting': 'Reconnecting',
        'badge.left': 'Left',
        'badge.away': 'Away',
        'badge.turn': 'Turn',

        'opponent.tiles': 'Tiles: {count}',
        'opponent.tilesLabel': 'tiles',
        'opponent.tileSingular': 'tile',
        'opponent.score': 'Score: {points}',

        'rules.title': 'Classic Kozel Rules',
        'rules.close': 'Close',
        'rules.deckTitle': 'Deck:',
        'rules.deckText': 'Standard 28-tile double-six domino set (0-0 to 6-6).',
        'rules.dealingTitle': 'Dealing:',
        'rules.dealingText': '2 or 3 players get 7 tiles each; 4 players get 5 tiles each. Remaining tiles stay in the boneyard.',
        'rules.openingTitle': 'Opening:',
        'rules.openingText': 'The player holding the highest double (or heaviest tile if no doubles were dealt) opens the round with that tile.',
        'rules.playingTitle': 'Playing & Drawing:',
        'rules.playingText': 'Match either open end of the chain. If you have no legal move, draw from the boneyard until you find a playable tile or the boneyard empties.',
        'rules.passingTitle': 'Passing & Blocking:',
        'rules.passingText': 'You may pass only when the boneyard is empty and you have no legal move. If no player can play and the boneyard is empty, the round is blocked; the lowest remaining pip total wins.',
        'rules.scoringTitle': 'Scoring:',
        'rules.scoringText': 'Non-winners record the pips remaining in their hand as penalty points. Ties score 0. Reaching 101 points makes that player the Kozel (Goat) and ends the match.',

        'toast.actionFailed': 'Action failed',
        'toast.leftRoom': 'You left the room',
        'toast.drewTile': 'Drew {a}-{b}',
        'toast.disconnected': '{name} disconnected',
        'toast.reconnected': '{name} reconnected',
        'toast.notConnected': 'Not connected to server yet. Please wait...',
        'toast.enterNickname': 'Please enter your nickname first',
        'toast.enterRoomCode': 'Please enter a room code',
        'toast.copiedCode': 'Copied code {code}',
        'toast.roomCodeFallback': 'Room code: {code}',
        'toast.copiedLink': 'Invite link copied!',
    },

    uk: {
        'page.title': 'Козел — Класичне доміно онлайн',
        'brand.title': 'КОЗЕЛ',
        'brand.subtitle': 'Класичне доміно',
        'topbar.languageLabel': 'Мова',
        'topbar.rules': 'Правила',
        'ws.connecting': 'З\'єднання...',
        'ws.connected': 'Підключено',
        'ws.reconnecting': 'Перепідключення...',

        'resume.title': 'Знайдено активну гру',
        'resume.detailsDefault': 'Повернутися на своє місце в кімнаті',
        'resume.detailsRoom': 'Повернутися на своє місце в кімнаті {roomCode}',
        'resume.button': 'Повернутися',
        'resume.dismiss': 'Сховати',

        'home.eyebrow': 'Приватна мережева гра • 2–4 гравці',
        'home.heading': 'Грайте в класичного «Козла» онлайн з друзями',
        'home.description': 'Стандартний набір із 28 кісток (0–6), серверні правила, приватні коди кімнат і миттєве перепідключення.',
        'home.nicknameLabel': 'Ваш нікнейм',
        'home.nicknamePlaceholder': 'напр. Сашко',

        'home.createTitle': 'Створити приватну кімнату',
        'home.createHint': 'Створіть новий стіл і поділіться кодом із друзями (до 3 гравців).',
        'home.capacityLabel': 'Кількість гравців',
        'home.capacityAria': 'Максимум гравців',
        'home.players2': '2 гравці',
        'home.players3': '3 гравці',
        'home.players4': '4 гравці',
        'home.createBtn': 'Створити кімнату',

        'home.joinTitle': 'Приєднатися до кімнати',
        'home.joinHint': 'Введіть 6-значний код кімнати, який надіслав хост.',
        'home.roomCodeLabel': 'Код кімнати',
        'home.joinBtn': 'Приєднатися',

        'lobby.eyebrow': 'Лобі приватної кімнати',
        'lobby.copyCode': 'Копіювати код',
        'lobby.copyLink': 'Копіювати посилання',
        'lobby.playersSeated': 'Гравців за столом',
        'lobby.waitingDefault': 'Очікування гравців...',
        'lobby.playersAria': 'Гравці в кімнаті',
        'lobby.addBotTitle': 'Додати ІІ-гравця',
        'lobby.botTierAria': 'Складність бота',
        'lobby.addBotBtn': 'Додати бота',
        'lobby.removeBot': 'Видалити',
        'lobby.leaveRoom': 'Вийти з кімнати',
        'lobby.guestHint': 'Очікування початку гри від хоста...',
        'lobby.startGame': 'Почати гру',

        'bot.tier.ALPHA_PLUS': 'Альфа-Плюс (Надрозум)',
        'bot.tier.BETA_PLUS': 'Бета-Плюс (Інтелектуал)',
        'bot.tier.GAMMA': 'Гамма (Обмежений)',
        'bot.tier.DELTA': 'Дельта (Напівкретин)',
        'bot.tier.EPSILON': 'Епсилон (Імбецил)',
        'bot.tier.EPSILON_MINUS': 'Епсилон-Мінус (Дегенерат)',

        'table.room': 'Кімната',
        'table.boneyard': 'Базар',
        'table.goatAt': 'Козел від',
        'table.leave': 'Вийти',
        'table.opponentsAria': 'Суперники',
        'table.waiting': 'Очікування...',
        'table.chainAria': 'Ланцюжок доміно',
        'table.playLeft': '← Зліва',
        'table.playRight': 'Справа',
        'table.leftLabel': 'Зліва:',
        'table.rightLabel': 'Справа:',
        'table.playOpenCenter': 'Перетягніть або натисніть, щоб відкрити',
        'table.emptyWait': 'Очікування стартової кістки...',
        'table.dropLeft': 'Сюди {value}',
        'table.dropRight': 'Сюди {value}',
        'table.centerView': 'Центр',
        'table.dirBarAria': 'Керування напрямком росту ланцюжка',
        'table.leftDirAria': 'Напрямок лівого краю',
        'table.rightDirAria': 'Напрямок правого краю',
        'table.leftEndShort': 'Лівий',
        'table.rightEndShort': 'Правий',
        'table.dirBlocked': 'Заблоковано іншими кістками або розворот назад',

        'round.complete': 'Раунд завершено',
        'round.finished': 'Раунд завершено',
        'round.nextRound': 'Наступний раунд',
        'round.startNewMatch': 'Почати новий матч',
        'round.waitNextRoundDefault': 'Очікування наступного раунду від хоста...',
        'round.waitNextRound': 'Очікування наступного раунду від хоста...',
        'round.waitNewMatch': 'Матч завершено — очікування нового матчу від хоста...',
        'round.reasonEmpty': 'Без кісток',
        'round.reasonBlocked': 'Риба',
        'round.tie': 'Нічия',
        'round.winner': 'Переможець',
        'round.handPips': 'На руках: {pips} (+{delta})',
        'round.matchScore': 'Матч: {points} / {threshold}',

        'hand.aria': 'Ваші кістки',
        'hand.youDefault': 'Ви',
        'hand.score': 'Очки:',
        'hand.tiles': 'Кістки:',
        'hand.placeOpen': 'Покласти стартову кістку',
        'hand.placeLeft': '← Зліва',
        'hand.placeRight': 'Справа →',
        'hand.draw': 'Взяти з базару',
        'hand.drawCount': 'Взяти ({count})',
        'hand.pass': 'Пропустити хід',
        'hand.hintOpen': 'Перетягніть або натисніть стартову кістку',
        'hand.hintPlay': 'Перетягніть підсвічену кістку на край або натисніть',
        'hand.hintChooseEnd': 'Натисніть або перетягніть на підсвічений край столу',
        'hand.hintDraw': 'Немає ходу — візьміть кістку з базару',
        'hand.hintPass': 'Немає ходів — пропустіть хід',

        'badge.youSuffix': ' (Ви)',
        'badge.host': 'Хост',
        'badge.ai': 'ІІ',
        'badge.kozel': 'КОЗЕЛ',
        'badge.online': 'У мережі',
        'badge.reconnecting': 'Перепідключення',
        'badge.left': 'Вийшов',
        'badge.away': 'Відійшов',
        'badge.turn': 'Хід',

        'opponent.tiles': 'Кістки: {count}',
        'opponent.tilesLabel': 'кісток',
        'opponent.tileSingular': 'кістка',
        'opponent.score': 'Очки: {points}',

        'rules.title': 'Правила класичного «Козла»',
        'rules.close': 'Закрити',
        'rules.deckTitle': 'Набір:',
        'rules.deckText': 'Стандартний набір доміно з 28 кісток (від 0-0 до 6-6).',
        'rules.dealingTitle': 'Роздача:',
        'rules.dealingText': '2 або 3 гравці отримують по 7 кісток; 4 гравці — по 5 кісток. Решта кісток залишається на базарі.',
        'rules.openingTitle': 'Перший хід:',
        'rules.openingText': 'Гравець із найбільшим дублем (або найважчою кісткою, якщо дублів немає) відкриває раунд цією кісткою.',
        'rules.playingTitle': 'Хід і базар:',
        'rules.playingText': 'Прикладайте кістку до будь-якого відкритого краю ланцюжка. Якщо немає ходу, беріть кістки з базару, доки не знайдете підходящу або базар не спорожніє.',
        'rules.passingTitle': 'Пас і «риба»:',
        'rules.passingText': 'Пропустити хід можна лише тоді, коли базар порожній і немає жодного ходу. Якщо ніхто не може походити за порожнього базару, оголошується «риба»; перемагає гравець із найменшою сумою очок на руках.',
        'rules.scoringTitle': 'Підрахунок очок:',
        'rules.scoringText': 'Усім, хто не переміг, записуються штрафні очки за кістки, що залишилися на руках. За нічиєї очки не нараховуються. Гравець, який набирає 101 очко, стає «Козлом», і матч завершується.',

        'toast.actionFailed': 'Не вдалося виконати дію',
        'toast.leftRoom': 'Ви вийшли з кімнати',
        'toast.drewTile': 'Взято кістку {a}-{b}',
        'toast.disconnected': 'Гравець {name} втратив з\'єднання',
        'toast.reconnected': 'Гравець {name} повернувся',
        'toast.notConnected': 'Ще немає з\'єднання із сервером. Зачекайте...',
        'toast.enterNickname': 'Спочатку введіть ваш нікнейм',
        'toast.enterRoomCode': 'Введіть код кімнати',
        'toast.copiedCode': 'Код {code} скопійовано',
        'toast.roomCodeFallback': 'Код кімнати: {code}',
        'toast.copiedLink': 'Посилання-запрошення скопійовано!',
    },
};

const UK_SERVER_ERROR_MESSAGES = {
    'Too many requests; please slow down': 'Забагато запитів; будь ласка, зачекайте трохи',
    'Message type is required': 'Не вказано тип повідомлення',
    'Invalid JSON payload': 'Некоректний формат повідомлення',
    'You are already in a room': 'Ви вже перебуваєте в кімнаті',
    'Room capacity must be 2, 3, or 4 players': 'Кількість місць у кімнаті має бути 2, 3 або 4',
    'Room not found': 'Кімнату не знайдено',
    'This game has already started': 'Ця гра вже розпочалася',
    'That nickname is already taken in this room': 'Цей нікнейм уже зайнятий у цій кімнаті',
    'You are already connected to a room': 'Ви вже підключені до кімнати',
    'Room code and rejoin token are required': 'Потрібні код кімнати та токен перепідключення',
    'Room not found or expired': 'Кімнату не знайдено або її термін дії закінчився',
    'Invalid reconnection token': 'Недійсний токен перепідключення',
    'Your seat timed out and cannot be resumed': 'Час на повернення вийшов, місце вже недоступне',
    'You are not in a room': 'Ви не перебуваєте в кімнаті',
    'Only the host can start the game': 'Лише хост може розпочати гру',
    'Only the host can add AI bots': 'Лише хост може додавати ІІ-ботів',
    'Only the host can remove AI bots': 'Лише хост може видаляти ІІ-ботів',
    'Cannot add bots while a round is in progress': 'Не можна додавати ботів під час активного раунду',
    'Cannot remove bots while a round is in progress': 'Не можна видаляти ботів під час активного раунду',
    'Alpha-Plus AI weights are not available on this server': 'Ваги нейромережі Альфа-Плюс відсутні на сервері',
    'Bot playerId is required': 'Не вказано ідентифікатор бота',
    'Only AI bots can be removed': 'Видалити можна лише ІІ-бота',
    'Bot tier is required': 'Потрібно вибрати рівень складності бота',
    'The round is already in progress': 'Раунд уже триває',
    'Need at least 2 players to start': 'Для початку потрібно щонайменше 2 гравці',
    'Wait for disconnected players to reconnect before starting': 'Зачекайте на перепідключення відсутніх гравців перед початком',
    'Tile id is required': 'Не вказано ідентифікатор кістки',
    'Player is not in this room': 'Гравця немає в цій кімнаті',
    'The game has not started yet': 'Гра ще не розпочалася',
    'End must be LEFT or RIGHT': 'Оберіть лівий або правий край ланцюжка',
    'Enter a nickname': 'Введіть нікнейм',
    'Use 1–20 letters or numbers': 'Використовуйте від 1 до 20 літер або цифр',
    'The server is hosting too many rooms': 'На сервері зараз відкрито забагато кімнат',
    'Could not allocate a room code': 'Не вдалося створити код кімнати',
    'This room is full': 'Ця кімната вже заповнена',
    'Kozel supports 2, 3, or 4 players': 'У «Козла» можуть грати 2, 3 або 4 гравці',
    'Not enough tiles to deal this round': 'Недостатньо кісток для роздачі в цьому раунді',
    'The deck contains a duplicate tile': 'Набір містить дубльовану кістку',
    'The first tile must be the opening tile': 'Першою потрібно викласти стартову кістку',
    'Choose the left or right end': 'Оберіть лівий або правий край',
    'That tile does not match this end': 'Ця кістка не підходить до цього краю',
    'You already have a tile you can play': 'У вас уже є кістка, якою можна походити',
    'The boneyard is empty': 'Базар порожній',
    'You have a tile you can play': 'У вас є кістка, якою можна походити',
    'Draw from the boneyard before passing': 'Спочатку візьміть кістку з базару',
    'This round is already over': 'Цей раунд уже завершено',
    'It is not your turn': 'Зараз не ваш хід',
    'You have left this round': 'Ви вже вийшли з цього раунду',
    'That tile is not in your hand': 'Цієї кістки немає у вас на руках',
    'Player is not in this round': 'Гравця немає в цьому раунді',
};

const UK_SERVER_ERROR_CODES = {
    NOT_IN_ROOM: 'Ви не перебуваєте в кімнаті',
    ROOM_NOT_FOUND: 'Кімнату не знайдено',
    ROOM_FULL: 'Ця кімната вже заповнена',
    ROOM_LIMIT: 'Досягнуто ліміту кімнат на сервері',
    ALREADY_IN_ROOM: 'Ви вже перебуваєте в кімнаті',
    ALREADY_STARTED: 'Гра вже розпочалася',
    NOT_HOST: 'Лише хост може виконати цю дію',
    NOT_ENOUGH_PLAYERS: 'Для початку потрібно щонайменше 2 гравці',
    PLAYER_AWAY: 'Зачекайте на перепідключення відсутніх гравців',
    NOT_YOUR_TURN: 'Зараз не ваш хід',
    TILE_NOT_IN_HAND: 'Цієї кістки немає у вас на руках',
    ILLEGAL_MOVE: 'Неприпустимий хід',
    DRAW_NOT_ALLOWED: 'Зараз не можна брати кістку з базару',
    PASS_NOT_ALLOWED: 'Зараз не можна пропускати хід',
    INVALID_NAME: 'Некоректний нікнейм',
    INVALID_MESSAGE: 'Некоректний запит',
    INVALID_RULES: 'Некоректні правила гри',
    BOT_UNAVAILABLE: 'Модель нейромережі Альфа-Плюс недоступна на сервері',
    RECONNECT_FAILED: 'Не вдалося перепідключитися',
    RATE_LIMIT: 'Забагато запитів; будь ласка, зачекайте трохи',
    SEAT_TAKEN: 'Це місце вже зайняте',
    UNKNOWN_TYPE: 'Невідомий тип запиту',
};

let currentLang = loadInitialLanguage();

function loadInitialLanguage() {
    try {
        const stored = window.localStorage.getItem(LANG_KEY);
        if (stored && SUPPORTED_LANGS.includes(stored)) {
            return stored;
        }
    } catch {
        // Ignore storage errors
    }
    return DEFAULT_LANG;
}

export function getLang() {
    return currentLang;
}

export function setLang(lang) {
    if (!SUPPORTED_LANGS.includes(lang)) {
        return false;
    }
    currentLang = lang;
    try {
        window.localStorage.setItem(LANG_KEY, lang);
    } catch {
        // Ignore storage errors
    }
    return true;
}

export function t(key, vars = null) {
    const dict = TRANSLATIONS[currentLang] || TRANSLATIONS[DEFAULT_LANG];
    let text = dict[key] ?? TRANSLATIONS[DEFAULT_LANG][key] ?? key;
    if (vars) {
        for (const [name, value] of Object.entries(vars)) {
            text = text.replaceAll(`{${name}}`, String(value));
        }
    }
    return text;
}

export function formatBotTier(tier) {
    if (!tier) {
        return '';
    }
    const key = `bot.tier.${tier}`;
    const dict = TRANSLATIONS[currentLang] || TRANSLATIONS[DEFAULT_LANG];
    return dict[key] ?? TRANSLATIONS[DEFAULT_LANG][key] ?? tier;
}

export function applyStaticTranslations() {
    document.documentElement.lang = currentLang;
    document.title = t('page.title');

    document.querySelectorAll('[data-i18n]').forEach((el) => {
        const key = el.getAttribute('data-i18n');
        if (key) {
            el.textContent = t(key);
        }
    });

    document.querySelectorAll('[data-i18n-placeholder]').forEach((el) => {
        const key = el.getAttribute('data-i18n-placeholder');
        if (key) {
            el.setAttribute('placeholder', t(key));
        }
    });

    document.querySelectorAll('[data-i18n-aria-label]').forEach((el) => {
        const key = el.getAttribute('data-i18n-aria-label');
        if (key) {
            el.setAttribute('aria-label', t(key));
        }
    });
}

function pluralUk(n, one, few, many) {
    const abs = Math.abs(n);
    const mod10 = abs % 10;
    const mod100 = abs % 100;
    if (mod10 === 1 && mod100 !== 11) {
        return one;
    }
    if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
        return few;
    }
    return many;
}

export function translateServerError(code, message) {
    if (currentLang === 'en') {
        return message || t('toast.actionFailed');
    }
    if (message && UK_SERVER_ERROR_MESSAGES[message]) {
        return UK_SERVER_ERROR_MESSAGES[message];
    }
    if (message && message.startsWith('Unsupported event type: ')) {
        const type = message.slice('Unsupported event type: '.length);
        return `Непідтримуваний тип події: ${type}`;
    }
    if (code && UK_SERVER_ERROR_CODES[code]) {
        return UK_SERVER_ERROR_CODES[code];
    }
    return message || t('toast.actionFailed');
}

export function formatRoundSummary(game) {
    const round = game?.round;
    if (!round) {
        return '';
    }
    if (currentLang === 'en') {
        return round.summary || '';
    }

    const nameById = new Map((game.players || []).map((p) => [p.playerId, p.nickname]));
    const winnerNames = (round.winnerIds || []).map((id) => nameById.get(id) || 'Гравець');
    const winners = winnerNames.join(', ');

    let base;
    if (round.reason === 'EMPTY_HAND') {
        base = winnerNames.length > 1
            ? `${winners} викладають усі кістки й перемагають!`
            : `${winners} викладає всі кістки й перемагає!`;
    } else if (round.tie) {
        const firstWinner = (round.winnerIds || [])[0];
        const pips = firstWinner !== undefined ? (round.remainingPips?.[firstWinner] ?? 0) : 0;
        const pipWord = pluralUk(pips, 'очку', 'очки', 'очок');
        base = `Риба! Нічия між ${winners} (по ${pips} ${pipWord}).`;
    } else {
        const firstWinner = (round.winnerIds || [])[0];
        const pips = firstWinner !== undefined ? (round.remainingPips?.[firstWinner] ?? 0) : 0;
        const pipWord = pluralUk(pips, 'очком', 'очками', 'очками');
        base = `Риба! ${winners} перемагає з ${pips} ${pipWord}.`;
    }

    if (game.matchOver) {
        const goatIds = game.goatPlayerIds || [];
        if (goatIds.length > 0) {
            const goats = goatIds.map((id) => nameById.get(id) || 'Гравець').join(', ');
            return `${base} Матч завершено — Козел: ${goats}!`;
        }
        return `${base} Матч завершено!`;
    }
    return base;
}

export function formatGameStatus(game) {
    if (!game) {
        return '';
    }
    if (currentLang === 'en') {
        return game.status || '';
    }

    const players = game.players || [];
    if (game.phase === 'LOBBY') {
        const count = players.length;
        const minPlayers = game.minPlayers ?? 2;
        if (count < minPlayers) {
            return `Очікування гравців (${count}/${game.maxPlayers})...`;
        }
        if (players.some((p) => !p.connected)) {
            return 'Очікування повернення відключеного гравця...';
        }
        return game.youAreHost
            ? 'Готово! Натисніть «Почати гру», коли всі зберуться.'
            : 'Очікування початку гри від хоста...';
    }

    if (game.phase === 'FINISHED' && game.round) {
        return formatRoundSummary(game);
    }

    const currentPlayer = players.find((p) => p.playerId === game.currentPlayerId);
    const currentName = currentPlayer ? currentPlayer.nickname : 'Гравець';

    if (game.turnPaused) {
        return `Пауза — очікування перепідключення гравця ${currentName}`;
    }

    const chain = game.chain || [];
    if (chain.length === 0) {
        if (game.yourTurn) {
            const openingMatch = typeof game.status === 'string'
                ? game.status.match(/opening tile \((\d+-\d+)\)/)
                : null;
            if (openingMatch) {
                return `Ваш хід — викладіть стартову кістку (${openingMatch[1]})`;
            }
            return 'Ваш хід — викладіть будь-яку кістку для початку';
        }
        return `${currentName} відкриває раунд`;
    }

    if (game.yourTurn) {
        const moves = game.actions?.moves || [];
        if (moves.length === 0) {
            return game.boneyardCount > 0
                ? 'Немає відповідної кістки — візьміть з базару'
                : 'Немає відповідної кістки й базар порожній — пропустіть хід';
        }
        return 'Ваш хід';
    }

    return `Хід гравця ${currentName}`;
}