# The Dudes Chess Project

A Java Swing chess game for two players or one player against the computer.

## How to run

From the project folder containing `Main.java`, run:

```bash
javac Main.java
java Main
```

## How to play

White moves first. Click a piece and then its destination, or drag the piece to the destination square. The game highlights a king in check, rejects moves that leave your king in check, and announces checkmate or stalemate.

## Extra Credit B — AI Chess Player

Choose **Game → Play vs. Computer**. You play White, and the computer plays Black. To try it, move your pawn from **E2 to E4**. Black replies automatically, and both moves appear in the history panel.

The computer considers each legal Black move and looks for checkmate. It scores captures based on the value of the piece taken and the most valuable piece White could capture in reply. When the material scores are close, it favors checks and moves toward the center.

In computer mode, **Undo** takes back your move and Black’s reply so you can try a different move. **Save Game** and **Load Game** remember the opponent and move history. Choose **Game → New Game** to start a two-player game.

## Settings

Choose **Settings → Customize Board** to change the board colors, piece style, or board size.

## Run the tests

From the project folder, run:

```bash
javac Main.java GUI/GuiFeaturesTest.java
java -Djava.awt.headless=true GUI.GuiFeaturesTest
```

The tests cover legal computer replies, Fool’s Mate, Undo, save/load, and GUI behavior. A successful run prints `All GUI-feature regression checks passed.`

## Class information

- Texas State University
- CS 3354 — Object-Oriented Programming
- Fall 2026

## Team members

- yqy19 | Mercury Ruane (@MercuryRuane)
- qjn16 | Rue Taylor (@Birvenev)
- puc14 | Josue Castillo (@josuesaulcastillo)
