# Third-party resources

**Nothing in this directory is Anthropic.** These are supplementary open libraries useful for
building an independent system. Never attribute them to Anthropic, and never mix them into a claim
about Anthropic's design language.

| Library | URL | Licence | Use |
|---|---|---|---|
| Lucide | https://lucide.dev/ | ISC | Icon set — closest in temperament to a restrained line system |
| Phosphor | https://phosphoricons.com/ | MIT | Multi-weight icon family including duotone |
| Tabler | https://tabler.io/icons | MIT | Dense outline set, ~1.5–2px strokes |
| Heroicons | https://heroicons.com/ | MIT | Outline + solid pairs |
| Google Fonts | https://fonts.google.com/ | OFL / Apache | Poppins and Lora are both here |
| unDraw | https://undraw.co/ | Custom permissive | Flat illustrations, recolourable |
| Open Doodles | https://www.opendoodles.com/ | CC0 | Hand-drawn sketch set |
| SVGREPO | https://www.svgrepo.com/ | Per-asset (mixed) | **Check each licence individually** |

## Selection guidance

Anthropic's accent palette is warm and its surfaces are quiet, so icon systems with heavy strokes or
filled/solid defaults will fight it. Prefer sets that let you set stroke weight explicitly and that
have a matching outline/solid pair, so state changes need not swap families.

**Licence caution:** SVGREPO mixes CC0, MIT and unknown-provenance assets. Never import from it
without recording the per-asset licence in `14-MANIFESTS/licenses.json`.
