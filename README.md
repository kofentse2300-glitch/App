# Anime Shaders (Forge 1.20.1)

Client-side Forge mod: anime cel-shading + ink outlines + bloom + blowing wind, with its own shader-pack loader.

* **Wind**: in-world streak ribbons + petals, grass/flowers/ferns bend and leaves ripple (vertex shader overrides of `rendertype_cutout[_mipped]`), plus screen-space wind streaks and drifting petals.
* **Loader**: packs live in `<game dir>/animeshaders/` as folders or `.zip` (must contain `shaders/post/anime.json`, namespace `animeshaders`). A copy of the built-in pack is exported to `animeshaders/anime-template/` on first launch to edit.
* **Keys** (Controls > Anime Shaders): `U` toggle, `I` reload packs, `O` next pack.
* **Config**: `config/animeshaders-client.toml`.
