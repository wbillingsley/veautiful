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

#### Sites that use Doctacular

- **`Challenge.Level` takes its stages in a second parameter list.** Search for `Level(`.

  ```scala
  Level("Intro", Seq(a, b))          // before
  Level("Intro")(Seq(a, b))          // after

  case Level(name, stages) => ...    // before
  case l @ Level(name) => l.stages   // after
  ```

  Levels are now equal if they have the same name. Before, they were rarely equal, as stages are components.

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

- **If the site creates a `Challenge` for each route itself**, rather than using `site.addChallenge`, moving between stages
  re-creates them, so videos lose their place. Use `site.addChallenge`, or keep one `Challenge` and call `show` on it.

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
- Removed debug output from `DynamicElement` and `ScaleToFit`.

### Added

- `Reconciler.isolated`: like `Reconciler.default`, but a kept child whose target is the same instance is left
  alone. Use `^.reconciler := Reconciler.isolated` on a dynamic element whose static children keep themselves up
  to date.
- `onlyIf` on any reconciler.
- `Reconciler.updateChild`, for writing your own reconciler from `DefaultReconciler`'s `diffs` and `processDiffs`.
- `PushVariable.refresh()`.
- `DElement.attributeValue` and `DElement.propertyValue`.

### Docs

- New sections on rendering part of a page from a dynamic value, what updates when, and choosing a reconciler.
- Corrected: `<--` bindings update in the next animation frame, not immediately.
