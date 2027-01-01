# Changelog

## 0.4.0 (unreleased)

### Upgrading from 0.3

Most code needs no changes. Check these if they apply to you:

- **The aliases deprecated in 0.3-M2 are removed.** Use the new names:

  | Removed            | Use instead                                                   |
  |--------------------|---------------------------------------------------------------|
  | `VHtmlComponent`   | `DDomComponent` (or `DHtmlComponent` if it renders HTML)      |
  | `HTMLAppliable`    | `DHtmlModifier`                                               |
  | `VHTMLElement`     | `DHtmlElement`                                                |
  | `DElement.htmlNS`  | `html.NS`                                                     |
  | `DElement.svgNS`   | `svg.NS`                                                      |

- **`DefaultReconciler` takes `skipIdentical` instead of `shouldUpdate`.** If you built one yourself, e.g.
  `new DefaultReconciler(cond)`, use `Reconciler.onlyIf(cond)` instead. `onlyIf` can now also wrap any
  reconciler: `myReconciler.onlyIf(cond)`. `Reconciler.default` and `Reconciler.onlyIf` are unchanged.
- **Properties are now set when an element is created.** Before, a `^.prop(...)` only reached the DOM node on
  its first update. If you worked around that, for example by setting a value in `afterAttach`, the workaround
  can go.
- **Inline styles are also set on creation**, and now work on SVG elements too.
- **Unchanged properties and styles are no longer rewritten on update.** A property is still written back if
  the live DOM value differs, so a value the user has changed (e.g. text typed into an input) is still restored.
- **`PushVariable` no longer notifies when set to an equal value.** If you mutate the held value in place and
  need listeners to hear about it, call the new `refresh()`.
- **`DElementBuilder.apply(name, key, ns)` sets the key correctly.** It used to set a key only when none was
  given. If you relied on that, check your keys.
- **Dynamic elements build their static children once and reuse them.** They used to rebuild them on every
  change. Children are still asked to update, so components inside a dynamic element still re-render with it.
  Reads that depend on a dynamic value should be inside its `map` or the `yield` of a `for`; a plain expression
  in a dynamic element is evaluated once, when the element is described.

- **`Markup.Fixed` needs its outer element**, e.g. `marked.Fixed(text, <.div())`. If you called `marked.Fixed(text)`, use
  `marked.div(text)` instead.

#### Sites that use Doctacular

- **`installMarked` is removed.** Load marked.js with a script tag before your own script, or import it from npm, and
  declare a `Markup` that calls it. The Pages section of the docs has an example.

- **`Challenge.Level` takes its stages in a second parameter list.** Search for `Level(`.

  ```scala
  Level("Intro", Seq(a, b))          // before
  Level("Intro")(Seq(a, b))          // after

  case Level(name, stages) => ...    // before
  case l @ Level(name) => l.stages   // after
  ```

  Levels are now equal if they have the same name. Before, they were rarely equal, as stages are components.

- **Completed stages have a green tick as their icon.** They used to look like any other stage unless the site styled
  `.stage-link.complete`. If it did, check that the two look right together. The colour is
  `--challenge-stage-complete-color`.

- **In a `ListPathPlayer`, `kind` and `defaultSubpath` are members of the player, not extension methods.** Search for
  `ListPathPlayer`. If the site defines its own player, move those two out of the `extension` block. `view` stays in it.

  ```scala
  given ListPathPlayer[MyContent] with
    def kind = "my-content"
    def defaultSubpath = List("0")

    extension (c:MyContent)
      def view(name:String, subpath:List[String]) = ...
  ```

- **Decks, videos, challenges, and other content are built when first visited**, not when the site starts, and are then
  kept. Nothing needs changing unless the site relied on their side effects at startup. To benefit, define content with
  `def` or `lazy val`: a `val` is built as soon as anything else in the same object is used.

