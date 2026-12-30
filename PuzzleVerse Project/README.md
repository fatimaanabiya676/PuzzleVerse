# PuzzleVerse — Java OOP Edition

Java-first educational puzzle-game website. The browser only draws the screens; **Java decides every rule**: accounts, passwords, sessions, puzzle generation, answer checking, timers, score, coins, level unlocking, progress saving, shop and power-up effects.

## Requirements
JDK 17 or newer. No external libraries, no database.

## Run (Windows PowerShell, inside the `PuzzleVerse Project` folder)
```powershell
mkdir out
javac -encoding UTF-8 --add-modules jdk.httpserver -d out src\*.java
java --add-modules jdk.httpserver -cp out Main
```
Open `http://localhost:8181`. Stop with `Ctrl + C`.

## Optional: run the automatic tests
```powershell
javac -encoding UTF-8 --add-modules jdk.httpserver -cp out -d out tests\GameTests.java
java --add-modules jdk.httpserver -cp out GameTests
```
Also checks username/password rules and avatars. Generates all 1,200 level slots (6 games x 4 difficulties x 50 levels), solves them, and checks levels are distinct, crosswords have no stray words, unlocking, coins and shop rules.

## Login and 4-step sign-up
Login: username + password, optional "Remember my username" (password is never stored in the browser).

Sign-up has 4 steps with a progress bar:
1. **Username** - live "available / taken" check (3 to 15 characters, letters, numbers and _).
2. **Password** - strength meter, rule checklist, confirm password (minimum 8 characters, one letter, one number, not equal to the username).
3. **Profile** - choose an avatar (8 choices), optional display name, optional favourite game.
4. **Review** - check details, press Start playing. New players get 5 welcome coins.

All rules are decided in Java (`AccountValidator`, `Avatar`, `UserManager`). The browser only shows the steps. There is no email, OTP or Gmail verification.

## Game flow
Login/Signup -> Dashboard (6 games) -> Difficulty -> Level 1-50 -> Play -> Result (score + coins + progress).
Quiz also has 4 category tabs (English, Mathematics, IQ & Logic, General Knowledge) on the level map.

| Difficulty | Timer | Coins | Jigsaw pieces | Crossword words |
|---|---|---|---|---|
| Easy | 30 s | 2 | 3x3 = 9 | 3 (first letters given) |
| Medium | 45 s | 3 | 3x4 = 12 | 5 |
| Hard | 60 s | 5 | 4x5 = 20 | 7 |
| Super Hard | 90 s | 8 (provisional) | 5x6 = 30 | 9 |

## The six games (each has its own Java class and its own screen)
1. **Word to Image** (`WordToImageGame`) — a word is shown, tap the matching picture (4/6/6/8 pictures).
2. **Image to Word** (`ImageToWordGame`) — a picture is shown. Easy/Medium: pick the word. Hard/Super Hard: type it.
3. **Jigsaw** (`JigsawGame`) — Java draws a picture, cuts it into pieces; drag and drop them onto the board (or tap a piece, then a slot).
4. **Crossword** (`CrosswordGame`) — Java builds a numbered interlocking grid with Across/Down clues; words lock in automatically when correct.
5. **Quiz** (`QuizGame`) — 4 categories, 50 different questions per category and difficulty.
6. **Memory Matrix** (`MemoryGame`) — flip two cards and match every pair. Java hides the pictures: the browser asks Java to flip one card at a time (`/api/act`), so the layout cannot be read from the page. Grids: Easy 3x4, Medium 4x4, Hard 4x5, Super Hard 5x6. On higher levels wrong cards flip back faster.

## Power-ups (real effects, applied by Java)
| Item | Price | Quiz / Word-Image / Image-Word | Jigsaw | Crossword | Memory Matrix |
|---|---|---|---|---|---|
| Hint Bulb | 10 | text hint | shows finished picture for 3 s | says where a word starts | Peek: shows all hidden cards for a moment |
| Extra Life | 15 | +1 attempt | +15 seconds | +15 seconds | +15 seconds |
| Magic Hand | 20 | removes 1 wrong option (or reveals a letter when typing) | places 1 piece | reveals 1 letter | matches 1 pair |
| Power Bomb | 25 | removes several wrong options (or reveals letters) | places 3 pieces | fills in 1 whole word | matches 2 pairs |

Prices and the Super Hard reward (8 coins) are suggestions; change them in `ShopService.java` / `RewardPolicy.java`.

## OOP concepts
| Concept | Where |
|---|---|
| Encapsulation | `User` — private fields, controlled methods |
| Abstraction | `Game` — abstract class (`buildPuzzle`, `check`, `specialPowerUp` ...) |
| Inheritance | `QuizGame`, `WordToImageGame`, `ImageToWordGame`, `JigsawGame`, `CrosswordGame` extend `Game` |
| Polymorphism | `GameFactory` returns a `Game`; `GameServer` calls the overridden methods without knowing the subclass |

Account classes: `AccountValidator` (all sign-up rules), `Avatar` (enum of avatar choices), `User` (private profile fields), `UserManager`.

Memory game: `MemoryGame` overrides `act()` (one card flip) and `scorePenalty()` from `Game`.

Other classes: `ChoiceSet`, `PictureBank`, `PictureFactory`, `WordBank`, `QuestionBank`, `ProgressService`, `RewardPolicy`, `ShopService`, PBKDF2-HMAC-SHA256 salted passwords (in `UserManager`), `Json`, `GameServer`, `Main`.

## Honest notes
- "Images" in the two picture games are emoji (works offline, no image files). The Jigsaw picture is a landscape drawn by Java as SVG.
- Quiz questions are partly generated (maths, logic) and partly written lists (English, GK). They are fine for a project demo but are not 800 hand-written exam questions.
- Progress saves in `data/users.db` (created on first run). Delete the `data` folder to reset all accounts.
- Old accounts from earlier versions still load (they get the default avatar and their username as display name).
- Old `Quiz|...` progress from the previous version still works; other games start fresh.
