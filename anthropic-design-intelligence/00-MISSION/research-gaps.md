# Research gaps — what this corpus cannot tell you

Ordered by impact on an implementer.

| # | Gap | Blocks | Why | What would close it |
|---|---|---|---|---|
| G1 | **Production `claude.ai` UI never observed** | Sidebar, composer, message bubbles, artifact panel, streaming states | Requires authentication; no credentials in scope and none may be requested | A logged-in session with DevTools; screenshot each surface at 7 viewports |
| G2 | **No CSS / computed styles captured** | All px measurements, real spacing scale, real breakpoints, font-face stacks, shadow blur radii | `fetch_page` returns rendered markdown; direct domain requests return HTTP 000 | Browser "Copy all CSS" + computed-style extraction per element |
| G3 | **Zero binary assets acquired** | SVG viewBox/path analysis, icon geometry, image metadata, SHA-256 checksums | `assets.claude.com` SVG fetch returned HTTP 500; raw egress blocked | Fetch with a browser context or a permissive proxy, respecting robots/ToS |
| G4 | **No motion observed** | Durations, easings, transition curves, streaming cadence | Static text describes no motion | Screen recording of the real app; measure with DevTools performance panel |
| G5 | **No cross-platform comparison** | Desktop/iOS/Android/Claude Code differences | No app installs, no emulator, no device | Install each client; compare the same 5 flows |
| G6 | **No historical record** | Brand evolution, redesigns, launch comparisons | `web.archive.org` not reachable | Wayback Machine + dated product screenshots |
| G7 | **Font stack of production app unknown** | Whether Claude's UI actually uses Poppins/Lora | Only the *artifact-generation* skill specifies them; the web app's real stack is unmeasured | Computed `font-family` from the live app |
| G8 | **No Figma or token export** | Design-to-code fidelity at the token level | No public Figma library exists for Anthropic (none found; not claimed) | Would require Anthropic to publish one |

## Things deliberately **not** produced

- **Screenshots.** I could not capture any, and I will not label marketing page text as a screenshot
  archive. `02-CLAUDE-PRODUCT-UI/screenshots/` is empty on purpose.
- **SVG/icon library.** Without bytes, a "vector catalog" would be a list of URLs dressed up as an
  asset archive. `06-VECTORS-AND-ICONOGRAPHY/` records the enumerable *connector mark* paths only.
- **Texture library.** Paper grain / noise claims for Claude would be invention — I could not inspect
  a single asset or stylesheet. `05-ARTWORK-AND-ILLUSTRATIONS/` records observed *subjects* only.
- **Historical comparisons.** No archive access; recall is not evidence.

## What *is* solid

1. The seven official brand colours (hex, RGB, HSL) — OFFICIAL, Apache-2.0, quoted.
2. The official type pair and its 24pt+ heading rule — OFFICIAL.
3. WCAG contrast for every pair — MEASURED, reproducible, and it overturns the naive reading of the
   palette (the signature accent cannot carry text on light).
4. Anthropic's stated design philosophy — OFFICIAL, quotable, and it explicitly warns against
   imitating the brand's own palette.
5. Component anatomy of the **marketing** surfaces — OBSERVED, 15 components.
6. SpeakX's relationship to all of the above — MEASURED (identical canvas, same-hue clay).
