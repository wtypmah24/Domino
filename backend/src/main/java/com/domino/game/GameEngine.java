package com.domino.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class GameEngine {

    private final GameRules rules;
    private final ScoringService scoring;

    public GameEngine(GameRules rules, ScoringService scoring) {
        this.rules = rules;
        this.scoring = scoring;
        rules.validateConfiguredHands();
    }

    public GameRules rules() {
        return rules;
    }

    public GameState start(List<String> playerIds, Random random) {
        List<DominoTile> deck = new ArrayList<>(TileSet.standard());
        Collections.shuffle(deck, random);
        return deal(playerIds, deck);
    }

    public GameState deal(List<String> playerIds, List<DominoTile> deck) {
        if (playerIds.size() < 2 || playerIds.size() > 4) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Kozel supports 2, 3, or 4 players");
        }
        int handSize = rules.handSize(playerIds.size());
        if (deck.size() < handSize * playerIds.size()) {
            throw new GameException(GameErrorCode.INVALID_RULES, "Not enough tiles to deal this round");
        }
        Set<Integer> seen = new HashSet<>();
        for (DominoTile tile : deck) {
            if (!seen.add(tile.id())) {
                throw new GameException(GameErrorCode.INVALID_RULES, "The deck contains a duplicate tile");
            }
        }
        List<PlayerState> players = new ArrayList<>();
        for (String playerId : playerIds) {
            players.add(new PlayerState(playerId));
        }
        int cursor = 0;
        for (int round = 0; round < handSize; round++) {
            for (PlayerState player : players) {
                player.add(deck.get(cursor++));
            }
        }
        ArrayDeque<DominoTile> boneyard = new ArrayDeque<>(deck.subList(cursor, deck.size()));
        GameState state = new GameState(players, boneyard);
        assignOpening(state);
        return state;
    }

    public List<LegalMove> legalMoves(GameState state, String playerId) {
        if (state.phase() != GamePhase.PLAYING || !state.currentPlayerId().equals(playerId)) {
            return List.of();
        }
        PlayerState player = state.player(playerId);
        if (player.abandoned()) {
            return List.of();
        }
        if (!state.chainOpen()) {
            if (!rules.mustPlayOpeningTile()) {
                return player.hand().stream().map(tile -> new LegalMove(tile.id(), null)).toList();
            }
            if (player.owns(state.openingTileId())) {
                return List.of(new LegalMove(state.openingTileId(), null));
            }
            return List.of();
        }
        List<LegalMove> moves = new ArrayList<>();
        for (DominoTile tile : player.hand()) {
            if (tile.matches(state.leftEnd())) {
                moves.add(new LegalMove(tile.id(), ChainEnd.LEFT));
            }
            if (tile.matches(state.rightEnd())) {
                moves.add(new LegalMove(tile.id(), ChainEnd.RIGHT));
            }
        }
        return List.copyOf(moves);
    }

    public void play(GameState state, String playerId, int tileId, ChainEnd end) {
        play(state, playerId, tileId, end, null, null);
    }

    public void play(
            GameState state,
            String playerId,
            int tileId,
            ChainEnd end,
            ChainDirection direction,
            Boolean autoVertical
    ) {
        ensureTurn(state, playerId);
        PlayerState player = state.player(playerId);
        DominoTile tile = tileInHand(player, tileId);
        if (!state.chainOpen()) {
            if (rules.mustPlayOpeningTile() && tileId != state.openingTileId()) {
                throw new GameException(GameErrorCode.ILLEGAL_MOVE, "The first tile must be the opening tile");
            }
            player.take(tileId);
            state.addToRight(new PlacedTile(tile.id(), tile.a(), tile.b(), tile.isDouble(), ChainDirection.ANCHOR));
            state.setEnds(tile.a(), tile.b());
            state.setLeftDirection(ChainDirection.LEFT);
            state.setRightDirection(ChainDirection.RIGHT);
            state.setLeftAutoVertical(false);
            state.setRightAutoVertical(false);
        } else {
            if (end == null) {
                throw new GameException(GameErrorCode.ILLEGAL_MOVE, "Choose the left or right end");
            }
            int open = end == ChainEnd.LEFT ? state.leftEnd() : state.rightEnd();
            if (!tile.matches(open)) {
                throw new GameException(GameErrorCode.ILLEGAL_MOVE, "That tile does not match this end");
            }
            ChainDirection placedDir = resolvePlacementDirection(state, end, direction);
            player.take(tileId);
            int outward = tile.otherEnd(open);
            if (end == ChainEnd.RIGHT) {
                state.addToRight(new PlacedTile(tile.id(), open, outward, tile.isDouble(), placedDir));
                state.setRightEnd(outward);
                state.setRightDirection(placedDir);
                if (autoVertical != null) {
                    state.setRightAutoVertical(autoVertical);
                } else if (direction != null) {
                    state.setRightAutoVertical(false);
                }
            } else {
                state.addToLeft(new PlacedTile(tile.id(), outward, open, tile.isDouble(), placedDir));
                state.setLeftEnd(outward);
                state.setLeftDirection(placedDir);
                if (autoVertical != null) {
                    state.setLeftAutoVertical(autoVertical);
                } else if (direction != null) {
                    state.setLeftAutoVertical(false);
                }
            }
        }
        if (player.hand().isEmpty()) {
            finish(state, RoundEndReason.EMPTY_HAND, List.of(playerId));
            return;
        }
        advanceTurn(state);
        resolveBlocked(state);
    }

    public void setChainDirection(GameState state, String playerId, ChainEnd end, ChainDirection direction) {
        if (state.phase() != GamePhase.PLAYING) {
            throw new GameException(GameErrorCode.ILLEGAL_MOVE, "This round is already over");
        }
        if (!state.chainOpen()) {
            throw new GameException(GameErrorCode.ILLEGAL_MOVE, "Place the opening tile first");
        }
        PlayerState player = state.player(playerId);
        if (player.abandoned()) {
            throw new GameException(GameErrorCode.NOT_YOUR_TURN, "You have left this round");
        }
        if (end == null) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "End must be LEFT or RIGHT");
        }
        if (direction == null || !direction.isGrowthDirection()) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Direction must be UP, DOWN, LEFT, or RIGHT");
        }
        validateDirectionForEnd(state, end, direction);
        if (end == ChainEnd.LEFT) {
            state.setLeftDirection(direction);
            state.setLeftAutoVertical(false);
        } else {
            state.setRightDirection(direction);
            state.setRightAutoVertical(false);
        }
    }

    private ChainDirection resolvePlacementDirection(GameState state, ChainEnd end, ChainDirection requested) {
        if (requested == null) {
            return end == ChainEnd.LEFT ? state.leftDirection() : state.rightDirection();
        }
        if (!requested.isGrowthDirection()) {
            throw new GameException(GameErrorCode.INVALID_MESSAGE, "Direction must be UP, DOWN, LEFT, or RIGHT");
        }
        validateDirectionForEnd(state, end, requested);
        return requested;
    }

    private void validateDirectionForEnd(GameState state, ChainEnd end, ChainDirection direction) {
        PlacedTile tip = end == ChainEnd.LEFT
                ? state.chain().get(0)
                : state.chain().get(state.chain().size() - 1);
        ChainDirection tipDir = tip.direction();
        ChainDirection forbidden;
        if (tipDir == null || tipDir == ChainDirection.ANCHOR) {
            forbidden = end == ChainEnd.LEFT ? ChainDirection.RIGHT : ChainDirection.LEFT;
        } else {
            forbidden = tipDir.opposite();
        }
        if (direction == forbidden) {
            throw new GameException(GameErrorCode.ILLEGAL_MOVE, "Cannot reverse chain back onto the previous tile");
        }
    }

    public DominoTile draw(GameState state, String playerId) {
        ensureTurn(state, playerId);
        if (!legalMoves(state, playerId).isEmpty()) {
            throw new GameException(GameErrorCode.DRAW_NOT_ALLOWED, "You already have a tile you can play");
        }
        if (state.boneyardCount() == 0) {
            throw new GameException(GameErrorCode.DRAW_NOT_ALLOWED, "The boneyard is empty");
        }
        DominoTile drawn = state.drawOne();
        state.player(playerId).add(drawn);
        resolveBlocked(state);
        return drawn;
    }

    public void pass(GameState state, String playerId) {
        ensureTurn(state, playerId);
        if (!legalMoves(state, playerId).isEmpty()) {
            throw new GameException(GameErrorCode.PASS_NOT_ALLOWED, "You have a tile you can play");
        }
        if (state.boneyardCount() > 0) {
            throw new GameException(GameErrorCode.PASS_NOT_ALLOWED, "Draw from the boneyard before passing");
        }
        resolveBlocked(state);
        if (state.phase() == GamePhase.FINISHED) {
            return;
        }
        advanceTurn(state);
    }

    public void abandon(GameState state, String playerId) {
        PlayerState player = state.player(playerId);
        player.abandon();
        if (state.phase() != GamePhase.PLAYING) {
            return;
        }
        if (!state.chainOpen()) {
            if (!assignOpening(state)) {
                finishBlocked(state);
            }
            return;
        }
        if (state.currentPlayerId().equals(playerId)) {
            advanceTurn(state);
        }
        resolveBlocked(state);
    }

    private void ensureTurn(GameState state, String playerId) {
        if (state.phase() != GamePhase.PLAYING) {
            throw new GameException(GameErrorCode.ILLEGAL_MOVE, "This round is already over");
        }
        if (!state.currentPlayerId().equals(playerId)) {
            throw new GameException(GameErrorCode.NOT_YOUR_TURN, "It is not your turn");
        }
        if (state.player(playerId).abandoned()) {
            throw new GameException(GameErrorCode.NOT_YOUR_TURN, "You have left this round");
        }
    }

    private DominoTile tileInHand(PlayerState player, int tileId) {
        for (DominoTile tile : player.hand()) {
            if (tile.id() == tileId) {
                return tile;
            }
        }
        throw new GameException(GameErrorCode.TILE_NOT_IN_HAND, "That tile is not in your hand");
    }

    private void advanceTurn(GameState state) {
        int count = state.players().size();
        for (int step = 0; step < count; step++) {
            state.setCurrentIndex((state.currentIndex() + 1) % count);
            if (!state.current().abandoned()) {
                return;
            }
        }
    }

    private void resolveBlocked(GameState state) {
        if (state.phase() != GamePhase.PLAYING || !state.chainOpen() || state.boneyardCount() > 0) {
            return;
        }
        for (PlayerState player : state.players()) {
            if (player.abandoned()) {
                continue;
            }
            if (holdsMatch(state, player)) {
                return;
            }
        }
        finishBlocked(state);
    }

    private boolean holdsMatch(GameState state, PlayerState player) {
        for (DominoTile tile : player.hand()) {
            if (tile.matches(state.leftEnd()) || tile.matches(state.rightEnd())) {
                return true;
            }
        }
        return false;
    }

    private void finishBlocked(GameState state) {
        Map<String, Integer> pips = pipMap(state);
        List<String> contenders = state.players().stream()
                .filter(player -> !player.abandoned())
                .map(PlayerState::id)
                .toList();
        if (contenders.isEmpty()) {
            contenders = state.players().stream().map(PlayerState::id).toList();
        }
        int lowest = contenders.stream().mapToInt(pips::get).min().orElse(0);
        List<String> winners = contenders.stream().filter(id -> pips.get(id) == lowest).toList();
        finish(state, RoundEndReason.BLOCKED, winners);
    }

    private void finish(GameState state, RoundEndReason reason, List<String> winnerIds) {
        state.finish(scoring.score(pipMap(state), reason, winnerIds, rules));
    }

    private Map<String, Integer> pipMap(GameState state) {
        Map<String, Integer> pips = new LinkedHashMap<>();
        for (PlayerState player : state.players()) {
            pips.put(player.id(), player.pips());
        }
        return pips;
    }

    /**
     * @return false when nobody left in the round still holds a tile
     */
    private boolean assignOpening(GameState state) {
        record Candidate(String playerId, DominoTile tile) {
        }
        List<Candidate> doubles = new ArrayList<>();
        List<Candidate> all = new ArrayList<>();
        for (PlayerState player : state.players()) {
            if (player.abandoned()) {
                continue;
            }
            for (DominoTile tile : player.hand()) {
                Candidate candidate = new Candidate(player.id(), tile);
                all.add(candidate);
                if (tile.isDouble()) {
                    doubles.add(candidate);
                }
            }
        }
        if (all.isEmpty()) {
            return false;
        }
        Comparator<Candidate> byDoubleRank = Comparator.comparingInt(candidate -> candidate.tile().a());
        Comparator<Candidate> byWeight = Comparator
                .comparingInt((Candidate candidate) -> candidate.tile().pips())
                .thenComparingInt(candidate -> candidate.tile().b())
                .thenComparingInt(candidate -> candidate.tile().a());
        Candidate chosen;
        if (rules.opening() == OpeningRule.HIGHEST_DOUBLE) {
            chosen = doubles.isEmpty()
                    ? all.stream().max(byWeight).orElseThrow()
                    : doubles.stream().max(byDoubleRank).orElseThrow();
        } else {
            chosen = doubles.isEmpty()
                    ? all.stream().min(byWeight).orElseThrow()
                    : doubles.stream().min(byDoubleRank).orElseThrow();
        }
        state.setOpening(chosen.playerId(), chosen.tile().id());
        for (int i = 0; i < state.players().size(); i++) {
            if (state.players().get(i).id().equals(chosen.playerId())) {
                state.setCurrentIndex(i);
                break;
            }
        }
        return true;
    }
}
