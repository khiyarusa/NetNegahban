# 02 — UI/UX Design System — نگهبان اینترنت (NetNegahban)

> Authoritative visual, motion, and interaction system. Screens are specified in
> `12-product-experience-blueprint.md`; this document defines the tokens,
> components, states, and choreography every screen is built from. If a screen
> needs something not defined here, extend this document first, then build.
> Product law behind every rule: `00-vision.md` P1–P8.

---

## 1. Design character

**Calm guardian, alive interface.** Spacious like a well-kept room, warm like a
friend, precise like an instrument. Deep teal (trust, night-sky calm) with warm
amber (the guardian's lamp) on soft neutral surfaces. Rounded, friendly geometry;
large readable Persian type; motion that breathes rather than bounces for show.

Three adjectives every screenshot must earn: **spacious · tidy · lively**.
Three it must never earn: crowded, dry, old.

### 1.1 The spaciousness contract
- One hero element per screen (status word, gauge, ring, verdict). Everything
  else is visibly quieter.
- Home: exactly three main choices. No fourth card, no banner, no carousel.
- Minimum screen edge padding 20dp; card internal padding 20dp; section gaps
  24–32dp. Whitespace is a designed element, not leftover space.
- A screen that needs scrolling to understand its main answer is redesigned,
  not shrunk. Scrolling is for depth, never for the headline.
- Lists show fewer, larger rows with breathing room over dense tables.
  Density is available only inside explicit "advanced/detail" layers.

### 1.2 The liveliness contract
- Every tappable element responds within one frame: press scale/ripple,
  release spring-back, success/failure micro-state.
- Every screen transition is choreographed (shared elements where meaningful).
- Numbers count, gauges sweep, rings fill, charts draw — always tied to real
  data arriving, never decorative looping that implies fake activity.
- Loading is never a dead spinner alone: skeleton shapes + a plain-language
  status line («دارم سرعت دانلود رو می‌سنجم…»).
- Reduced-motion and weak-phone modes keep feedback, remove travel/overshoot
  (§9.6, §12). Alive must never mean inaccessible or janky.

### 1.3 The honesty contract (visual)
- Estimated values wear a visible «تخمینی» chip; measured values show samples.
- Stale data is dimmed + timestamped («آخرین تست: دیروز ۲۱:۴۰»), never styled
  as live. Live data carries a subtle pulsing dot + «زنده» label.
- Status is never colour alone: icon + word + colour, always (§11.3).

---

## 2. Colour system

### 2.1 Brand palette
| Token | Light | Dark | Role |
|---|---|---|---|
| `brand.teal.700` | `#0B5563` | `#7FD1DE` | Primary actions, hero surfaces (light) |
| `brand.teal.600` | `#0E6B7A` | `#5FBCCB` | Primary buttons, gauge arc |
| `brand.teal.500` | `#14919B` | `#3FA7B5` | Links, active icons, chart series 1 |
| `brand.teal.100` | `#D9EEF1` | `#12333B` | Tinted fills, selected chips |
| `brand.amber.500` | `#F2A93B` | `#F5B95C` | Guardian accent: ring, highlights, FAB-like CTA glow |
| `brand.amber.600` | `#D98E1F` | `#E8A33D` | Amber text on light (contrast-safe) |
| `brand.amber.100` | `#FCEED3` | `#3A2C14` | Amber tinted fills, warning-soft surfaces |

Amber is a lamp, not paint: at most one amber focal element per screen
(the plan ring, the main CTA, or a warning). Teal carries structure;
amber carries attention.

### 2.2 Neutral surfaces
| Token | Light | Dark | Role |
|---|---|---|---|
| `surface.background` | `#F7FAFA` | `#0C1517` | App background (never pure white/black) |
| `surface.card` | `#FFFFFF` | `#142124` | Cards, sheets |
| `surface.cardRaised` | `#FFFFFF` | `#1A2B2F` | Hero cards, dialogs |
| `surface.muted` | `#EDF3F3` | `#1C2E32` | Secondary fills, skeleton base |
| `surface.inverse` | `#102A2F` | `#E8F2F2` | Snackbars, tooltips |
| `border.subtle` | `#DCE7E7` | `#243A3F` | Hairlines, card outlines (1dp) |
| `border.strong` | `#B9CFCF` | `#33525A` | Input borders, dividers needing presence |

### 2.3 Text
| Token | Light | Dark | Min contrast |
|---|---|---|---|
| `text.primary` | `#12262B` | `#EFF6F6` | 12:1 body |
| `text.secondary` | `#47616A` | `#A9C0C6` | 7:1 |
| `text.tertiary` | `#6E878F` | `#7E979F` | 4.5:1, captions only |
| `text.onTeal` | `#FFFFFF` | `#062A31` | 4.5:1 on its fill |
| `text.onAmber` | `#3A2703` | `#2A1D02` | 7:1 on amber fills |
| `text.link` | `#0E6B7A` | `#7FD1DE` | 4.5:1 + underline on focus/press |

### 2.4 Semantic status (always icon + word + colour)
| Status | Light fg / fill | Dark fg / fill | Icon | fa word |
|---|---|---|---|---|
| Excellent | `#14713C` / `#DDF2E4` | `#6FD598` / `#123524` | check-circle | عالی |
| Good | `#0E6B7A` / `#D9EEF1` | `#7FD1DE` / `#12333B` | check | خوب |
| Fair | `#9A6206` / `#FCEED3` | `#F5C26B` / `#3A2C14` | minus-circle | متوسط |
| Poor | `#B4550A` / `#FBE7D6` | `#F0A35E` / `#3A2412` | alert-triangle | ضعیف |
| Bad/offline | `#B3261E` / `#F9DEDC` | `#F28B82` / `#3A1B18` | x-circle / wifi-off | قطع / خیلی ضعیف |
| Unknown | `#47616A` / `#EDF3F3` | `#A9C0C6` / `#1C2E32` | help-circle | نامشخص |

Red is reserved for true failure/offline and destructive actions. Warnings are
amber/orange. A slow-but-working connection is never red — red teaches panic;
the guardian teaches next steps.

### 2.5 Data-visualisation palette
Ordered series colours, colour-blind checked (deuteranopia/protanopia safe
pairings, always also distinguished by label/pattern):
1. `#14919B` teal — download / primary series
2. `#F2A93B` amber — upload / plan remaining
3. `#5B7DB1` slate blue — ping / Wi-Fi
4. `#8E6BBF` violet — jitter / background usage
5. `#3E9B6B` green — signal good / foreground usage
6. `#C65D4E` clay — loss / over-limit (sparingly)

Chart gridlines: `border.subtle` at 60% opacity. Axis labels `text.tertiary`,
minimum 11sp, never rotated Persian text. Direct labelling beats legends;
legends only when ≥3 series and placed above the chart, RTL-ordered.

### 2.6 Theming rules
- Light, dark, and system-follow. Dark is designed, not inverted: surfaces get
  teal-tinted depth, amber glows slightly, shadows become subtle borders.
- Optional dynamic colour (Material You) is **off by default**; brand identity
  and status semantics must survive. If offered later, status colours stay fixed.
- High-contrast mode (§11) boosts text/border tokens one step and removes
  tinted fills behind text.
- No pure-black backgrounds (OLED smearing on cheap panels), no pure-white
  text on dark hero surfaces except the hero number itself.

---

## 3. Typography

### 3.1 Typefaces
- Persian/Arabic script: **Vazirmatn** (variable weight), bundled, subset to
  needed glyphs for APK size; fallback system font must still pass layout tests.
- Latin/Cyrillic (en/ru): **Inter** (variable), matched x-height to Vazirmatn so
  mixed lines («پینگ ۲۴ ms») sit on one baseline without jumping.
- Numerals: Persian digits (۰۱۲۳۴۵۶۷۸۹) when the fa numeral setting is on
  (default on in fa), Latin digits otherwise; tabular figures for live numbers
  so counting animations do not jitter width. Decimal separator in fa: «٫»
  (e.g. ۶٫۲ گیگ). Thousands separator fa: «٬» or thin space per locale rules.
- Units stay attached and untranslated where universal (Mbps → «مگابیت بر
  ثانیه» spelled in verdicts, «Mb/s» only in advanced layers; ms → «میلی‌ثانیه»).

### 3.2 Type scale (sp, scales with system font size)
| Token | Size / line-height | Weight | Use |
|---|---|---|---|
| `display.hero` | 44 / 56 | 800 | Home status number, gauge centre |
| `display.large` | 34 / 44 | 800 | Result headline number |
| `title.screen` | 24 / 34 | 700 | Screen titles |
| `title.card` | 18 / 28 | 700 | Card headings, verdicts |
| `title.row` | 16 / 26 | 600 | List row titles |
| `body.large` | 16 / 28 | 400 | Primary body, fix steps |
| `body.medium` | 14 / 24 | 400 | Secondary body, descriptions |
| `label.button` | 16 / 24 | 700 | Buttons (never below 15sp) |
| `label.chip` | 13 / 20 | 600 | Chips, badges |
| `caption` | 12 / 20 | 400 | Timestamps, samples, footnotes |
| `micro` | 11 / 18 | 500 | Axis labels only; never essential info |

Persian line-height is generous (≥1.6×) — Vazirmatn ascenders/diacritics must
never clip. No letter-spacing on Persian text, ever. No justified Persian text;
start-aligned (right in fa) with ragged end. Headlines max two lines before
the layout, not the font, adapts.

### 3.3 Number presentation rules
- Speeds: ≥100 → integer («۱۲۸»), 10–99.9 → one decimal max («۴۲٫۷»),
  <10 → one decimal («۶٫۲»). Never «42.731».
- Ping/jitter: integer ms. Loss: integer % (one decimal only if <1% and >0).
- Volumes: GB with one decimal («۶٫۲ گیگ»), MB integer under 1 GB, KB only in
  advanced per-app detail. Always name the unit in words on hero surfaces.
- Dates fa: Jalali, «۲۳ آذر» short, «سه‌شنبه ۲۳ آذر ۱۴۰۵» long. Times ۲۴-hour
  with Persian digits per setting. Relative times («۲ ساعت پیش») under 24 h,
  absolute after.
- Every hero number has a plain-language companion («۶٫۲ گیگ مونده؛ حدود ۹ روز»).

---

## 4. Layout, spacing, shape

### 4.1 Grid and spacing tokens (dp)
`space.2=2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64`. Screen padding 20.
Card padding 20. Row vertical padding 14–16. Section gap 28. Hero-to-content
gap 24. Touch targets ≥48×48, primary CTAs ≥56 high, home choices ≥96 high.

### 4.2 Shape tokens
| Token | Radius | Use |
|---|---|---|
| `radius.chip` | 999 (pill) | Chips, badges, segmented control |
| `radius.button` | 16 | Buttons |
| `radius.card` | 24 | Cards |
| `radius.hero` | 28 | Hero cards, gauge container |
| `radius.sheet` | 28 top | Bottom sheets |
| `radius.input` | 14 | Text fields |
| `radius.thumb` | 12 | App icons, small tiles |

Friendly, not bubbly: no radius above 28 except pills. Nested radii shrink by
the padding between them (concentric corners).

### 4.3 Elevation and borders
Light theme: hero cards soft shadow (y=8, blur=24, teal-tinted 8% opacity),
standard cards border-only (`border.subtle`) + y=2 shadow. Dark theme: no
shadows; elevation = lighter surface + border. Pressed state reduces elevation
and scales (§9). Never stack more than two elevation levels on one screen.

### 4.4 Responsive behaviour
- Width <360dp (small/old phones): padding 16, hero type steps down one token,
  home choices stay ≥88 high, nothing truncates essential words.
- 360–599dp: reference layout.
- ≥600dp (tablet/fold unfolded): max content width 560dp centred for single-
  column flows; two-pane only for History/Settings detail where specified.
- Landscape: hero shrinks, gauge beside verdict; never a stretched portrait.
- Large font (up to 200%): layouts reflow to single column, cards grow,
  buttons wrap to full width; horizontal scrolling is forbidden for content.

---

## 5. Iconography and imagery

- One icon family: rounded, 2dp stroke, 24dp grid, filled variant for active/
  selected states. Custom-drawn where metaphors are product-specific
  (guardian shield-ring, gauge, walk-test footsteps, plan ring).
- Directional icons mirror in RTL (back arrow points right in fa); universal
  symbols do not (clock, gauge needle, chart axes, play). §10 lists each case.
- Icons never appear without a text label on primary navigation and home
  choices. Icon-only buttons (settings gear in header, share) require
  TalkBack labels + long-press tooltip.
- App icons in usage lists: real app icon, 40dp, `radius.thumb`, with a
  neutral placeholder (initial letter) if unavailable — never a fake icon.
- Illustrations: flat, teal/amber, generous negative space, one metaphor per
  empty state (sleeping gauge, empty ring, magnifier over waves). No stock
  photos, no 3D renders, no mascots with faces. Illustration weight ≤30 KB
  each (vector), animated only by subtle 2–4s breathing loop that stops
  off-screen and in reduced-motion/weak-phone modes.
- The guardian mark: a ring (plan/health) with a heartbeat/pulse line through
  it — used in logo, empty states, and the Quick Settings tile. Never a
  police shield, never alarm imagery.

---

## 6. Core components

Each component lists anatomy, states, and motion. All states are mandatory:
default, pressed, focused (keyboard/D-pad), disabled, loading, error where
applicable. Disabled elements explain why on tap (snackbar/tooltip), never
silently dead.

### 6.1 Buttons
- **Primary:** teal fill, `text.onTeal`, radius 16, height 56, label 16/700,
  optional leading icon 20dp. Press: scale 0.97 + darken 6%, spring back.
  Loading: label crossfades to spinner + «چند لحظه…», width locked.
- **Amber CTA:** reserved for the single most important action per screen
  (شروع تست, شروع تشخیص). `text.onAmber`. Subtle glow shadow in dark theme.
- **Secondary:** card surface, teal border 1.5dp, teal label. Press: teal-100 fill.
- **Ghost/text:** teal label, no fill; press: muted fill pill behind label.
- **Destructive:** red outline/text; filled red only inside confirmation dialogs.
- **Icon button:** 48dp target, 24dp icon, muted circular fill on press/focus.
- Focus ring (keyboard/switch access): 2dp amber outline offset 2dp, always
  visible, never removed for aesthetics.

### 6.2 Home choice cards (the three)
Anatomy: icon in tinted circle (56dp), title 20/700, one-line live subtitle
(«آخرین تست: ۴۲ مگابیت · دیروز»), chevron (mirrored), optional status chip.
Height ≥96dp, radius 24, full width, 16dp gaps. Press: scale 0.98, icon
circle pulses once, chevron nudges toward reading direction. The speed card
is visually first among equals (amber icon circle); all three remain equally
tappable and labelled. Long-press: contextual shortcut sheet (e.g. low-data
test) — never the only path to anything.

### 6.3 Cards
- **Hero card:** radius 28, gradient teal (light: teal-600→teal-700 diagonal;
  dark: deep teal surface + amber ring accent), hero number + verdict + one
  supporting line. Text on hero is white/`text.onTeal` with AA contrast.
- **Info card:** card surface, title row (icon+title+optional action), body.
- **Metric card:** label caption, value 28/800 tabular, unit, delta chip
  (▲/▼ + words, never colour alone), sparkline optional.
- **Warning card:** amber-100 fill, amber-600 icon, plain explanation + action
  button. Never red unless data is actually exhausted/offline.
- Cards are tappable only when they lead somewhere; tappable cards show a
  chevron or «جزئیات» affordance. Non-tappable cards have no press state.

### 6.4 Chips, badges, segmented control
- Status chip: pill, status fill + fg, icon 16dp + word. «تخمینی», «زنده»,
  «پس‌زمینه» chips follow the same anatomy in neutral/teal tints.
- Filter chips: selectable, check icon animates in, fill crossfades 150ms.
- Segmented control (امروز/هفته/ماه): pill track `surface.muted`, sliding
  thumb (spring, §9), labels never truncate — control wraps to two rows at
  large font instead of shrinking text.

### 6.5 Lists and rows
Row: leading icon/avatar 40dp, title + subtitle, trailing value + chevron.
Dividers inset to text start, `border.subtle`. Press: muted fill + 0.99 scale
on the row content. Swipe actions only where also available via long-press/
detail screen (accessibility parity); swipe reveals labelled actions, never
icon-only mystery gestures. Ranked lists (per-app usage) show rank number,
share bar under the row (animated width), and volume — bar + number + words.

### 6.6 Inputs and forms
- Text/number fields: label above (never placeholder-only), height 56, radius
  14, focus border teal 2dp + label colour shift, error border red + error
  text with icon below, helper text persistent. Numeric fields open numeric
  keyboard, accept Persian and Latin digits, format thousands live.
- Jalali date picker: month grid RTL-correct, today ringed amber, selected
  filled teal, disabled days dimmed with reason on tap. Gregorian toggle in
  en/ru. Quick picks («از امروز», «۳۰ روزه») above the grid.
- Sliders (warning thresholds): 48dp thumb target, value bubble with words
  («۸۰٪ · حدود ۲ گیگ مونده»), haptic tick at 50/80/90 stops.
- Switches: 52×32 track, thumb spring, on=teal, off=muted+border; label +
  description row tappable as one 56dp+ target. State change animates and,
  for guardian features, confirms consequence in the description line.
- Radio/checkbox rows: whole row tappable, selected fill teal-100 + check
  draw-on animation. Operator picker uses logo-initial tiles + name, never
  scraped brand assets.

### 6.7 Sheets, dialogs, snackbars, tooltips
- Bottom sheet: radius 28 top, drag handle, title + content + primary action
  pinned bottom, scrim 40%. Drag-to-dismiss with velocity; reduced-motion:
  fade only. Sheets never stack more than one deep.
- Dialog: only for destructive/irreversible or permission-prep moments.
  Title as a question in plain Persian, body ≤3 lines, actions stacked at
  large font. No dialog for information that fits a snackbar or inline card.
- Snackbar: inverse surface, icon + one line + optional action («برگردون»),
  4s (actionable: 8s), slides from bottom above navigation, swipe-dismiss.
  Errors that need action are inline cards, not snackbars.
- Tooltip: long-press on icon-only controls; inverse pill, 12sp, auto-hide 2s.

### 6.8 Navigation components
- Bottom bar (secondary destinations only — home choices remain the heroes):
  خانه، تاریخچه، وای‌فای، سیگنال، بیشتر — five max, icon+label always,
  active pill indicator slides with spring, badge dot only for actionable
  alerts (never counts that shame). Height 72dp + safe area.
- Top app bar: screen title 24/700 start-aligned, back button (mirrored)
  where applicable, at most two trailing icon actions. Collapses hero title
  into bar on scroll with crossfade, never a shrinking-font gimmick.
- «بیشتر» (More) is a tidy grouped menu, not a junk drawer: ابزارها (DNS،
  تست قدم‌زنی), نگهبان (هشدارها، ویجت‌ها، کاشی تنظیمات سریع), برنامه
  (تنظیمات، راهنما و واژه‌نامه، درباره). Every item icon+title+one-line
  description. (Full tree: blueprint §3.)

### 6.9 Progress and loading
- Determinate: ring/bar with % + words («مرحله ۲ از ۴ · دانلود»).
- Indeterminate: skeleton shapes matching final layout, shimmer 1.2s sweep,
  plus status line. Skeletons appear only if wait >300ms (no flash).
- Pull-to-refresh: guardian ring draws itself as you pull; release triggers
  refresh with haptic tick; never available where refresh is meaningless.
- Long operations show elapsed expectation honestly («معمولاً ۲۰ ثانیه طول
  می‌کشه») and a cancel button that actually cancels.

---

## 7. Gauges, rings, and charts

### 7.1 Speed gauge
- 240° arc, teal gradient fill, amber needle-tip dot, centre hero number
  (tabular, count-animated), unit + phase label below («دانلود · مگابیت بر
  ثانیه»). Scale is logarithmic-feeling (0–10–25–50–100–250–500+) so weak
  connections still move the needle meaningfully; scale labels caption-size.
- Needle/arc animate with spring smoothing over real samples (no fake jitter);
  when samples stall, motion eases to rest and status line explains.
- Result state: arc settles, number counts to final median, verdict chip
  fades up, confetti-lite only for genuinely excellent results (§9.5).

### 7.2 Plan ring
- 360° ring, amber remaining arc on muted track, centre: remaining volume
  hero + «از ۱۰ گیگ · ۹ روز مونده». Arc animates on entry and on data change.
  Threshold ticks at 50/80/90% as small notches with tooltip labels.
- Colour shifts amber→orange→red only as exhaustion truly approaches, always
  with words («کم مونده», «تموم شده»). Pace marker: a small dot showing where
  usage "should" be today vs actual arc — explained in one line under ring.

### 7.3 Charts
- Line/area: 2.5dp stroke, soft area fill 12% opacity, draw-on animation
  600ms ease-out on first reveal, dots on min/max/median with labels.
- Bars (daily usage, channel congestion): radius 6 tops, value labels on
  demand (tap), today highlighted amber, weekends/night quota shading where
  relevant with a one-line legend in words.
- Channel graph (Wi-Fi): overlapping arcs per network, own network teal and
  labelled «شبکه شما», neighbours muted; recommended channel marked with
  star + words, never colour alone.
- Every chart has: title in plain words, unit, time range, empty state,
  TalkBack summary («نمودار مصرف ۷ روز: بیشترین روز سه‌شنبه با ۱٫۸ گیگ»),
  and a data-table alternative in advanced detail.
- No 3D charts, no pie charts for >4 slices (use ranked bars), no truncated
  axes that exaggerate differences — honesty applies to geometry too.

### 7.4 Score visuals (gaming / call / streaming / browsing)
Four small cards, each: icon, activity name, verdict word + status colour,
one-line reason («پینگ کم و پایدار»). Never one fake aggregate score. Tapping
opens the explanation sheet with the exact inputs and thresholds.

---

## 8. Icon + word status language

Canonical status words (fa): عالی / خوب / متوسط / ضعیف / قطع / نامشخص.
Canonical qualifiers: زنده / تخمینی / آخرین تست / پس‌زمینه / پیش‌زمینه /
مترشده (metered explained as «حجم‌مصرف‌کن» in plain copy). These words are
defined once in the glossary and reused identically everywhere — synonyms for
the same state are a bug.

---

## 9. Motion system

### 9.1 Motion tokens
| Token | Value | Use |
|---|---|---|
| `motion.instant` | 80ms | Press feedback start |
| `motion.fast` | 150ms | Chip select, icon swap, fade |
| `motion.standard` | 250ms | Card expand, sheet content, tab indicator |
| `motion.emphasised` | 400ms | Screen transitions, hero reveal |
| `motion.gauge` | spring, damping 0.8, stiffness 90 | Needle/arc following samples |
| `motion.springy` | spring, damping 0.65, stiffness 220 | Button release, ring fill settle |
| `motion.gentle` | spring, damping 0.9, stiffness 140 | Page elements entering |
| `ease.out` | cubic-bezier(0.2, 0, 0, 1) | Entrances |
| `ease.inOut` | cubic-bezier(0.4, 0, 0.2, 1) | Morphs, sliding thumbs |
| `stagger.item` | 40ms, max 6 items | List/card entrances |

Nothing animates longer than 600ms except data-driven gauge/chart drawing and
skeleton shimmer. No infinite decorative animation except: live dot pulse
(1.6s, opacity only), walk-test meter (data), skeleton shimmer (loading),
empty-state breathing (stops off-screen). All respect §9.6.

### 9.2 Press and touch micro-interactions (every tappable thing)
1. Touch down ≤1 frame: scale 0.97–0.99 (by element size), ripple/tint from
   touch point, elevation drops.
2. Hold: no further shrink; long-press affordance hint after 350ms where a
   long-press action exists (subtle ring or lift).
3. Release: spring back with slight overshoot (`motion.springy`), haptic
   tick (light) on primary actions only.
4. Disabled tap: gentle shake 2dp ×2 (or fade pulse in reduced motion) +
   explanation snackbar. Never silent.

### 9.3 Screen transitions
- Forward navigation: incoming screen slides from reading-direction end
  (left in fa RTL, right in LTR) + fade, 300ms `ease.out`; outgoing parallaxes
  24dp and dims. Back reverses exactly.
- Shared elements: home choice card → destination hero (icon circle + title
  morph), result card → history detail (gauge/ring morph), app row → app
  detail (icon morph). Shared morphs ≤400ms; if the target layout differs
  too much, crossfade instead of a contorted morph.
- Bottom-sheet destinations rise from bottom; dialogs scale 0.95→1 + fade.
- Tab switches: crossfade + 12dp directional slide; indicator pill springs.

### 9.4 Entrance choreography (per screen)
Hero first (fade+rise 16dp, 250ms), then supporting cards staggered 40ms,
then lists. Total choreography ≤700ms; content is interactive immediately —
animation never blocks input. Re-entering a screen within a session uses a
shorter fade (familiarity), not the full performance.

### 9.5 Celebration and feedback moments
- Excellent speed result / plan renewed / diagnosis fixed: confetti-lite —
  24 teal/amber particles, 900ms, from hero card, once. Never for ordinary
  results, never blocking, disabled in reduced-motion/weak-phone modes
  (replaced by a check draw-on + verdict chip pop).
- Success check: circle draws, check strokes in, 450ms. Failure: icon fades
  in with one soft pulse; no shake-the-screen drama for network errors.
- Count-up numbers: 600–900ms ease-out, tabular digits, final value exact;
  screen readers announce only the final value.

### 9.6 Reduced motion
System animator-scale / in-app toggle («حرکت کمتر») both honoured. Reduced:
no travel/slide/parallax/confetti/shimmer sweep; fades ≤150ms, gauge needle
steps smoothly without overshoot, skeletons static with status text, live dot
static. Feedback (press tint, focus ring, success check) remains.

### 9.7 Haptics and sound
- Haptics: light tick on primary CTA and threshold stops; success double-tick
  (subtle); warning single medium pulse on plan-critical alerts only.
  Global toggle + respects system setting. Never haptic spam on scroll.
- Sound: off by default everywhere except optional walk-test sonification
  (pitch rises with signal), with its own toggle and volume-safe tones.

---

## 10. RTL and multilingual layout law

- Design fa RTL first. Start = right, end = left in fa; mirrored in en/ru.
  All spacing/alignment tokens are start/end based, never left/right.
- Mirror: back/forward arrows, chevrons, list leading/trailing, progress
  direction, swipe actions, chart time axis direction follows locale reading
  (fa charts: time flows right→left, labelled explicitly), segmented control
  order, bottom-nav order.
- Never mirror: clock/gauge faces, media play icons, phone-number/USSD strings,
  Latin brand names, chart value axes (vertical), checkmarks, the guardian mark.
- Mixed-direction text: numbers, units, operator Latin names, and USSD codes
  are bidi-isolated so «بسته 10GB ایرانسل» never scrambles. USSD codes render
  LTR in a mono-ish tabular style inside an RTL sentence with isolation.
- Russian strings run ~20–30% longer, English ~10%; layouts must absorb this
  without truncation of essential words (test with pseudo-long strings).
- Language switch applies immediately without restart, preserving navigation
  state and scroll; a brief crossfade acknowledges the change.
- Jalali in fa; Gregorian in en/ru with Jalali shown secondarily on plan
  screens if the user enabled it. Numeral system is a separate setting from
  language (fa + Latin digits is a valid, respected choice).

---

## 11. Accessibility

### 11.1 Targets and text
Touch targets ≥48dp (primary ≥56), spacing between targets ≥8dp. Text scales
to 200% without loss of content/function; hero numbers may step down a token
but never below 28sp. Line-height tokens in §3.2 are minimums under scaling.

### 11.2 Screen readers (TalkBack)
- Every element: meaningful label, role, state («انتخاب‌شده», «غیرفعال، چون…»).
- Hero status announced as one sentence on screen entry («اینترنت خوبه، دانلود
  ۴۲ مگابیت، آخرین تست دیروز»).
- Live gauge: polite announcements at phase changes and final result only —
  never a stream of numbers. Charts: summary + data table (§7.3).
- Focus order follows visual/reading order (RTL-aware); focus never jumps
  behind sheets/dialogs; returning from a sheet restores focus to its trigger.

### 11.3 Colour and contrast
WCAG AA minimum (4.5:1 text, 3:1 large text/icons), AAA for body where the
palette allows. Status = icon + word + colour. Charts distinguish series by
label/pattern in addition to colour. High-contrast toggle (§2.6) available.

### 11.4 Motor and cognitive
No gesture-only actions; every swipe/long-press has a visible alternative.
No time limits on reading or decisions; test phases can be cancelled, never
auto-expire into data loss. One primary action per screen, labelled with a
verb («شروع تست»), never «تأیید» alone where the consequence is unclear.
Error messages say what happened + what to do, in that order.

### 11.5 Motion and flashing
Reduced-motion fully honoured (§9.6). Nothing flashes >3 times/second.
Parallax and large-area movement are absent by design, not only in reduced mode.

---

## 12. Weak-phone mode (visual degradation ladder)

Auto-detected (low RAM, old GPU, battery saver, thermal pressure) and manually
toggleable («حالت گوشی ضعیف»). Degrade in this order, never below usability:
1. Confetti, illustration breathing, shimmer → static/fade equivalents.
2. Shadows/blur → borders and flat fills; gradients → solid teal.
3. Shared-element morphs → crossfades; stagger → single fade.
4. Gauge smoothing keeps data fidelity; particle/ambient effects off.
5. Chart draw-on → instant render with fade.
Typography, spacing, targets, contrast, and honesty labels never degrade.
The mode is announced once, kindly («برای روان‌تر شدن، جلوه‌ها کمتر شدن؛
هر وقت خواستی از تنظیمات برگردون»), and is reversible in Settings.

---

## 13. State design (every screen, no exceptions)

Each screen designs all applicable states before it is "done":
- **Loading:** skeleton matching layout + status line; >10s adds expectation
  and cancel where possible.
- **Empty:** illustration + one warm sentence + one action («هنوز تستی نگرفتی؛
  اولین تستت رو بگیر»). Empty is an invitation, never a dead end.
- **Error:** what happened (plain), why if known, what to do, retry button.
  Network errors distinguish offline / timeout / server / captive portal.
- **Offline:** offline banner chip on affected surfaces; cached data shown
  with timestamp; actions needing network explain themselves on tap.
- **Permission denied/missing:** what is missing, what it unlocks, button to
  education/settings, and the still-available subset fully usable.
- **Partial data:** available metrics shown, missing ones labelled «نامشخص»
  with reason — never zero-filled fakes.
- **Stale:** dimmed + «آخرین به‌روزرسانی…» + refresh affordance.

State transitions animate (crossfade + height morph 250ms) so the user sees
*what changed*; content never teleport-swaps under a reading eye.

---

## 14. Component acceptance checklist

A component/screen is design-done only when screenshots exist and pass for:
fa RTL + en LTR + ru LTR · light + dark · font 100% + 200% · motion on +
reduced · weak-phone on · small width 320dp + reference 390dp · every state
in §13 · TalkBack labels reviewed · press/focus/disabled states visible.
(Matrix details: blueprint §17.)

---

## 15. Extended component inventory

### 15.1 Banners and inline alerts
Slim full-width card under the app bar or above content: icon, one sentence,
optional action, dismiss (×) with 48dp target. One banner per screen max;
priority order: offline > plan exhausted > permission needed > guardian
status > tip. Banners never cover content, never auto-expire while relevant,
and dismissal is remembered per cause (not forever for critical states).

### 15.2 Search field
Pill field, magnifier icon (non-mirrored), clear (×) appears with text,
keyboard search action, results highlight matched substring (bold, not
colour alone), empty-result state with suggestion («چیزی پیدا نشد؛ اینا رو
ببین: …»). Used in Settings, Glossary, FAQ, server list, per-app list.

### 15.3 Tabs (in-screen)
Underline indicator sliding with spring, or segmented control (§6.4) for
2–4 short labels. Tabs never hide the screen's primary answer; tab labels
are words, not icons. Swipe between tabs is enabled only where it cannot
conflict with chart scrubbing or walk-test gestures.

### 15.4 Data table (advanced layers)
Start-aligned text, end-aligned tabular numbers, row height ≥44dp, sticky
header on scroll, zebra only via muted fill on alternate rows in dark theme.
Tables are the accessible alternative to every chart (§7.3) and the compare
screen's core. Horizontal scroll only inside the table with edge fade +
scrollbar hint, never for primary content.

### 15.5 Timeline (signal/outage history)
Vertical line at start edge, dots per event (status icon+colour), time +
plain event sentence, duration chip. Grouped by Jalali day. Empty state
explains how events get recorded (guardian opt-in) with CTA.

### 15.6 Calendar (Jalali picker detail)
Month title «آذر ۱۴۰۵», weekday header starting Saturday (fa), today amber
ring, selected teal fill, range selection teal-100 between endpoints,
disabled days dimmed + reason tooltip, month swipe + arrow buttons
(mirrored), quick picks row above. en/ru: Gregorian, Monday/Sunday start
per locale, same anatomy.

### 15.7 Stepper / wizard progress
Dots or numbered pills (RTL order), current expanded with label, completed
check-drawn, future muted. Back preserves input; step validation errors
appear inline at the field, never as a blocking dialog. Wizard screens
keep one question per screen (§7.2 blueprint).

### 15.8 Coach marks (first-run only)
One at a time, max three total in the app's life per user, dimmed scrim
with cutout, one sentence + «فهمیدم». Skippable, never repeat after
dismissal, never over a live test or error state.

## 16. Icon inventory (canonical set)

Navigation: home, history(clock-arrow), wifi, signal-bars, more(grid).
Home choices: gauge, ring/pie, magnifier-waves (diagnosis).
Speed: download-arrow, upload-arrow, ping(pulse), jitter(wave), loss(broken
wave), server, share, compare, detail(list).
Usage: sim-card, calendar-jalali, bell, app-grid, background(moon-clock),
foreground(phone), limit(flag).
Diagnosis causes: antenna, wifi-channel, dns(book), crowd-clock(peak),
background-apps, vpn(shield-key), portal(door), saver(battery-leaf),
roaming(globe), plan-empty(ring-x).
Wi-Fi/signal: router, channel-arcs, walk(footsteps), placement(house),
band(tag), cell(tower).
System: settings gear, back/forward (mirrored), chevron (mirrored), check,
x, alert-triangle, info, help, lock, eye/eye-off, copy, external-link,
trash, export, search, filter, sort, refresh, pause/play, sound, vibrate.
Status: check-circle, check, minus-circle, alert-triangle, x-circle,
wifi-off, help-circle (§2.4).
Every icon: 24dp grid, 2dp rounded stroke, filled active variant, TalkBack
label from the string table, mirroring flag defined per icon (§10).

## 17. Illustration inventory

Welcome guardian mark · empty history (sleeping gauge) · empty plan
(unfilled ring + calendar) · no permission (friendly locked door, not a
warning sign) · offline (cloud with pause, calm) · diagnosis healthy
(check over waves) · router placement set (4 do/don't scenes) · walk-test
intro (footsteps + arcs) · DNS book · guardian night-watch (ring + moon).
Style: flat teal/amber shapes, generous negative space, no faces, no text
baked into artwork (localisation), vector ≤30 KB, breathing loop optional
per §5, static in reduced-motion/weak-phone modes.

## 18. Skeleton specifications per screen

Skeletons mirror final layout blocks (hero block, card blocks, row blocks)
in `surface.muted` with shimmer sweep start→end (RTL-aware direction).
Home: hero + 3 card blocks. Result: verdict block + metric grid. Usage:
ring circle + rows. Per-app: 6 rows with icon squares. Diagnosis: checklist
rows. History: grouped rows. Wi-Fi/signal: hero + stat rows. DNS: resolver
rows. Skeletons show only after 300ms, minimum display 400ms to avoid flash,
always paired with a status line in words.

## 19. Form validation patterns

- Validate on submit and on field exit, not per keystroke (except numeric
  formatting). Error = red border + icon + plain sentence + fix hint
  («حجم بسته رو وارد کن؛ مثلاً ۱۰»).
- Accept Persian/Latin digits, «٫» and «.» decimals, thousands separators;
  normalise silently, display formatted.
- Ranges explained before error where predictable (helper text: «بین ۱۰۰
  مگ تا ۵۰۰ گیگ»).
- Wizard summary reflects all inputs in plain sentences before save.
- Destructive confirms name the consequence and the exact data («۴۸ تست و
  ۲ بسته پاک می‌شن»).

## 20. Token implementation naming

Tokens are code-level constants with the names used in this document
(`brand.teal.600`, `surface.card`, `motion.springy`, `radius.hero`,
`space.20`, `title.card`). No hard-coded hex/dp/ms values in screen code;
lint/CI flags raw values outside the token file. Theme = token remapping,
never per-screen colour branches. Motion tokens map to the animation
library's spring/easing specs in one place so reduced-motion and
weak-phone ladders are global switches, not per-screen edits.

## 21. Chart specification details

- **Throughput live graph:** samples every ~100ms, area fill, y-axis auto
  with headroom, no axis labels during live (number is the gauge), final
  graph in detail gets labelled axes + median line.
- **Daily usage bars:** Jalali day labels (weekday short), today amber,
  night-quota portion hatched/labelled, tap bar → value tooltip + words.
- **Channel graph:** x = channel number, arcs width = channel width,
  height = signal strength, own network teal + label, recommendation star.
- **Signal timeline:** quality bands as background zones (labelled عالی…
  ضعیف) with line over them; gaps = no data, drawn as gaps, never bridged.
- **History trend:** download line + ping dots on secondary axis only in
  advanced view; default single-series with plain summary.
All charts: direct labels over legends, AA-safe series colours (§2.5),
TalkBack summary + table alternative, empty/partial states, draw-on
animation ≤600ms, scrubbing shows value + date in words.

## 22. Design QA checklist (per screen, before merge)

1. One hero, one amber primary, ≤3 main choices where applicable.
2. Spacing tokens only; screen padding 20 (16 small); no crowding.
3. Every tappable: press/focus/disabled/loading states + ≥48dp target.
4. Status = icon+word+colour; estimates chipped; stale dimmed+timestamped.
5. fa RTL mirrored correctly; bidi isolation for numbers/USSD/brands.
6. en/ru fit without essential truncation; 200% font reflows cleanly.
7. Dark theme designed (not inverted); contrast AA verified.
8. Motion tokens only; reduced-motion + weak-phone equivalents present.
9. TalkBack labels, focus order, chart summaries reviewed.
10. Loading/empty/error/offline/denied/partial states designed (§13).
11. Copy matches microcopy canon (blueprint §16); no forbidden copy.
12. Screenshots captured for the matrix (blueprint §19).

---

## 23. Reference layout measurements (390dp width, fa)

- Screen padding 20dp; content width 350dp; card padding 20dp.
- Home hero card height 148–172dp (grows with font scale); status word
  `display.hero`; chips row under support line.
- Home choice card height 96dp; icon circle 56dp; title 20/700; subtitle
  `body.medium` one line, ellipsis only for non-essential tail.
- Bottom bar 72dp + inset; icon 24dp, label 12sp, active pill 64×32dp.
- Gauge diameter 280dp max, arc stroke 18dp, centre number `display.hero`.
- Plan ring diameter 220dp, stroke 16dp, centre stack: volume, total/days.
- Metric cards: two-column grid, 12dp gaps, min height 104dp.
- List row min height 64dp (usage rows 72dp with share bar).
- Primary button height 56dp full-width in journey footers, 20dp margins,
  safe-area padded; sticky footer only where the action must stay reachable
  (live test cancel, wizard continue, fix-step verify).
- Sheet max height 92% screen; dialog max width 340dp, padding 24dp.

## 24. Per-screen visual hierarchy notes

- **Home:** hero (teal) > three choices (white cards, amber accent on speed
  icon) > quiet strip (muted) > bottom bar. Nothing else competes.
- **Result:** verdict hero > download metric > other metrics > scores >
  actions. Bufferbloat below scores unless grade D/F (then promoted with
  warning styling — hierarchy follows user impact, not fixed order).
- **Plan overview:** ring hero > pace sentence > stat rows > top apps >
  actions. Pace sentence is text, not buried in a chip.
- **Diagnosis results:** verdict sentence > top cause card (elevated) >
  other causes (flat) > healthy/uncertain alternatives. Confidence chips
  never outrank cause names visually.
- **Walk-test:** meter dominates 60% of screen; controls bottom thumb zone;
  best-spot marker persistent; no navigation chrome except back/pause.
- **Settings:** group titles caption-uppercase equivalent (fa: bold teal
  small), rows flat, destructive group last and visually separated.

## 25. Dark-theme specifics

Hero gradient deepens (teal-900→teal-800 feel) with amber ring glow 12%
opacity; cards rely on border + surface step, no shadows; chart area fills
raise to 16% opacity; status fills use the dark column of §2.4; skeleton
shimmer lightens instead of darkens; illustration palette shifts to lighter
teal/amber strokes on transparent ground. Dark screenshots are reviewed
independently — a screen approved only in light is not approved.

## 26. Motion performance rules

Animate transform/opacity only in hot paths; gauge/ring use stroke/arc
updates batched per frame; list stagger caps at 6 items; chart draw-on
uses path clipping, not per-point layout; shimmer is a single translating
gradient; confetti-lite particles are pooled and capped at 24. Frame-time
budget: p95 ≤16.7ms on weak reference during home entry, gauge live, and
list scroll; violations degrade via §12 ladder automatically in testing.
