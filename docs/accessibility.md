# Accessibility (WCAG 2.1 AA)

Checked on 23 December 2026.

| Check | Pages | Result |
|---|---|---|
| axe-core 4.14.1, WCAG 2.0/2.1 A and AA plus best-practice rules | `/`, `/confidentialitate/`, `/informatii-legale/`, 404, at 1280 px and 375 px | 0 violations |
| Contrast over the hero video, which axe can't decide | `/` | About 6:1 or better on the brightest frame, worked out from the video's brightness. Check again if the video changes |
| Keyboard only, real key presses | `/` | Every control reachable in reading order, with a visible focus ring |
| No sideways scrolling at 320 px (1.4.10) | all four pages | Passes |
| Reduced motion | `/` | The video starts paused, and its button offers to start it |

Not checked: screen readers, and Cloudflare's own widget, which appears only when it needs a click.

## Repeating the axe check

Start the dev server, open a page, and run this in the browser console. An empty array means no
violations.

```js
await new Promise((ok) => { const s = document.createElement('script'); s.src = '/node_modules/axe-core/axe.min.js'; s.onload = ok; document.head.append(s); });
(await axe.run(document, { runOnly: { type: 'tag', values: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'best-practice'] } })).violations;
```