- **A challenge's navigation is on the left, and narrower: 240px instead of 320px.** The whole challenge is still
  1920 x 1080 and the header is still 50px high, but a stage is now 1680 x 1030 instead of 1600 x 1030. In a site that has
  challenges, search its stages for:

  - widths that assume 1600px (e.g. `1600`, or `800` for half). These won't be cut off, but will leave an 80px gap on the
    right. Prefer `100%`, or change them to suit 1680px. To keep a stage at exactly 1600px, use
    `Challenge.Sizing.Fixed(1840, 1080)`, which leaves thin bars at the sides of a 16:9 screen.
  - content placed relative to the window or the whole challenge, rather than its stage, which may now be under the
    navigation.
  - text that says the navigation is on the right.

- **Challenges now take their colours and fonts from the site.** They used to have a dark grey header, a white
  navigation panel, and a purple current level, whatever the site looked like. To make them match a site:

  - Search for `leftSideBarStyle.addRules` and `sideBarToggleStyle.addRules`. If they set a `background` or `border`,
    set these on the new `themeStyle` instead, which pages and challenges share. (The old rules still work, but only
    affect pages.)

    ```scala
    // before
    site.pageLayout.leftSideBarStyle.addRules("background: aliceblue; border: none;")
    site.pageLayout.sideBarToggleStyle.addRules("background: aliceblue; border: none;")

    // after
    site.pageLayout.themeStyle.addRules("--site-nav-background: aliceblue; --site-nav-border: none;")
    ```

    There are also `--site-nav-active-background` and `--site-nav-accent`, for the current page or level.
  - Rules added to `site.pageLayout.contentStyle` now apply to challenges as well as pages. Check that they suit the
    challenges' stages, particularly margins on headings.
  - Colours can be changed just for challenges, using the `--challenge-...` variables. These are listed under "Matching
    your site" on the Challenges page of the docs, with an example that restores a dark header.

- **The HTML and CSS of challenges has changed.** Search the site's stylesheets, and any calls to
  `Challenge.defaultTheme.addRules`, for these classes:

  | Class                               | What changed                                                               |
  |-------------------------------------|----------------------------------------------------------------------------|
  | `.challenge-wrapper`                | Its grid uses named areas: `header`, `top-right`, `nav`, and `stage`. Remove rules that place its children by row or column number. |
  | `.stage-progress`, `.page-controls` | Now inside a new `.challenge-nav`, not directly inside `.challenge-wrapper`. |
  | `.countdown-box`                    | Only as wide as its content (it was 320px). If its content needs a width, set one. |
  | `.stage-link`                       | `font-size` no longer sizes the icon. Set `width` and `height` on `.stage-icon::before`. `color` still works. |
  | `.video-stage`, `.default-stage`    | Now empty elements that also have the class `.stage-icon`. The icon is a shape drawn by `::before`. |
  | `.challenge-name`                   | Now an `h1` instead of a `span`, so the site's heading styles apply to it.  |
  | `.home-icon`                        | Now an empty element. The icon is the `content` of `::before`.              |

- **Custom challenge headers don't get the button to exit full screen automatically.** Search for `new Challenge(`. If the
  site passes its own `header` and the challenge is a fixed size, include `Challenge.scalingToggle(c)` near the top left.

- **If the site creates a `Challenge` for each route itself**, rather than using `site.addChallenge`, moving between stages
  re-creates them, so videos lose their place. Use `site.addChallenge`, or keep one `Challenge` and call `show` on it.

- **Long pieces of reading may be better as responsive challenges.** This is optional: see `Challenge.Sizing` below.

### Fixed

- Dynamic elements duplicated their static children every time a dynamic value changed.
- Dynamic elements leaked subscriptions to dynamic attributes and properties, and kept them after being detached.
- Dynamic attributes and properties inside a dynamic element were set under the element's tag name instead of
  their own name.
- Dynamic properties were turned into strings, losing their JavaScript type (e.g. booleans).
- Dynamic content nested inside a collection was not detected.
- Nested elements inside a dynamic element did not get `beforeAttach` / `afterDetach`.
- Detaching a dynamic element scheduled a pointless re-render.
- `DynamicValue.flatMap` did not update when the inner value changed, and kept subscriptions to inner values it
  no longer used.
- Decks, videos, challenges, and other content added to a `Site` were all built when the site started. Each is now
  built when it is first visited, and then kept.
