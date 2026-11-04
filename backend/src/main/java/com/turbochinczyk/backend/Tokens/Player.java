package com.turbochinczyk.backend.Tokens;

import com.turbochinczyk.backend.Board;
import com.turbochinczyk.backend.Game;

public class Player extends Token{
    private final Game.Turn color;
    private final Board board;
    public final int id;

    public Player(Game.Turn color, Board board, int id){
        this.color = color;
        this.board = board;
        this.id = id;
    }
    //teleportacja gracza jak przy spawnie
    public void go(int i){
        board.changeBoardToken(board.getTokenPos(this), new EmptySpace());
        board.changeBoardToken(i, this);
    }
    //prosty ruch do przodu używany przy ruchu gracza
    public void move(int i){
        int pos = board.getTokenPos(this);
        board.changeBoardToken(pos, new EmptySpace());
        pos+=i;
        if(pos >= 52){
            pos -=52;
        }
        board.changeBoardToken(pos, this);
    }

    public Game.Turn getColor(){
        return this.color;
    }

}
