package docs
package examples
package simulations

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, SVG, Styling}
import org.scalajs.dom

object Life {
  val styling = Styling("display: block; width: 100%; background: #ddd;").modifiedBy(
    " rect" -> "fill: white; cursor: pointer;",
    " rect.alive" -> "fill: #004479;"
  ).register()
}

/**
  * Conway's Game of Life. To complete it, make a pattern that stays the same from one step to the next.
  */
class Life(width:Int = 24, height:Int = 16)(onComplete: () => Unit) extends DHtmlComponent {
  type Cell = (Int, Int)

  private val glider:Set[Cell] = Set((2, 1), (3, 2), (1, 3), (2, 3), (3, 3))

  private val alive = stateVariable(glider)
  private val timer = stateVariable[Option[Int]](None)

  private def neighbours(c:Cell) =
    for dx <- -1 to 1; dy <- -1 to 1 if (dx, dy) != (0, 0) yield (c._1 + dx, c._2 + dy)

  private def step():Unit =
    val next = (
      for
        x <- 0 until width; y <- 0 until height
        n = neighbours((x, y)).count(alive.value.contains)
        if n == 3 || (n == 2 && alive.value.contains((x, y)))
      yield (x, y)
    ).toSet

    if next.nonEmpty && next == alive.value then
      stop()
      onComplete()
    alive.value = next

  private def toggle(c:Cell):Unit =
    alive.value = if alive.value.contains(c) then alive.value - c else alive.value + c

  private def start():Unit = timer.value = Some(dom.window.setInterval(() => step(), 250))

  private def stop():Unit =
    for t <- timer.value do dom.window.clearInterval(t)
    timer.value = None

  // Leaving the level takes this out of the page, so don't leave it running
  override def beforeDetach():Unit =
    stop()
    super.beforeDetach()

  override def render = <.div(
    <.svg(^.cls := Life.styling.className, ^.attr("viewBox") := s"0 0 ${width * 10} ${height * 10}",
      for x <- 0 until width; y <- 0 until height yield
        SVG.rect(^.cls := (if alive.value.contains((x, y)) then "alive" else "dead"),
          ^.attr("x") := x * 10 + 0.5, ^.attr("y") := y * 10 + 0.5, ^.attr("width") := 9, ^.attr("height") := 9,
          ^.onClick --> toggle((x, y))
        )
    ),
    <.div(^.cls := "controls",
      if timer.value.isEmpty then <.button(^.onClick --> start(), "Play") else <.button(^.onClick --> stop(), "Pause"),
      <.button(^.prop.disabled := timer.value.nonEmpty, ^.onClick --> step(), "Step"),
      <.button(^.onClick --> { alive.value = Set.empty }, "Clear"),
      <.button(^.onClick --> { alive.value = glider }, "Glider")
    )
  )
}