- Moving between stages of a challenge in a `Site` re-created all the stages in the level, so videos reloaded and
  lost their place. They are now only re-created when moving between levels.
- A long list of stages in a challenge's level now wraps onto more lines.
- Decks shown as a gallery had a long blank area after the last slide, because `WindowWidthScaler` took up as much space
  as the slides would before scaling. In a narrow window, they also made the page 1920px wide.
- The rules in a `StyleSuite`'s stylesheet are now in the order the `Styling`s were registered. Before, the order was
  random on each page load, so if two `Styling`s on an element set the same property, which one won could vary.
- Removed debug output from `DynamicElement` and `ScaleToFit`.

### Added

- `Reconciler.isolated`: like `Reconciler.default`, but a kept child whose target is the same instance is left
  alone. Use `^.reconciler := Reconciler.isolated` on a dynamic element whose static children keep themselves up
  to date.
- `onlyIf` on any reconciler.
- `Reconciler.updateChild`, for writing your own reconciler from `DefaultReconciler`'s `diffs` and `processDiffs`.
- `PushVariable.refresh()`.
- `DElement.attributeValue` and `DElement.propertyValue`.
- `Challenge.Sizing`. Challenges can be responsive, which suits books and reading:
  `site.addChallenge(name, levels, Challenge.Sizing.Responsive)`. The default is still to scale fixed dimensions to the
  window, which can now be set, e.g. `Challenge.Sizing.Fixed(1280, 720)`.
- A button in the default header of fixed-size challenges to exit full screen. This turns off scaling to the window, so
  that users can zoom in with the browser. `Challenge.scalingToggle(c)` adds it to a custom header.
- A `Challenge.Stage`'s `completion` can be a `DynamicValue[Completion]`, and the challenge then updates its navigation
  whenever it changes. Stages that return a `Completion` still work as before. To use it (this is optional), keep the
  completion in `val progress = stateVariable[Completion](Incomplete)` and define `def completion = progress.dynamic`.
  Callbacks that only re-render the challenge (e.g. `onCompletionUpdate`) are then not needed. Where the completion is kept
  is up to the site, so it can be saved: see "Saving progress" on the Challenges page of the docs. Code that reads
  `stage.completion` should use `Challenge.currentCompletion(stage)`.
- In Wren, `ValueSlider` has a `step`.
- The icons in challenges are set in the CSS, so sites can change them with `Challenge.defaultTheme.addRules`.
- Audio, e.g. podcasts. Define a given `AudioPlayer[T]` for your type of audio, then use `site.addAudio(name, audio)` or
  `Medium.Audio(() => audio)`.
- `Medium.VerticalList` and `site.addVerticalList` show several media on one page, one above another. Items wrapped in
  `Pinned` stay in view as the page scrolls, e.g. to keep a video above its slides:
  `site.addVerticalList(name, Pinned(Medium.Video(() => myVideo)), Medium.Deck(() => myDeck))`. A pinned item takes the height it
  needs, up to 40% of the window. Use `Pinned(item, maxHeight = "25vh")` to change that.
- `site.addMedium(name, medium)` adds a single item of any `Medium`.
- `StaticRender.toHtml(blueprint)` and `StaticRender.toSvg(blueprint)` write a blueprint out as text, without needing a
  DOM, e.g. to save a diagram as an image file. `toSvg` can include the `Styling`s used inside the diagram:
  `StaticRender.toSvg(diagram, styles = Seq(myStyleSuite))`. See "Rendering to text" in the docs.
- `StyleSuite.css` gives the text of a suite's stylesheet.
- `Styling`s can be named, to make them easier to recognise in the browser's inspector:
  `Styling("color: red;").named("warning").register()` has a class name such as `warning-뜩胩鿴颴鋈鼓蚔`.
  Doctacular's and the templates' own `Styling`s are now named, e.g. `page-sidebar` and `challenge-theme`.

### Docs

- New sections on rendering part of a page from a dynamic value, what updates when, and choosing a reconciler.
- Corrected: `<--` bindings update in the next animation frame, not immediately.
