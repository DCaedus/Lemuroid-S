# Lemuroid-S touch controls: sizing rules

Sizes are the visible button, in millimetres (1 dp ≈ 0.159 mm), at the default Size setting.
The Size slider scales dial and bottom-row sizes by 0.75×–1.5× (default 1.125×, the values below).

## Targets and floors

| Control | Target (phones) | Floor | Ceiling (tablets) | Notes |
|---|---|---|---|---|
| D-pad / face-button cluster | 25–30 mm | 22 mm | 35 mm | The main dial. Both sides share one size (DialSizeGroup). |
| Face button / d-pad arrow | 10–12 mm | 9 mm | 14.5 mm | ≈ 0.41 of the cluster (4 buttons). |
| Shoulder, Start/Select (around the circles) | 8–9.5 mm | 7 mm | 11.5 mm | ≈ 0.35 of the dial. |
| Analog stick base | 17–20 mm | 15 mm | 24 mm | Twice a shoulder button's slot. |
| Bottom row (fast-forward, turbo, menu, mic, screens) | 8 mm (60 dp at default size) | 6.5 mm | 8 mm | Fixed size in every system and orientation; only smaller when there's no room. |

Android's minimum touch target is 48 dp (≈ 7.6 mm) including padding; every control above meets
it with its 4 dp padding at the floors.

## Screen rules

- **Buttons don't keep one physical size on every screen.** They follow the dp sizes above, and
  give way to the game on small screens, down to the floors.
- **Portrait:** the controls take at most 55% of the screen's height, so the game keeps at least
  about 45%. Only short phones (16:9, 360×640 dp) hit this, with stick layouts (PlayStation
  DualShock, N64, PSP, DOS, 3DS).
- **Portrait sizing:** each side gets half the width; the dial grows up to 200 dp × Size.
- **Landscape, game under the controls (most systems):** on wide phones each side keeps to the room
  beside a 4:3 picture plus 16 dp, so wide layouts shrink a little instead of covering the game.
  The dial grows up to 160 dp × Size.
- **Landscape, game beside the controls (DS, 3DS):** DS sides take at most 20% of the width each
  (its side-by-side screens are wide), but never under 170 dp, so small phones keep usable buttons.
- **Tablets:** the dial caps (200/160 dp × Size) keep the controls from growing with the screen; they
  stay in the bottom corners.
- **Bottom row:** a row that can't fit its side's width (DS: three buttons) shrinks to fit, and both
  sides use the same size. In stick layouts the row goes up beside the stick.

## Audit (default Size, visible mm)

| Screen | Cluster | Face | Shoulder | Stick | Bottom row | Game height (portrait) |
|---|---|---|---|---|---|---|
| Small phone 360×640, portrait | 22–26 | 9.2–10.7 | 7.0–8.2 | 15–17.6 | 8.0 | 46–58% |
| Small phone, landscape | 22–27 | 9.1–11.3 | 6.9–8.7 | 15–18.7 | 6.5–8.2 | – |
| Compact phone 360×780, portrait | 25–26 | 10.5–10.7 | 8.0–8.2 | 17.4 | 7.0–8.0 | 51–66% |
| Compact phone, landscape | 22–24 | 9.3–9.9 | 7.0–7.5 | 15–16.3 | 6.5–7.2 | – |
| Typical phone 411×891, portrait | 29–30 | 12.1–12.3 | 9.4–9.6 | 20 | 8.2 | 51–65% |
| Typical phone, landscape | 25–27 | 10.4–11.3 | 8.0–8.7 | 17–18.6 | 6.9–8.2 | – |
| 7" tablet 600×960, portrait | 34 | 14.3 | 11.2 | 23.7 | 8.2 | 48–64% |
| 10" tablet 800×1280, both | 27–34 | 11.3–14.3 | 8.7–11.2 | 18.7–23.7 | 8.2 | 61–73% |

Ranges span the systems; the low ends are the stick layouts (smaller dials) and DS (three-button
row). Re-run the PadShots audit profiles after layout changes and keep every value at or above the
floors.
