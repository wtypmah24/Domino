package com.domino.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class GameState {

    private final List<PlayerState> players;
    private final ArrayDeque<DominoTile> boneyard;
    private final List<PlacedTile> chain = new ArrayList<>();
    private int currentIndex;
    private int leftEnd;
    private int rightEnd;
    private ChainDirection leftDirection = ChainDirection.LEFT;
    private ChainDirection rightDirection = ChainDirection.RIGHT;
    private boolean leftAutoVertical;
    private boolean rightAutoVertical;
    private int openingTileId = -1;
    private String openingPlayerId;
    private GamePhase phase = GamePhase.PLAYING;
    private RoundResult result;

    GameState(List<PlayerState> players, ArrayDeque<DominoTile> boneyard) {
        this.players = Collections.unmodifiableList(new ArrayList<>(players));
        this.boneyard = boneyard;
    }

    public List<PlayerState> players() {
        return players;
    }

    public PlayerState player(String playerId) {
        for (PlayerState player : players) {
            if (player.id().equals(playerId)) {
                return player;
            }
        }
        throw new GameException(GameErrorCode.NOT_IN_ROOM, "Player is not in this round");
    }

    public PlayerState current() {
        return players.get(currentIndex);
    }

    public String currentPlayerId() {
        return current().id();
    }

    public int currentIndex() {
        return currentIndex;
    }

    public List<DominoTile> boneyard() {
        return Collections.unmodifiableList(new ArrayList<>(boneyard));
    }

    public int boneyardCount() {
        return boneyard.size();
    }

    public List<PlacedTile> chain() {
        return Collections.unmodifiableList(chain);
    }

    public boolean chainOpen() {
        return !chain.isEmpty();
    }

    public int leftEnd() {
        return leftEnd;
    }

    public int rightEnd() {
        return rightEnd;
    }

    public ChainDirection leftDirection() {
        return leftDirection;
    }

    public ChainDirection rightDirection() {
        return rightDirection;
    }

    public boolean leftAutoVertical() {
        return leftAutoVertical;
    }

    public boolean rightAutoVertical() {
        return rightAutoVertical;
    }

    public int openingTileId() {
        return openingTileId;
    }

    public String openingPlayerId() {
        return openingPlayerId;
    }

    public GamePhase phase() {
        return phase;
    }

    public RoundResult result() {
        return result;
    }

    void setCurrentIndex(int currentIndex) {
        this.currentIndex = currentIndex;
    }

    void setEnds(int leftEnd, int rightEnd) {
        this.leftEnd = leftEnd;
        this.rightEnd = rightEnd;
    }

    void setLeftEnd(int leftEnd) {
        this.leftEnd = leftEnd;
    }

    void setRightEnd(int rightEnd) {
        this.rightEnd = rightEnd;
    }

    void setLeftDirection(ChainDirection leftDirection) {
        this.leftDirection = leftDirection;
    }

    void setRightDirection(ChainDirection rightDirection) {
        this.rightDirection = rightDirection;
    }

    void setLeftAutoVertical(boolean leftAutoVertical) {
        this.leftAutoVertical = leftAutoVertical;
    }

    void setRightAutoVertical(boolean rightAutoVertical) {
        this.rightAutoVertical = rightAutoVertical;
    }

    void setOpening(String playerId, int tileId) {
        this.openingPlayerId = playerId;
        this.openingTileId = tileId;
    }

    void addToRight(PlacedTile tile) {
        chain.add(tile);
    }

    void addToLeft(PlacedTile tile) {
        chain.add(0, tile);
    }

    DominoTile drawOne() {
        DominoTile tile = boneyard.pollFirst();
        if (tile == null) {
            throw new GameException(GameErrorCode.DRAW_NOT_ALLOWED, "The boneyard is empty");
        }
        return tile;
    }

    void finish(RoundResult result) {
        this.phase = GamePhase.FINISHED;
        this.result = result;
    }
}
