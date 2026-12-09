# Vectors and iconography — what is actually known

## Acquired: nothing

No SVG bytes were retrieved. `assets.claude.com` returned HTTP 500 through the fetch tool, and direct
`curl` is blocked by egress policy. Consequently there is **no** viewBox data, path geometry, stroke
width, corner treatment, or checksum in this document. A catalogue claiming otherwise would be
invention.

## Enumerable: the connector marks

The one genuinely enumerable icon set is third-party integration marks, served from a stable path:

```
https://claude.com/static/product-overview/marks/
    slack.svg
    gmail.svg
    google-calendar.svg
    google-drive.svg
    word.svg
    excel.svg
    powerpoint.svg
    amplitude.svg
    bigquery.svg
```

**These are not Anthropic iconography.** They are Google, Microsoft, Slack and Amplitude trademarks
rendered by Anthropic. Using them carries those vendors' trademark obligations, not Anthropic's
licence. See `LIC-005`/`LIC-006`.

Observed usage: rendered at roughly 16–20px beside a verb phrase in tool-use rows, and at the same
size in "From X" source links (`04-COMPONENT-LIBRARY/component-catalog.md`, C6/C8).

## Observed image URL conventions

Image assets use content-addressed SHA-1 filenames with query-string transforms:

```
https://assets.claude.com/<40-hex-sha1>.jpg?w=1920&fit=max&fm=webp
                                             ?w=2400&h=1260&fit=crop
                                             ?fm=webp&fit=max&w=480
```

Parameters seen: `w` (int), `h` (int), `q` (70 or 80), `fm` (webp), `fit` (`max` | `crop`). This
indicates a resizing CDN with on-demand format negotiation (AVIF/WebP negotiation implied by `fm`).
*OBSERVED from markup; the CDN software is not identified.*

## Geometric conventions — NOT measurable

Stroke weight, optical sizing, corner radii and baseline alignment for Anthropic's own icons cannot
be stated. They require the SVG source. Gap **G3**.
