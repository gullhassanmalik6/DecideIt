# UI Implementation Status

**Updated:** 23 December 2026

Screens are not marked complete until they are implemented and visually verified.

| Screen | Design | Implementation | Visual verification | Notes |
| --- | --- | --- | --- | --- |
| Splash | Creamy pink | Native splash, pink brand colors | Pending | No artificial delay |
| Onboarding | Creamy pink | Implemented, skippable | Pending | Interactive demo wheel |
| Home | Creamy pink | Implemented | Device screenshot captured | Pink background, pink icons, Fredoka type |
| Spin / Result | Creamy pink | Implemented | Pending | Cheer and confetti on result |
| Editor | Creamy pink | Implemented | Pending | Live preview, bulk paste, weights |
| Wheels | Creamy pink | Implemented | Pending | Search, favorites, recent/name sort |
| Templates | Creamy pink | Implemented | Pending | Search and live mini wheels |
| Tools hub | Creamy pink | Implemented | Device screenshot captured | Pink icons; tiles later switched to stacked labels |
| Coin | Creamy pink | Implemented | Device screenshot captured | Distinct Heads/Tails faces, 3D flip, confetti |
| Dice | Creamy pink | Implemented | Pending | Faces stay visible, then roll |
| Truth or Dare | Creamy pink | Implemented | Pending | Hidden number, Truth on hit, Dare on miss |
| Yes or No | Creamy pink | Implemented | Pending | Glowing orb and playful answers |
| Bunny race | Creamy pink | Implemented | Pending | Up to 10 names, 100-cell board, 4 snakes, tap to move |
| Teams | Creamy pink | Implemented | Pending | Make teams, starter spin, different sharer spin |
| Fingers | Creamy pink | Implemented | Pending | First winner and last finger play tic-tac-toe |
| History | Creamy pink | Implemented | Pending | Search; tool results stay readable |
| Settings | Creamy pink | Implemented | Pending | Sound, haptics, reduce motion |

## Components

- Design tokens: creamy pink in `values/` and `values-night/`
- Bottom navigation: 4 destinations, pink icons
- WheelView: custom Canvas wheel with pink rim and hub
- CoinView, DiceBoardView, FingerChooserView, BunnyBoardView, LudoDiceView, TicTacToeView, MagicOrbView
- Fredoka: bundled variable font
- Original drop, cheer, and hiss sounds

## Known issues

- Full visual verification of every rebuilt game is still incomplete.
- Landscape-specific layouts are not yet added; portrait layouts rely on scrolling and weighted sizing.
- Palette chips currently show names, not color swatches.

## Testing status

- `:app:assembleDebug` succeeded.
- `:app:testDebugUnitTest` succeeded, including new bunny, team, tic-tac-toe, and coin checks.
- Device screenshots captured for Home, Tools, and Coin flip.
- Remaining game screens were installed on the phone, then the device left DecideIt before those screens could be walked through.
