package docs
package examples
package circuits

import com.wbillingsley.veautiful.html.{<, DHtmlComponent}
import com.wbillingsley.wren.*

/** Two resistors in series. To complete it, make the voltage across the second one match the target. */
class VoltageDivider(target:Double)(onComplete: () => Unit) extends DHtmlComponent {

  private val supply = VoltageSource((30, 170), Orientation.North, initial = Some(5))
  private val r1 = Resistor((190, 110), Orientation.South, r = Some(5000))
  private val r2 = Resistor((190, 230), Orientation.South, r = Some(5000))

  // The sliders start in the middle, at 5kΩ
  private def slider(r:Resistor, pos:(Int, Int)) =
    ValueSlider(r.resistance, pos, min = "100", max = "9900", step = "100", onUpdate = () => recalculate())

  private val circuit = Circuit(Seq(
    supply, r1, r2,
    Wire(supply.t2, r1.t1, 30 -> 50, 190 -> 50),
    Wire(r1.t2, r2.t1),
    Wire(r2.t2, supply.t1, 190 -> 290, 30 -> 290),
    ValueLabel("V" -> "cc", supply.voltage, (55, 175)),
    ValueLabel("I" -> "1", r1.t1.current, (70, 25), symbol = Seq(ValueLabel.currentArrow((70, 40), Orientation.East))),
    ValueLabel("R" -> "1", r1.resistance, (210, 100)),
    slider(r1, (210, 110)),
    ValueLabel("R" -> "2", r2.resistance, (210, 220)),
    slider(r2, (210, 230)),
    ValueLabel("V" -> "1", r1.voltage, (170, 115), "right"),
    ValueLabel("V" -> "2", r2.voltage, (170, 235), "right")
  ), 345, 310)

  private val propagator = ConstraintPropagator(circuit.components.flatMap(_.constraints) ++ Seq(
    EqualityConstraint("Kirchhoff's Current Law", Seq(r1.t1.current, r2.t1.current)),
    EquationConstraint("Resistors in series", Seq(
      r1.t1.current -> (() =>
        for (v, _) <- supply.voltage.value; (a, _) <- r1.resistance.value; (b, _) <- r2.resistance.value yield v / (a + b)
      )
    ))
  ))

  private def recalculate():Unit =
    propagator.clearCalculations()
    propagator.resolve()
    circuit.rerender()
    if r2.voltage.value.exists((v, _) => Math.abs(v - target) < 0.005) then onComplete()

  propagator.resolve()

  override def render = <.div(circuit)
}
