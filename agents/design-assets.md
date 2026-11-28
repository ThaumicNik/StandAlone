# Figma designs and asset imports

Follow the user's requested screen and asset scope. Preserve application behavior,
existing user changes, accessibility, and the original design unless a change is requested.

## Inspect the source

- Use the connected Figma MCP server, including Open Figma MCP when requested, to
  inspect the original nodes and export assets. Check the live document before
  relying on node IDs recorded in project documentation.
- Identify the correct component or variant, its dimensions, transparent padding,
  colours, and any clipping, masks, strokes, or effects. Export the complete icon
  container when its padding is part of the design.
- Reuse existing project assets when they already represent the intended design.
  Implement screen layouts with native Compose components; do not use a screenshot
  of an entire screen as the interface.

## Choose and import the asset format

- Export icons, logos, and other suitable vector artwork from the original Figma
  vectors as SVG. Do not rasterize them first or trace a PNG back into a vector.
- Convert SVG exports to Android VectorDrawable XML using Android Studio's Vector
  Asset importer or its Svg2Vector converter. Put the XML files in
  `app/src/main/res/drawable/`; raw SVG files are not drawable resources supported
  by the app's existing Compose `painterResource` calls.
- Inspect conversion warnings. Android vectors support a subset of SVG features;
  verify clipping, fill rules, gradients, masks, and effects instead of silently
  dropping unsupported features. Use PNG or WebP for photos, raster artwork, or
  effects that cannot be faithfully represented as a vector.
- Preserve the viewport, aspect ratio, internal spacing, fill rules, colours, and
  transparency. Keep monochrome icons tintable where the UI requires it; preserve
  meaningful colours in multicolour or status assets. Follow `code-style.md` for
  colour resources and theme conventions.
- Use descriptive Android resource names in lowercase snake_case, such as
  `ic_search.xml` or `ic_sync_error.xml`. Do not include `figma`, exporter names,
  node IDs, or design-tool provenance in asset filenames. Record provenance and
  source node mappings in the relevant design documentation instead.
- Reuse resource names for format-only replacements unless a rename is requested.
  Update all references when renaming, check for resource-name collisions, and
  remove superseded assets after verifying their replacements. Keep temporary
  exports and conversion helpers under the ignored `build/` directory.

## Verify and report

- Render each converted drawable and visually compare it with the source export
  or previous asset, including transparent regions and intended display sizes.
- Build the Android app after changing drawable resources or their references.
  Check that obsolete filenames and resource references are gone, and update the
  relevant design documentation with final asset names and source mappings.
- After resource additions or renames, rebuild and refresh Android Studio's
  previews so their loaded `R` classes match the updated Kotlin code. If a preview
  reports `NoSuchFieldError` for a drawable that exists, inspect the generated `R`
  class before changing source code: the preview may still hold an older resource
  class. A command-line APK build does not refresh the IDE's preview session.
- Report compilation, standalone visual comparison, and emulator/device checks
  separately. Claim runtime verification only when it was actually performed.
