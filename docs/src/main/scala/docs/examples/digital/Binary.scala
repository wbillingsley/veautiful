package docs
package examples
package digital

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, Styling, VHtmlContent}
import org.scalajs.dom

object Binary {

  val styling = Styling("border: 1px solid #aaa; border-collapse: collapse; text-align: center;").modifiedBy(
    " th" -> "background: #e4e4e4; padding: 0.35em var(--cell-padding, 0.35em); min-width: var(--cell-min-width, 2.2em); font-size: 85%;",
    " td" -> "padding: 0.35em var(--cell-padding, 0.35em); font-family: monospace;",
    // A line between each group of four bits
    " .nibble-end" -> "border-right: 1px solid #aaa;",
    " .hex" -> "background: bisque; border-left: 1px solid #aaa;",
    " .decimal" -> "background: lightblue; border-left: 1px solid #aaa;",
    " .target" -> "background: orange; border-left: 1px solid #aaa;",
    " .target.matched" -> "background: lightgreen;",
    " button" -> "width: 1.8em; padding: 0.1em 0; border: 1px solid #aaa; border-radius: 4px; background: white; color: inherit; font: inherit; cursor: pointer;"
  ).withAtRules(
    // Fits eight bits and a target on a phone
    "@media (max-width: 500px)" -> "font-size: 85%; --cell-padding: 0.1em; --cell-min-width: 1.5em;"
  ).register()

  def hexString(n:Int, bits:Int = 8) = if bits > 4 then f"$n%02X" else f"$n%X"

  /**
    * A number's bits, and its value.
    *
    * @param powers show the columns as powers of two (e.g. 2³ rather than 8)
    * @param hex    also show the number (and any target) in hexadecimal
    * @param target a number the user is trying to match
    * @param flip   if given, the bits are buttons that call this with the value of the bit
    */
  def table(
    n:Int, bits:Int = 8, powers:Boolean = false, hex:Boolean = false, target:Option[Int] = None, flip:Option[Int => Unit] = None
  ) = {
    val columns = (0 until bits).reverse
    def columnClass(i:Int) = if i % 4 == 0 && i > 0 then "nibble-end" else "bit"

    <.div(^.cls := "example-table",
      <.table(^.cls := styling.className,
        <.tbody(
          <.tr(
            for i <- columns yield <.th(^.cls := columnClass(i), 
              if powers then <.span("2", <("sup")(s"$i")) else <.span(s"${1 << i}")
            ),
            for _ <- Option.when(hex)(()) yield <.th(^.cls := "hex", "Hex"),
            <.th(^.cls := "decimal", "Decimal"),
            for t <- target yield <.th(^.cls := (if t == n then "target matched" else "target"), "Target")
          ),
          <.tr(
            for i <- columns yield
              val bit = if (n & (1 << i)) != 0 then "1" else "0"
              <.td(^.cls := columnClass(i), flip match {
                case Some(f) => <.button(^.attr("aria-label") := s"${1 << i}s: $bit", ^.onClick --> f(1 << i), bit)
                case None => <.span(bit)
              }),
            for _ <- Option.when(hex)(()) yield <.td(^.cls := "hex", hexString(n, bits)),
            <.td(^.cls := "decimal", s"$n"),
            for t <- target yield
              <.td(^.cls := (if t == n then "target matched" else "target"), if hex then hexString(t, bits) else s"$t")
          )
        )
      )
    )
  }
}

/** Counts up every half a second, while it is in the page */
class Clock(bits:Int)(show:Int => VHtmlContent) extends DHtmlComponent {
  private val count = stateVariable(0)
  private var timer:Option[Int] = None

  override def afterAttach():Unit =
    super.afterAttach()
    timer = Some(dom.window.setInterval(() => count.value = (count.value + 1) % (1 << bits), 500))

  override def beforeDetach():Unit =
    timer.foreach(dom.window.clearInterval(_))
    timer = None
    super.beforeDetach()

  override def render = <.div(show(count.value))
}

/** To complete it, flip the bits to make each of the target numbers */
class MatchTheNumbers(targets:Seq[Int], hex:Boolean = false)(onComplete: () => Unit) extends DHtmlComponent {
  private val guesses = stateVariable(targets.map(_ => 0))

  private def flip(row:Int, bit:Int):Unit =
    guesses.value = guesses.value.updated(row, guesses.value(row) ^ bit)
    if guesses.value == targets then onComplete()

  override def render = <.div(
    for ((target, guess), row) <- targets.zip(guesses.value).zipWithIndex yield
      Binary.table(guess, hex = hex, target = Some(target), flip = Some(bit => flip(row, bit)))
  )
}
