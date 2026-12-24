# DecideIt Design Research

**Date:** 23 December 2026  
**Limitation:** Research used web search and fetched public pages. Dribbble, Behance, Mobbin, Screenlane, and Refero were not browsed interactively because those galleries require visual session browsing that was not fully available in this pass. Google Play listings, ScreensDesign, Material Design 3, and Apple HIG pages were reviewed.

## Reference applications

### Tiny Decisions
- Sources: [Google Play](https://play.google.com/store/apps/details?id=com.nixwang.tinydecisions), [ScreensDesign](https://screensdesign.com/showcase/tiny-decisions), [App Store](https://apps.apple.com/us/app/tiny-decisions-spin-wheel/id1338769645)
- Strengths: Immediate wheel, clean typography, weights, elimination, finger chooser, coin, number tools, saved wheels with tags.
- Weaknesses: Ads and paywalls dominate reviews. A later redesign hid secondary tools behind the wheel, and users asked for the old bottom tabs back. Small tap targets were reported.
- Opportunity: Keep tools one tap away. Do not paywall core decisions. Use 48dp targets.

### Decision Roulette
- Sources: [Google Play](https://play.google.com/store/apps/details?id=es.treebit.decisionroulette), [AppBrain reviews](https://www.appbrain.com/app/decision-roulette/es.treebit.decisionroulette)
- Strengths: Huge install base, customizable wheels, offline local storage, users praise “no ads / no premium.”
- Weaknesses: Reports of saved wheels disappearing, lag, arrow glitches, intrusive ads, 50-option ceiling, requests for weighted slices.
- Opportunity: Reliable local persistence, calm motion, optional weights, no ads in the decision moment.

### Wheel Decide
- Source: [Google Play](https://play.google.com/store/apps/details?id=com.luckey.spin.wheel)
- Strengths: Feature completeness on paper.
- Weaknesses: Dated UI, low rating, editing split across many tabs.
- Opportunity: Progressive disclosure instead of a settings maze.

### Wheel of Names
- Sources: [wheelofnames.com](https://wheelofnames.com), [WheelOrbit guide](https://wheelorbit.com/wheel-of-names-guide)
- Strengths: Paste a list and spin in seconds. Familiar classroom pattern. Remove-on-select exists.
- Weaknesses: Dated web UI, mobile layout is cramped, elimination is buried, ads near the wheel.
- Opportunity: Make elimination visible. Keep the wheel large on phones. Never place ads around a spin.

### Spin The Wheel: Fair Picker
- Source: [comparison article](https://tryspinthewheel.app/best-spin-the-wheel-apps/)
- Strengths: Curated palettes, weights, no-repeat and remove-winner modes, haptic ticks.
- Weaknesses: Large preset catalogs can overwhelm; some theme depth is locked.
- Opportunity: A small, well-edited template set with live previews.

## Premium references outside the category

- **Material Design 3 navigation bar:** 3–5 labeled destinations, one active item, no drawers for primary IA. [Guidelines](https://m3.material.io/components/navigation-bar/guidelines)
- **Apple HIG Motion / Haptics / Accessibility:** Motion must communicate state, remain optional, and have reduced-motion alternatives. Haptics should reinforce, not replace, visual results. [Motion](https://developer.apple.com/design/human-interface-guidelines/motion), [Haptics](https://developer.apple.com/design/human-interface-guidelines/playing-haptics), [Accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility)

## User pain points

- Ads interrupting a spin
- Core tools hidden or paywalled
- Saved data feeling fragile
- Tiny edit controls
- Results that feel unfair or repetitive
- Secondary tools that take too many taps to find
- Cluttered editors that show every advanced option at once

## Design opportunities for DecideIt

1. Open onto a usable wheel, not a dashboard of statistics.
2. Keep four bottom destinations: Home, Wheels, Tools, History.
3. Make the wheel the visual identity: rim, copper pointer, readable labels, quiet chrome.
4. Put elimination and weights behind progressive disclosure.
5. Give every tool a recognizable object (coin, dice, number, fingers) inside one shared system.
6. Stay ad-free in the current product scope.
7. Use original color, type, and wheel rendering rather than copying Tiny Decisions’ flat pastel identity.

## Original design decisions

- Warm paper / ink / pine / copper palette, distinct from generic Material teal and competitor pastels.
- Plus Jakarta Sans for a contemporary but readable grotesque.
- Lucide stroke icons, converted to VectorDrawables.
- Home hero is a live wheel preview with one primary Spin action.
- Result is a focused reveal with Spin again, Accept, Remove, and Share — not a stack of equal buttons.
- Finger chooser includes a non-multitouch fallback.
