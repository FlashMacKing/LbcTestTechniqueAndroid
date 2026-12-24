# UX and UI checklist

A "no" is a finding. Skip what does not apply.

## Purpose and flow

- Can a new user say what the screen is for in five seconds?
- Is there one main action, and is it the most visible one?
- Does the most common task take the fewest taps?
- Does Back always lead where the user expects, also after several screens of the same kind?
- Does each button do exactly what its words promise?

## Layout

- Is the most important content the largest or the first?
- Is the main text at least 14 sp, and stronger than the details around it?
- Is related content closer together than unrelated content?
- Do all margins and gaps use the values in `spark.md`? Do edges line up?
- Does content that scrolls sideways show a part of the next item?
- Is the main action easy to reach with a thumb?

## States

- Does each state say what happened and what to do next?
- Is the reason right when two conditions combine, such as a search inside a filter?
- Does saved content stay visible while new content loads or fails?
- Does the layout stay still when content arrives?
- Does an empty state explain how to fill it?

## Interaction

- Does every tap give feedback within 100 ms?
- Can a mistake be undone? If not, is it confirmed first?
- Is a quick double tap harmless?
- Do position, text and filters survive Back, rotation and a restart?
- Do gestures also have a visible button?

## Words

- Are they short, plain, and the same for the same thing everywhere?
- Do buttons start with a verb, or name the choice?
- Do errors avoid blame and technical terms?

## Accessibility

- Contrast: 4.5:1 for text, 3:1 for large text (24 sp, or 18.7 sp bold), icons and borders that carry meaning.
- Touch targets: at least 48 × 48 dp.
- Is colour never the only signal?
- Does every control have a label, a role and a state? Are decorative images skipped?
- Is the reading order logical? Are changes announced?
- At 200% text, is everything readable, with nothing cut off?

## Screens and motion

- Does the layout use the space on wide screens, with lines of text under about 75 characters?
- Does anything hide behind the keyboard, the system bars or the camera?
- Is each animation useful, under about 400 ms, and harmless when animations are off?

## Conditions to capture

Change the width with `adb shell wm density <value>`: width in dp = pixels × 160 / density. Undo it with `wm density reset`, and large text with `settings delete system font_scale`, unless the user had set their own values.

| Condition | What it often reveals |
|---|---|
| Portrait, empty field and nothing selected | Missing labels |
| Longest title in the feed | Text cut off, rows of different heights |
| Keyboard open, portrait and landscape | Hidden results or buttons |
| Offline with saved content | Lost content, missing notice |
| Offline with nothing saved, only on a test device | Dead ends |
| Search and filter together | Misleading messages |
| 200% text | Cut labels, overlapping parts |
| 320 dp wide | Crowded rows |
| Landscape or at least 600 dp wide | Wasted space, content under the camera |
| Phone in dark mode | Invisible status bar icons |
