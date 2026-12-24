# Asset Licenses

Date obtained for all assets below: 23 December 2026.

## Fonts

### Plus Jakarta Sans
- **Asset name:** Plus Jakarta Sans Regular, Medium, SemiBold, Bold, ExtraBold
- **Original source URL:** https://github.com/tokotype/PlusJakartaSans
- **Creator:** Gumpita Rahayu / Tokotype, Plus Jakarta Sans Project Authors
- **License:** SIL Open Font License 1.1
- **License URL:** https://openfontlicense.org
- **Attribution requirement:** Include copyright notice and OFL text with the font software
- **Local file path:** `app/src/main/res/font/plusjakartasans_*.ttf`, license copy `docs/licenses/PlusJakartaSans-OFL.txt`
- **Purpose:** Application typography
- **Modifications made:** None
- **Commercial use:** Permitted when bundled with software

### Fredoka
- **Asset name:** Fredoka variable font
- **Original source URL:** https://github.com/google/fonts/tree/main/ofl/fredoka
- **Creator:** The Fredoka Project Authors
- **License:** SIL Open Font License 1.1
- **License URL:** https://openfontlicense.org
- **Attribution requirement:** Include copyright notice and OFL text with the font software
- **Local file path:** `app/src/main/res/font/fredoka.ttf`, license copy `docs/licenses/Fredoka-OFL.txt`
- **Purpose:** Bubbly application typography
- **Modifications made:** None
- **Commercial use:** Permitted when bundled with software

## Sounds

### Original game sounds
- **Asset name:** `sfx_drop`, `sfx_cheer`, `sfx_hiss`, `sfx_lose`, plus existing `sfx_coin`, `sfx_dice`, `sfx_tap`
- **Original source URL:** Created for DecideIt
- **Creator:** DecideIt project
- **License:** Original project audio
- **Purpose:** Water-drop touches, win cheers, snake hiss, losing “oh no”, coin and dice feedback
- **Modifications made:** Generated as short PCM WAV files; `sfx_lose` spoken with the system voice and stored as 22.05 kHz mono PCM

## Icons

### Lucide Icons
- **Asset name:** house, layers, layout-grid, clock-3, settings, plus, search, share-2, trash, copy, pencil, ellipsis, x, chevron-left, chevron-up, chevron-down, rotate-cw, star, coins, dice-5, dices, hash, circle-dot, users, shuffle, hand, check, sparkles, sliders-horizontal, list-plus, rotate-ccw, eraser, badge-check
- **Original source URL:** https://github.com/lucide-icons/lucide
- **Creator:** Lucide Icons and Contributors; some icons derived from Feather by Cole Bemis
- **License:** ISC; Feather-derived icons also MIT
- **License URL:** https://lucide.dev/license
- **Attribution requirement:** Preserve copyright and permission notices in copies of the icon software. A visible in-app credit is not required for ordinary UI use; notices are retained in `docs/licenses/Lucide-LICENSE.txt`.
- **Local file path:** SVG sources in `app/src/main/assets/icons/lucide/`; VectorDrawables in `app/src/main/res/drawable/ic_*.xml`
- **Purpose:** Navigation, actions, and tool identity
- **Modifications made:** Converted from SVG stroke icons to Android VectorDrawables; stroke color set for tinting
- **Commercial use:** Permitted
- **Note:** `trash-2`, `circle-help`, and `history` returned 404 from the Lucide GitHub raw path on the download date. `trash` and `clock-3` were used instead.

## Original assets

### Wheel pointer
- **Asset name:** `ic_pointer`
- **Original source URL:** Created for DecideIt
- **Creator:** DecideIt project
- **License:** Original project artwork
- **Purpose:** Wheel pointer
- **Modifications made:** Pointer recolored for the creamy pink system
- **Bunny tool icon:** original VectorDrawable `ic_tool_bunny`

### App logo
- **Asset name:** `app_logo`, launcher icons, splash mark
- **Original source URL:** Provided by the project owner
- **Creator:** Provided for DecideIt
- **License:** Used as the project app icon at the owner's request
- **Local file path:** `app/src/main/res/drawable-nodpi/app_logo.png`
- **Purpose:** Launcher icon and splash mark
- **Modifications made:** Resized for launcher densities and inset for adaptive icons
