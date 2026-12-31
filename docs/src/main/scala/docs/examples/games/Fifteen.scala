package docs
package examples
package games

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, Styling}

object Fifteen {
  /** A magic square: every row, column, and diagonal adds up to 15 */
  val square = Seq(8, 1, 6, 3, 5, 7, 4, 9, 2)

  val styling = Styling("").modifiedBy(
    " .tiles" -> "display: flex; flex-wrap: wrap; gap: 0.5em; margin: 1em 0;",
    " .tiles.square" -> "display: grid; grid-template-columns: repeat(3, 3.2em);",
    " .tiles button" ->
      """width: 3.2em; height: 3.2em; border: 2px solid #b0b8c4; border-radius: 10px; background: white; color: #333;
        |font: inherit; font-weight: bold; cursor: pointer;""".stripMargin,
    " .tiles button:disabled" -> "cursor: default;",
    " .tiles .blue" -> "background: lightskyblue; border-color: #3a8fd0; color: #0b3d66;",
    " .tiles .pink" -> "background: pink; border-color: #d0607a; color: #6b1028;"
  ).register()
}

/** Players take turns to take a number. The first to have three that add up to 15 wins. To complete it, finish a game. */
class Fifteen()(onComplete: () => Unit) extends DHtmlComponent {
  import Fifteen.*

  enum Player(val name:String, val cssClass:String):
    case Blue extends Player("Blue", "blue")
    case Pink extends Player("Pink", "pink")

  case class Game(taken:Map[Int, Player] = Map.empty) {
    def toPlay = if taken.size % 2 == 0 then Player.Blue else Player.Pink

    val winner:Option[Player] = Player.values.find { p =>
      taken.collect { case (n, `p`) => n }.toSeq.combinations(3).exists(_.sum == 15)
    }

    def isOver = winner.nonEmpty || taken.size == 9
  }

  private val game = stateVariable(Game())
  private val asSquare = stateVariable(false)

  private def take(n:Int):Unit =
    game.value = Game(game.value.taken + (n -> game.value.toPlay))
    if game.value.isOver then onComplete()

  private def tile(n:Int) =
    val player = game.value.taken.get(n)
    <.button(^.cls := player.map(_.cssClass).getOrElse(""), ^.prop.disabled := (player.nonEmpty || game.value.isOver),
      ^.onClick --> take(n), s"$n"
    )

  override def render = <.div(^.cls := styling.className,
    <.p(game.value.winner match {
      case Some(p) => s"${p.name} has three numbers that add up to 15, and wins!"
      case None if game.value.isOver => "It's a draw!"
      case None => s"${game.value.toPlay.name}, take a number."
    }),
    <.div(^.cls := (if asSquare.value then "tiles square" else "tiles"), for n <- (if asSquare.value then square else 1 to 9) yield tile(n)),
    <.div(^.cls := "controls",
      <.button(^.onClick --> { game.value = Game() }, "New game"),
      <.button(^.onClick --> { asSquare.value = !asSquare.value }, if asSquare.value then "Put them in a line" else "Put them in a square")
    )
  )
}
