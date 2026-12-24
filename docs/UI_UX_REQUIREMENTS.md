# DecideIt UI/UX Requirements

## Design vision

DecideIt should feel like a premium pocket instrument for everyday choices: fast to start, satisfying to use, and quiet enough for classrooms, dinners, and work.

## Target audience

People who need a fair, low-friction decision: individuals, couples, families, friends, students, teachers, and professionals.

## UX principles

- Start deciding immediately.
- One primary action per screen.
- Recognition over recall: recent wheels, templates, and tools stay visible.
- Progressive disclosure for weights, elimination, and advanced editing.
- Immediate feedback through motion, haptics, and announced results.
- Mistakes are reversible: undo elimination, confirm delete, keep editing.
- Accessibility is part of the default design.

## Navigation architecture

Bottom navigation, four destinations:

1. **Home** — hero wheel, spin, create, recents, tool shortcuts
2. **Wheels** — saved library, favorites, search, templates entry
3. **Tools** — coin, dice, number, yes/no, names, teams, fingers
4. **History** — searchable decision log

Secondary destinations: editor, spin, templates, settings, onboarding, individual tools.

Settings is reached from Home, not from a fifth tab.

## Screen inventory

| Screen | Responsibility |
| --- | --- |
| Splash | Native brand launch |
| Onboarding | Optional, skippable, one interactive wheel demo |
| Home | Fastest path to a decision |
| Spin | Primary wheel experience and result |
| Editor | Create/edit with live preview |
| Wheels | Personal library |
| Templates | Ready-made starting points |
| Tools hub | Discover secondary tools |
| Coin / Dice / Number / Yes-No / Names / Teams / Fingers | Focused decision tools |
| History | Review and reopen past results |
| Settings | Appearance, sound, haptics, motion, data |

## User journeys

1. New user opens app → optional onboarding or skip → Home hero wheel → Spin → result.
2. Returning user → Home recent wheel → Spin.
3. Create wheel → editor with preview → Save and spin.
4. Group together → Tools → Finger chooser, with tap-to-pick fallback.
5. Review yesterday’s choice → History → reopen wheel if it still exists.

## Interaction requirements

- Spin button and flick/tap on the wheel both start a spin.
- Result is announced to TalkBack.
- Elimination can remove the winner and spin again.
- Tools provide a visible button alternative to gestures.
- Reduced motion reveals results without long travel.

## UI states

Every applicable screen handles default, loading, empty, error, disabled, selected, pressed, focused, success, invalid input, interrupted animation, and restored state.

## Accessibility

WCAG AA contrast where applicable, 48dp targets, scalable text, TalkBack labels, result announcements, RTL start/end spacing, and non-gesture alternatives.
