# Spark values

From Spark 1.4.0. After an update of the library, check them again.

## Colours

| Role | Value | Use |
|---|---|---|
| `main` | `#EC5A13` | Main action, selected heart, status bar |
| `mainVariant` | `#B84A14` | Orange behind small white text |
| `mainContainer` | `#FFE9DE` | Soft orange background |
| `support` | `#094171` | Filters and secondary actions |
| `onSurface` | `#152233` | Text |
| `neutral` | `#3A4757` | Quiet text and icons |
| `backgroundVariant` | `#F4F9FE` | Cards |
| `neutralContainer` | `#F0F2F5` | Image placeholders |
| `alertContainer` | `#FFEECC` | Notices |
| `error` | `#AD291F` | Errors |
| `outline` | `#ACB8C7` | Decorative borders |

Contrast, computed from these values:

| Pair | Ratio | Enough for |
|---|---|---|
| White on `main` | 3.5:1 | Icons and large text only |
| White on `mainVariant` | 5.2:1 | All text |
| `main` on `backgroundVariant` | 3.3:1 | Icons only |
| `neutral` on white | 9.5:1 | All text |
| `outline` on white | 2.0:1 | Decoration only |

## Text

| Style | Size / line |
|---|---|
| `display1`, `display2`, `display3` | 40/56, 32/44, 24/32 sp |
| `headline1`, `headline2` | 20/28, 18/24 sp |
| `subhead`, `body1`, `callout` | 16/24 sp |
| `body2` | 14/20 sp |
| `caption` | 12/16 sp |
| `small` | 10/14 sp, avoid |

## Space and shape

- **Gaps:** 4, 8, 12, 16, 24 and 32 dp.
- **Spark's `Layout`:** side margin 16 dp, 32 dp from 600 dp wide, 64 dp from 840 dp. Gutter 8, 16 and 24 dp.
- **Corners:** `small` 8, `medium` 12, `large` 16 dp.

## Components

App bar, badge, bottom sheet, buttons, card, chips, dialog, divider, drawer, icon buttons, icons, image, list item, menu, navigation bar, navigation rail, placeholder, popover, progress, rating, scaffold, slider, snackbar, stepper, surface, tabs, tags, text, text fields, toggles.

There is no banner. Read the real source before you rely on a component:

```bash
JAR=$(find ~/.gradle -name 'spark-1.4.0-sources.jar' | head -1)
unzip -l "$JAR" | grep components/
unzip -p "$JAR" com/adevinta/spark/components/chips/Chip.kt
```

## Surprises we met

- A text field shows its placeholder only while it has the focus. Use `label`.
- A text field keeps 8 dp for its label, too little for large text.
- A chip is always clickable, so it takes the tap of the card below it. Use a tag for plain information.
- An icon button loses its label while it shows progress.
- A clickable `Surface` has no button role.
