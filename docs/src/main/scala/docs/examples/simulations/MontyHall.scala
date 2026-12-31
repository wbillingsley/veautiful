package docs
package examples
package simulations

import com.wbillingsley.veautiful.html.{<, ^, DHtmlComponent, Styling}

import scala.util.Random

object MontyHall {
  val styling = Styling("").modifiedBy(
    " .doors" -> "display: flex; gap: 0.6em;",
    " .doors button" -> "flex: 0 1 8em; padding: 0.8em 0; border: 1px solid #aaa; border-radius: 6px; background: white; color: inherit; font: inherit; cursor: pointer;",
    " .doors button:disabled" -> "cursor: default;",
    " .doors .picked" -> "border-color: #004479; background: aliceblue;",
    " .doors .picture" -> "font-size: 250%;",
    " .message" -> "min-height: 7em; margin-top: 1em;",
    " table" -> "border-collapse: collapse;",
    " :is(td, th)" -> "border: 1px solid #ccc; padding: 0.3em 1em; text-align: left;"
  ).register()
}

/** The Monty Hall problem. To complete it, play a few games each way. */
class MontyHall(gamesEachWay:Int)(onComplete: () => Unit) extends DHtmlComponent {

  case class Result(switched:Boolean, won:Boolean)

  /** The player picks a door, the host opens another (never the car), and then the player decides whether to switch */
  enum Game:
    case Start
    case Opened(picked:Int, opened:Int, car:Int)
    case Finished(picked:Int, car:Int, result:Result)

  private val game = stateVariable[Game](Game.Start)
  private val results = stateVariable(Seq.empty[Result])

  private def pick(door:Int):Unit =
    val car = Random.nextInt(3)
    val opened = Random.shuffle((0 until 3).filter(d => d != door && d != car)).head
    game.value = Game.Opened(door, opened, car)

  private def decide(g:Game.Opened, switched:Boolean):Unit =
    val finalDoor = if switched then 3 - g.picked - g.opened else g.picked
    val result = Result(switched, finalDoor == g.car)
    game.value = Game.Finished(finalDoor, g.car, result)
    results.value = results.value :+ result
    if Seq(true, false).forall(s => results.value.count(_.switched == s) >= gamesEachWay) then onComplete()

  private def door(i:Int) =
    val (picked, picture) = game.value match {
      case Game.Start => (false, "🚪")
      case Game.Opened(p, opened, _) => (i == p, if i == opened then "🐐" else "🚪")
      case Game.Finished(p, car, _) => (i == p, if i == car then "🚗" else "🐐")
    }
    <.button(^.cls := (if picked then "picked" else ""), ^.prop.disabled := (game.value != Game.Start), ^.onClick --> pick(i),
      <.div(^.cls := "picture", picture), s"Door ${i + 1}"
    )

  private def row(label:String, switched:Boolean) =
    val played = results.value.filter(_.switched == switched)
    <.tr(<.td(label), <.td(s"${played.size}"), <.td(s"${played.count(_.won)}"))

  override def render = <.div(^.cls := MontyHall.styling.className,
    <.div(^.cls := "doors", for i <- 0 until 3 yield door(i)),
    <.div(^.cls := "message",
      game.value match {
        case Game.Start => <.p("Pick a door. There is a car behind one of them.")
        case g:Game.Opened => <.div(
          <.p(s"The host opens door ${g.opened + 1}. It's a goat!"),
          <.div(^.cls := "controls",
            <.button(^.onClick --> decide(g, false), "Stay"),
            <.button(^.onClick --> decide(g, true), "Switch")
          )
        )
        case Game.Finished(_, _, result) => <.div(
          <.p(s"You ${if result.switched then "switched" else "stayed"}, and ${if result.won then "won the car!" else "got a goat."}"),
          <.div(^.cls := "controls", <.button(^.onClick --> { game.value = Game.Start }, "Play again"))
        )
      }
    ),
    <.table(
      <.thead(<.tr(<.th("You"), <.th("Games"), <.th("Cars"))),
      <.tbody(row("Stayed", false), row("Switched", true))
    )
  )
}
