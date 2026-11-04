package com.turbochinczyk.backend;

public class Game {

    public enum Turn {
        Red,
        Blue,
        Yellow,
        Green;

        private static final Turn[] TURNS = values();

        public Turn next() {
            return TURNS[(this.ordinal() + 1) % TURNS.length];
        }

        public static Turn random() {
            return TURNS[(int)(Math.random() * TURNS.length)];
        }

    }
    
    private Turn turn;

    public void nextTurn(){
        this.turn = this.turn.next();
    }

    public static int rollDice(){
        return (int) (Math.random() * 6)+1;
    }

    public void handleRoll(int dice){


        if(dice == 6){
            System.out.println("Rolled a 6! You get another turn.");
            handleRoll(rollDice());
        } else {
            nextTurn();
        }
    }

    private void chooseStartPlayer(){
        this.turn = Game.Turn.random();
    }
    private Board board;

    public Game(){
        this.board = new Board();
        chooseStartPlayer();
    }

    public static Game initializeGame(){
        Game game = new Game();
        game.chooseStartPlayer();
        return game;
    }

    public void playerTurnSequence(){
        System.out.println("Current turn: " + this.turn);
        int dice = rollDice();
        System.out.println("Rolled dice: " + dice);

        handleRoll(dice);
    }

    public static void main(String[] args){
        Game game = initializeGame();
        System.out.println(game.turn);
        int dice = rollDice();
        System.out.println(dice);
        game.nextTurn();
        System.out.println(game.turn);
    }
}
