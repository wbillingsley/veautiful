package docs


import com.wbillingsley.veautiful.{PushVariable, DynamicValue}
import com.wbillingsley.veautiful.html.{HTML, <, ^, Animator, DHtmlComponent, getTargetValue}
import HTML.*
import scalajs.js
import org.scalajs.dom

val time = for _ <- Animator.now yield (new js.Date()).toLocaleTimeString()

val loggedInUser = PushVariable[Option[String]](None)()

def userBanner = <.dynamic.div(
  for u <- loggedInUser.dynamic yield u match {
    case Some(name) => <.span(s"Logged in as $name ", <.button(^.onClick --> (loggedInUser.value = None), "Log out"))
    case None => <.span(<.button(^.onClick --> (loggedInUser.value = Some("Algernon")), "Log in"))
  }
)

object HelloMyNameIs extends DHtmlComponent {
  val name = stateVariable("Fred")

  def render = div(
    label("My name is "),
    input(
      ^.prop("value") := name.value, ^.onInput ==> getTargetValue.pushTo(name)
    )   
  )
}

object GreetHMNIS extends DHtmlComponent {

  val name = dynamicState(HelloMyNameIs.name.dynamic)
  def render = div(s"Hello ${name.value}")
}

def dynamicState = <.div(Common.markdown(
  """# Dynamic state
    |
    |Veautiful tries to avoid directing you how to write your data store. There are a lot of very good frameworks for holding and 
    |streaming reactive data, and usually your best approach is to use one and write a little component that knows how to render that sort
    |of state.
    |
    |However, there is a little framework for dynamic bindings built in. It's efficient, easy, and does the job well, but has a very narrow scope.
    |
    |(It's a cut-down version of `Latch` from my "handy" library, that I've used for many years. But whereas Latch is designed always to work with
    |Futures, DynamicValue is synchronous.)
    |
    |### Push variables and pull values
    |
    |The very small concept I'd like to give you for how these work is *push* and *pull*
    |
    |* A `PushVariable` is a variable that we can set and it can trigger some operation when we set it. State variables in components are push values.
    |* A `DynamicValue`, or *pull* value, is a lazy value that we can read from that might change. 
    |
    |If you have a `PushValue`, you can get a dynamic value from it by calling `.dynamic` on it. This is a little like the relationship between a 
    |`Promise` and a `Future`, except this is all synchronous.
    |
    |However, you can also create dynamic variables that don't come from push variables. For example, `Animator.now` holds the value of 
    |`performance.now` as a dynamic variable, updated every animation frame when it is in use.
    |
    |Dynamic variables have `map` so you can derive other values from them, but very few other methods. (Mostly because I haven't needed many other methods
    |from them.) 
    |
    |### Dynamic state in components
    |
    |In an earlier example, we called `stateVariable` to create a variable that we could push to, and it would trigger a re-render of that component.
    |We can also use `dynamicState` to hook a component up so that it will rerender if a dynamic value changes.
    |
    |Let's do the terribly contrived example of having one component with a push variable and another component that rerenders dynamically based on
    |its value.
    |
    |```
    |object HelloMyNameIs extends DHtmlComponent {
    |  val name = stateVariable("Fred")
    |
    |  def render = div(
    |    label("My name is "),
    |    input(
    |      ^.prop("value") := name.value, ^.onInput ==> getTargetValue.pushTo(name)
    |    )   
    |  )
    |}
    |
    |object GreetHMNIS extends DHtmlComponent {
    |  val name = dynamicState(HelloMyNameIs.name.dynamic)
    |  def render = div(s"Hello ${name.value}")
    |}
    |```
    |
    |""".stripMargin),
  <.div(^.cls := embeddedExampleStyle.className,
    HelloMyNameIs
  ),
  <.div(^.cls := embeddedExampleStyle.className,
    GreetHMNIS
  ),
  Common.markdown("""
    |
    |### Dynamic HTML
    |
    |Normally, when we write our UI, we're describing the structure that we want our component to render at this moment:
    |
    |```
    |div(
    |  h1("My heading"),
    |  p("My content")
    |)
    |```
    |
    |However, the DSL also allows us to insert *dynamic* elements, that can also receive dynamic modifiers
    |
    |```scala
    |dynamic.div(
    |  h1("My heading", ^.style("color") <-- dynamicColorVal),
    |  dynamicContent
    |)
    |```
    |
    |Those dynamic elements in the rendering tree will listen to the dynamic modifiers, and update themselves when they change:
    |
    |* A dynamic property or attribute binding (using `<--`) will update when its value changes
    |* A dynamic variable containing content or other modifiers will update that content when its value changes
    |
    |Either way, the update happens in the next animation frame, so several changes in a row cause only one update.
    |
    |
    |For example, let's show the time. `Animator.now` has a dynamic value containing the result of performance.now; let's derive
    |a dynamic value of the current time in a readable format:
    |
    |```scala
    |// As it's a time value, let's just derive it from Animator.now
    |val time = for _ <- Animator.now yield (new js.Date()).toLocaleTimeString()
    |```
    |
    |We can now just throw our dynamic time variable into the children of a dynamic `p` element:
    |
    |```scala
    |div(
    |  dynamic.p(
    |    "The time now is ", time
    |  )
    |)
    |```
    |
    |
    |""".stripMargin),
  <.div(^.cls := embeddedExampleStyle.className,
    <.dynamic.p(
        "The time now is ", time
    )
  ),
  Common.markdown("""
    |
    |### Rendering part of the page from a dynamic value
    |
    |A dynamic value can also produce a whole piece of content. For example, the user section of a banner, which depends on who is 
    |logged in:
    |
    |```scala
    |val loggedInUser = PushVariable[Option[String]](None)()
    |
    |def userBanner = <.dynamic.div(
    |  for u <- loggedInUser.dynamic yield u match {
    |    case Some(name) => <.span(s"Logged in as $name ", <.button(^.onClick --> (loggedInUser.value = None), "Log out"))
    |    case None => <.span(<.button(^.onClick --> (loggedInUser.value = Some("Algernon")), "Log in"))
    |  }
    |)
    |```
    |
    |""".stripMargin),
  <.div(^.cls := embeddedExampleStyle.className,
    userBanner
  ),
  Common.markdown("""
    |
    |This works a little like an inline component: the body of the `yield` is its render function, and it runs again whenever 
    |`loggedInUser` changes.
    |
    |### What updates when
    |
    |When one of a dynamic element's values changes, the element re-renders, much like a lightweight component. Its static children 
    |are built once and reused, but they are still asked to update, so a component inside a dynamic element re-renders when the 
    |dynamic element does.
    |
    |The rule of thumb is to put everything that depends on a dynamic value *inside* the function that derives from it (the `map`, or
    |the `yield` of a `for`). A plain expression written directly in a dynamic element is evaluated once, when the element is described,
    |so it will not change:
    |
    |```scala
    |dynamic.div(
    |  p(model.name),                                  // read once, when this is rendered
    |  for c <- count yield p(s"$c and ${model.name}") // read again every time count changes
    |)
    |```
    |
    |If a piece of the page depends on state that isn't dynamic, make it a component.
    |
    |Dynamic elements are at their best binding values into small elements, and rendering small pieces of content from a dynamic 
    |value. For a larger piece of UI with its own structure, a component (using `dynamicState`) is usually clearer.
    |
    |If a dynamic element's static children keep themselves up to date (for instance, they are dynamic elements themselves), 
    |you can stop them being asked to update on every change with `^.reconciler := Reconciler.isolated`. That's an optimisation 
    |for large static children; most of the time you won't need it.
    |
    |### Why `dynamic.div`?
    |
    |This is a stylistic choice of mine. You could, if you wanted, just import the dynamic version of everything and have *all* your elements
    |be the dynamic versions
    |
    |```
    |import com.wbillingsley.veautiful.html.HTML.dynamic.*
    |```
    |
    |However, when I'm describing a component, I like to be more intentional and explicit about whether the tree it will render is 
    |dynamic (elements within it will re-render on their own) or whether the tree will only rerender if the component rerenders.
    |
    |```
    |div(
    |  p("Just some text")
    |  dynamic.p(dynamicContent) // This makes it easier for me to see what's going on
    |)
    |```
    |
    |Dynamic elements do have a little more machinery in them than regular DElements, as they have to remember their blueprints if they need to resync.
    |Although this is all fairly efficient, I think that it's more idiomatic to use the light version most of the time and dynamic
    |elements only when we're actually giving it a dynamic modifier.
    |
    |""".stripMargin)
)