# DecideIt Product Requirements

**Status:** Reconstructed working PRD  
**Date:** 23 December 2026

The file `docs/PRODUCT_REQUIREMENTS.md` was requested as the approved source of truth, but it was not present in the repository when UI/UX work began. This document reconstructs the product scope from:

1. The 23 December 2026 UI/UX brief, which lists the full DecideIt feature set.
2. The earlier wheel-MVP engineering specification used to build the current application.

Where those sources conflict, the later UI/UX brief is treated as the current product direction. Conflicts are called out explicitly.

## Product

- **Name:** DecideIt
- **Tagline:** Let the wheel decide.
- **Purpose:** Help people make everyday decisions quickly, fairly, and enjoyably.
- **Audience:** Individuals, couples, families, friends, students, teachers, and professionals.
- **Constraints:** Offline-first, no account required, not a gambling product, not a social network.

## Core experience

Create a wheel → add options → spin → see the result.

The spinning wheel is the primary product. Additional tools support the same job: making a choice without overthinking.

## Included functionality

- Interactive spinning wheel
- Custom wheel creation and editing
- Wheel customization, including palettes
- Weighted probabilities
- Elimination mode
- Saved wheels, including favorites, search, and sorting
- Ready-made templates
- Coin flip
- Dice roller
- Random number generator
- Yes or No
- Random name picker
- Random team generator
- Finger chooser
- Decision history
- Settings
- Native share sheet

## Deferred / future

- Premium subscriptions and cosmetic packs
- Cloud sync
- Import/export of wheel files
- Custom app icons
- Accounts

## Decision rules

- Standard mode: every remaining option is eligible. Equal weights produce equal probability.
- Weighted mode: slice size and selection probability follow the option weight.
- Elimination mode: a selected option is removed from the current session until the wheel is reset.
- The winner is chosen before animation. The animation only reveals that winner.
- DecideIt is for everyday choices, not betting or high-stakes decisions.

## Earlier MVP conflict

The earlier engineering specification required equal probability and prohibited weighted selection. The later UI/UX brief lists weighted probabilities and elimination mode as included functionality. This reconstructed PRD follows the later brief.

## Platform

- Kotlin
- Native Android XML layouts
- View Binding
- MVVM
- Room + DataStore
- No Jetpack Compose
