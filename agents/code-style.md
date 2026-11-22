# Code style for agents

Write code for a person who will read and maintain it. Clarity takes priority over minimizing lines, tokens, or diff size. These conventions apply to new and modified code throughout the repository; the Android resource guidance applies to `app`. Existing code may not yet follow them. Improve the code you touch without undertaking an unrelated project-wide rewrite.

## Formatting and structure

- Use four spaces for indentation. Keep lines short enough to read without horizontal scrolling; aim for about 100–120 characters, breaking earlier when that improves clarity. Do not force awkward breaks to meet a number.
- Put each parameter or argument on its own line when a declaration or call is long or has several arguments. Align the closing parenthesis with the start of the declaration or call. Short, obvious calls may remain on one line.
- Break long Compose `Modifier` chains across lines, with each operation on its own line. Preserve operation order: changing it can change behavior.
- Put separate statements on separate lines. Expand lambdas, `if`/`else`, and `when` branches when their contents are nontrivial. Do not join statements with semicolons or pack nested UI and conditions onto one line.
- Prefer clear names and named arguments when they clarify the meaning of booleans, numbers, or multiple similar values. Extract complex conditions or repeated expressions into descriptively named local values; avoid creating abstractions for trivial one-off code.
- Keep functions and composables focused. Extract a meaningful section when it makes the caller easier to understand, without fragmenting straightforward UI into tiny wrappers.
- Use normal imports instead of fully qualified names in expressions, unless a name conflict requires qualification. Avoid wildcard imports in new or substantially edited files. Keep imports organized.
- Follow the user's example for multiline declarations and calls; an annotation may share a line with a short declaration. Do not add trailing commas solely to enforce a different style.

For example:

```kotlin
@Composable private fun DesignIcon(
    resource: Int,
    size: Dp,
    description: String? = null,
    tint: Color? = null
) {
    Image(
        painterResource(resource),
        description,
        Modifier.size(size),
        colorFilter = tint?.let { ColorFilter.tint(it) }
    )
}
```

```kotlin
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 29.dp, vertical = 16.dp)
        .heightIn(min = 67.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
    // Content
}
```

## Compose and UI resources

- Put user-visible text, including accessibility descriptions, labels, empty states, and error messages owned by the app, in `app/src/main/res/values/strings.xml`. Use `stringResource` in composables and Android resource APIs where appropriate elsewhere. Use descriptive resource names and reuse existing strings when their meaning is the same.
- Use formatted string resources for text with values, and plurals for quantities where appropriate. Do not concatenate localized fragments or translate protocol values, IDs, server data, log messages, or test fixtures as if they were UI copy. Preserve existing Russian wording when moving it; do not introduce translations without a request.
- For Compose colors, prefer semantic `MaterialTheme.colorScheme` roles when they express the intended role. Define design-specific colors centrally in `app/src/main/java/com/edu/standalone/ui/theme/Color.kt`, and expose or group them with meaningful role-based names through the theme when appropriate. Reuse existing definitions instead of scattering hexadecimal values or screen-local duplicates. Distinct semantic roles can share a color value without being coupled by an inappropriate name.
- Use `app/src/main/res/values/colors.xml` for colors needed by XML or Android resource consumers. Avoid maintaining duplicate independent definitions of the same design token in XML and Kotlin; choose a source appropriate to its consumers and reuse it. Built-in colors such as `Color.Transparent` may be used directly when their meaning is clear.
- Respect the current visual design and light/dark or dynamic-color behavior when consolidating colors. A change from a fixed color to a theme role is not automatically equivalent: verify the resulting appearance and preserve the intended colors unless a visual change is requested.
- Keep dimensional values readable; reuse named constants or theme tokens for shared design values when that makes their purpose clearer. Do not introduce a resource or abstraction for every one-off measurement.

## Working in existing code

- Preserve behavior, accessibility, and existing user changes while formatting or extracting resources. Do not mix a broad cleanup with an unrelated fix.
- When changing an existing screen, move relevant hardcoded text and colors to the conventions above as practical within the requested scope. If a wider migration is needed, explain what remains rather than silently changing unrelated screens.
- Run checks appropriate to the change. For resource or Kotlin changes, build or run relevant tests where possible; report what was verified and any limits. Documentation-only edits do not require an app build.
