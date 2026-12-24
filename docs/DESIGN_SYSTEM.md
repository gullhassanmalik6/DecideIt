# DecideIt Design System

## Vision

A creamy pink playground around a living wheel. The interface stays bubbly, bright, and easy to read so every game feels playful on a phone.

## Color tokens

Semantic names live in `values/colors.xml` and `values-night/colors.xml`. Screens must use theme attributes or these tokens, never one-off hex values.

| Token | Light | Dark | Role |
| --- | --- | --- | --- |
| primary | `#E85A8C` | `#FF8FB8` | Primary actions, selected nav, pink icons |
| secondary | `#7EB6E8` | `#8EC8F0` | Baby blue support |
| surface | `#FFE8F0` | `#2A1820` | Creamy pink app background |
| surfaceContainer | `#FFF4F8` | `#3A222C` | Sheets, search, tiles |
| onSurface | `#4A2434` | `#FFE8F0` | Primary text |
| onSurfaceVariant | `#8A5A6C` | `#E0B4C4` | Supporting text |
| outline | `#F0C4D4` | `#6A4454` | Hairlines |
| error | `#C6284A` | `#FFB4C4` | Validation |
| success | `#2F8F6B` | `#8FCBAA` | Confirmation |
| warning | `#D97706` | `#F0B36A` | Caution |

Wheel palettes remain in `WheelColors`: Warm, Ocean, Forest, Berry. Slice text uses luminance contrast, not color alone; labels also carry the option name or index.

## Typography

One family: **Fredoka** (SIL OFL 1.1), a rounded bubbly display face.

| Style | Size | Use |
| --- | --- | --- |
| Display | 34sp | Rare brand moments |
| Title | 24sp | Screen titles |
| Section | 17sp | Group labels |
| Body | 16sp | Primary reading text |
| Supporting | 14sp | Secondary copy |
| Caption | 12sp | Metadata |
| Button | 16sp | Actions |
| Result | 36sp | Decision outcome |
| Numeric | 56sp | Dice totals and big results |

## Motion and feedback

- Touch plays a short water-drop sound when Sound is on.
- Wins and reveals play a cheer and a confetti burst.
- Reduce motion skips long flips, rolls, and hops.
- Coin, dice, orb, bunny, and tic-tac-toe use custom Canvas views with a lifted 3D look.

## Games

- Coin: distinct gold Heads and blue Tails faces, 3D flip.
- Dice: faces stay on screen, then roll.
- Truth or Dare: guess the hidden number.
- Yes or No: glowing orb.
- Bunny race: up to 10 names, 1–100 board, four snakes, tap dice then tap bunny.
- Teams: make teams, spin starter, spin a different sharer.
- Finger chooser: first winner and last finger play tic-tac-toe.
