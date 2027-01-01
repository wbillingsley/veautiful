package docs
package examples

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, DHtmlModifier, Styling}
import com.wbillingsley.veautiful.doctacular.{Challenge, VideoPlayer}
import docs.doctacular.{YouTube, given}

/** How a stage lays out its content. This lets the same content be used for a fixed size challenge and a responsive one. */
enum Arrangement:
  /** Instructions on the left and the exercise on the right. Suits a fixed size challenge, which always has the space for it. */
  case SideBySide

  /** One column, like the page of a book, with the exercise after its instructions. Suits a responsive challenge. */
  case Stacked

/** Styles shared by the example stages. Sizes are mostly in ems, so that they suit both arrangements. */
val exampleStyling = Styling("").modifiedBy(
  // A fixed size challenge is usually scaled down to fit the window, so its text needs to be larger
  ".side-by-side" -> "font-size: 22px;",
  ".stacked .reading" -> "max-width: 46em; margin: 0 auto;",
  ".stacked .exercise" -> "margin: 2em 0;",
  // Lets anything that is too wide for a phone scroll, rather than making the page wider
  " .exercise" -> "overflow-x: auto;",
  " .example-table" -> "overflow-x: auto; margin-bottom: 1em;",
  " .source" -> "font-size: 85%; color: #666;",
  " .done" -> "color: #2a7a3b; font-weight: bold;",
  " .controls" -> "display: flex; flex-wrap: wrap; gap: 0.5em; margin: 1em 0;",
  " .controls button" ->
    "font-size: inherit; color: inherit; padding: 0.25em 0.8em; border: 1px solid #aaa; border-radius: 6px; background: white; cursor: pointer;",
  " .controls button:disabled" -> "opacity: 0.5; cursor: default;",
).register()

private def arranged(content:DHtmlModifier*)(using arrangement:Arrangement) = arrangement match {
  case Arrangement.SideBySide =>
    <.div(^.cls := s"${exampleStyling.className} side-by-side", Challenge.textColumn(content*))
  case Arrangement.Stacked =>
    <.div(^.cls := s"${exampleStyling.className} stacked", Challenge.textColumn(<.div((^.cls := "reading") +: content*)))
}

/** Something to read */
class MarkdownStage(content:String)(using Arrangement) extends Challenge.Stage:
  val kind = "text"
  def completion = Challenge.Open
  override def render = <.div(arranged(Common.markdown(content)))

/** A video. In a fixed size challenge it fills the stage; in a responsive one, it fits the width of the window. */
class VideoStage(video:YouTube, source:String)(using arrangement:Arrangement) extends Challenge.Stage:
  val kind = "video"
  def completion = Challenge.Open
  override def render = arrangement match {
    case Arrangement.SideBySide => <.div(^.cls := s"${exampleStyling.className} side-by-side",
      video.embeddedPlayer(1680, 945),
      <.div(^.style := "margin: 20px 50px;", sourceLine(source))
    )
    case Arrangement.Stacked => <.div(^.cls := videoStyling.className, arranged(video.embeddedPlayer(1680, 945), sourceLine(source)))
  }

val videoStyling = Styling("").modifiedBy(
  " .stacked .reading" -> "max-width: 960px;",
  " iframe" -> "display: block; width: 100%; height: auto; aspect-ratio: 16 / 9; margin-bottom: 1em;"
).register()

/** Says where an example came from, as inline markdown */
def sourceLine(s:String) = <.div(^.cls := "source", Common.markdown(s))

/**
  * Instructions, and a widget that calls a function when the user has completed it.
  *
  * @param source says where the example came from
  */
class ExerciseStage(source:String, instructions:DHtmlModifier*)(
  createWidget: (() => Unit) => DHtmlComponent
)(using arrangement:Arrangement) extends Challenge.Stage:
  val kind = "exercise"

  // Setting a state variable re-renders the stage. Because `completion` is dynamic, the challenge updates its navigation too.
  private val progress = stateVariable[Challenge.Completion](Challenge.Incomplete)
  def completion = progress.dynamic

  // This is a val so that the widget is kept when the stage re-renders
  private val widget = createWidget(() => progress.value = Challenge.Complete(mark = Some(1), medal = None))

  private def message = progress.value match {
    case Challenge.Complete(_, _) => <.p(^.cls := "done", "✓ Completed")
    case _ => <.p()
  }

  override def render = arrangement match {
    case Arrangement.SideBySide => <.div(^.cls := s"${exampleStyling.className} side-by-side",
      Challenge.textAndEx((instructions ++ Seq(message, sourceLine(source)))*)(
        Challenge.textColumn(<.div(^.cls := "exercise", widget))
      )
    )
    case Arrangement.Stacked => <.div(
      arranged((instructions ++ Seq(<.div(^.cls := "exercise", widget), message, sourceLine(source)))*)
    )
  }
