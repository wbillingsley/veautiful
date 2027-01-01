package docs
package examples
package games

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, Styling}

import scala.util.Random

object CardsOfDoom {
  val styling = Styling("").modifiedBy(
    " .cards" -> "display: flex; flex-wrap: wrap; gap: 0.5em; min-height: 11em; align-content: flex-start; margin: 1em 0;",
    " .card-of-doom" ->
      """width: 3.4em; height: 4.8em; padding: 0.4em 0.6em; border-radius: 5px; color: white; font-weight: bold;
        |background: #0d2d48; box-shadow: 4px 3px 4px #4e4d4d;""".stripMargin,
    " .card-of-doom.face" -> "background: #99461b;",
    " .card-of-doom.doom" -> "background: #64000c;"
  ).register()
}

/** Players take 1, 2, or 3 cards. Whoever takes the last card loses. To complete it, beat the computer, which goes first. */
class CardsOfDoom(start:Int)(onComplete: () => Unit) extends DHtmlComponent {

  case class Game(remaining:Int, computersTurn:Boolean) {
    /** The computer tries to leave one more than a multiple of four. If it can't, it takes a few at random. */
    val computerTakes:Int = (remaining - 1) % 4 match {
      case n if n > 0 => n
      case _ => 1 + Random.nextInt(Math.max(1, Math.min(3, remaining)))
    }

    def take(n:Int) = Game(remaining - n, !computersTurn)
  }

  private val game = stateVariable(Game(start, computersTurn = true))

  private def take(n:Int):Unit =
    game.value = game.value.take(n)
    // If it's now the player's turn, the computer took the last card
    if game.value.remaining == 0 && !game.value.computersTurn then onComplete()

  private def cards(n:Int) = if n == 1 then "1 card" else s"$n cards"

  private def card(i:Int) = i match {
    case 0 => <.div(^.cls := "card-of-doom doom", "A")
    case 10 => <.div(^.cls := "card-of-doom face", "J")
    case 11 => <.div(^.cls := "card-of-doom face", "Q")
    case 12 => <.div(^.cls := "card-of-doom face", "K")
    case _ => <.div(^.cls := "card-of-doom", s"${i + 1}")
  }

  override def render =
    val g = game.value
    val (message, buttons) = g match {
      case Game(0, true) =>
        ("Oh no! You took the Card of Doom. The computer wins.", Seq("Play again" -> (() => reset())))
      case Game(0, false) =>
        ("The computer took the Card of Doom. You win!", Seq("Play again" -> (() => reset())))
      case Game(_, true) =>
        (s"It's the computer's turn. It will take ${cards(g.computerTakes)}.", Seq("OK" -> (() => take(g.computerTakes))))
      case Game(n, false) =>
        ("It's your turn. How many cards will you take?", for i <- 1 to Math.min(3, n) yield s"Take $i" -> (() => take(i)))
    }

    <.div(^.cls := CardsOfDoom.styling.className,
      <.p(if g.remaining == 1 then "There is 1 card remaining." else s"There are ${g.remaining} cards remaining."),
      <.div(^.cls := "cards", for i <- 0 until g.remaining yield card(i)),
      <.p(message),
      <.div(^.cls := "controls", for (label, action) <- buttons yield <.button(^.onClick --> action(), label))
    )

  private def reset():Unit = game.value = Game(start, computersTurn = true)
}
