# The Dudes Chess Project

A Java Swing chess game for two players or one player against the computer.

## How to run

From the project folder containing `Main.java`, run:

```bash
javac Main.java
java Main
```

## How to Play - Player vs. Player

White moves first. Click a piece and then its destination, or drag the piece to the destination square. The game highlights a king in check, rejects moves that leave your king in check, and announces checkmate or stalemate.

## How to Play — AI Chess Player

Choose **Game → Play vs. Computer**. You can choose for the computer to be White or Black. The computer will make moves automatically upon game start if it is White. 

The computer considers each legal move and looks for checkmate. It scores captures based on the value of the piece taken and the most valuable piece the player could capture in reply. When the material scores are close, it favors checks and moves toward the center.

In computer mode, **Undo** takes back your move and the computer’s reply so you can try a different move. **Save Game** and **Load Game** remember the opponent and move history. Choose **Game → New Game** to start a two-player game.

## Settings

Choose **Settings → Customize Board** to change the board colors, piece style, or board size. Try our custom images! You can add your own custom images by putting them in the "Images" folder and renaming them to the correct piece.

## Run the tests

From the project folder, run:

```bash
javac Main.java GUI/GuiFeaturesTest.java
java -D java.awt.headless=true GUI.GuiFeaturesTest
```

The tests cover legal computer replies, Fool’s Mate, Undo, save/load, computer AI, and GUI behavior. A successful run prints `All GUI-feature regression checks passed.`

## Class information

- Texas State University
- CS 3354 — Object-Oriented Programming
- Fall 2026

## Team members

- yqy19 | Mercury Ruane (@MercuryRuane)
- qjn16 | Rue Taylor (@Birvenev)
- puc14 | Josue Castillo (@josuesaulcastillo)
