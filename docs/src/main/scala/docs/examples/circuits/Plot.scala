package docs
package examples
package circuits

import com.wbillingsley.veautiful.html.{<, ^, SVG, Styling}

/** A small scatter plot. Both axes start at zero. */
case class Plot(
  xMax:Double, xLabel:String, formatX:Double => String,
  yMax:Double, yLabel:String, formatY:Double => String
) {
  private val w = 500
  private val h = 240

  private def x(v:Double) = w * v / xMax
  private def y(v:Double) = h - h * v / yMax

  def apply(points:Seq[(Double, Double)]) =
    <.svg(^.cls := Plot.styling.className, ^.attr("viewBox") := s"-60 -30 ${w + 80} ${h + 85}",
      SVG.path(^.attr("d") := s"M 0 0 L 0 $h L $w $h"),
      for i <- 0 to 5 yield
        val v = xMax * i / 5
        SVG.text(^.cls := "x-tick", ^.attr("x") := x(v), ^.attr("y") := h + 20, formatX(v)),
      for i <- 0 to 5 yield
        val v = yMax * i / 5
        SVG.text(^.cls := "y-tick", ^.attr("x") := -8, ^.attr("y") := y(v) + 5, formatY(v)),
      SVG.text(^.cls := "x-tick", ^.attr("x") := w / 2, ^.attr("y") := h + 45, xLabel),
      SVG.text(^.attr("x") := -50, ^.attr("y") := -15, yLabel),
      for (px, py) <- points yield SVG.circle(^.attr("cx") := x(px), ^.attr("cy") := y(py), ^.attr("r") := 3)
    )
}

object Plot {
  val styling = Styling("display: block; width: 100%; max-width: 640px; font-size: 14px;").modifiedBy(
    " path" -> "fill: none; stroke: #888;",
    " circle" -> "fill: #004479;",
    " .x-tick" -> "text-anchor: middle;",
    " .y-tick" -> "text-anchor: end;"
  ).register()
}
