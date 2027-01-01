package com.wbillingsley.veautiful.html

import com.wbillingsley.veautiful.{DiffNode, Blueprint, DynamicSource, DynamicValue, VNode}
import org.scalajs.dom
import scalajs.js

sealed trait PredefinedDynamicModifier

object DynamicModifier {
  case class DynamicAttr[T](name:String, dynamicValue:DynamicValue[T]) extends PredefinedDynamicModifier
  case class DynamicProp[T <: js.Any](name:String, dynamicValue:DynamicValue[T]) extends PredefinedDynamicModifier
}

/**
  * An individual item that can be passed into the `apply` method of a DElement. e.g. in
  * 
  * <.button(^.onClick --> println("bang"), "Hello ", <.b("World"))
  */
type SingleDynamicModifier[-T <: dom.Element] = SingleElementChild[T] | PredefinedDynamicModifier | DynamicSource[ElementChild[T]]

/**
  * Things that can be arguments to the DElement's apply method. 
  * This allows Sequences, Options, etc of SingleChild to be included, simplifying the syntax
  */
type DynamicModifier[-T <: dom.Element] = SingleDynamicModifier[T] | Iterable[SingleDynamicModifier[T]] 


/**
 * A DynamicElement can take dynamic values in its modifiers.
 * 
 * When any of its dynamic values changes, it re-renders in the next animation frame, like a lightweight component:
 * its children are asked to update too. Its static children are built once (per blueprint) and reused rather 
 * than rebuilt.
 * 
 * Put everything that depends on a dynamic value inside the function that derives from it, e.g.
 * 
 * {{{
 * <.dynamic.div(
 *   for u <- loggedInUser.dynamic yield u match {
 *     case Some(user) => <.span(user.name)
 *     case None => <.a(^.href := "#/login", "Log in")
 *   }
 * )
 * }}}
 * 
 * If static children keep themselves up to date and you don't want them asked to update on every change, use
 * `^.reconciler := Reconciler.isolated`.
 */
class DynamicElement[+T <: dom.Element](bp0:DEBlueprint[T]) extends DiffNode[T, dom.Node] {
  
  val inner = DElement[T](bp0.name, None, bp0.ns)

  private var _blueprint:DEBlueprint[T] = bp0

  private var _dynamics:Seq[DynamicValue[_]] = Seq.empty

  def blueprint = _blueprint

  def name = _blueprint.name
  def ns = _blueprint.ns

  override def retention = blueprint.retention

  export inner.reconciler
  export inner.attachSelf
  export inner.detachSelf
  export inner.children
  export inner.create
  export inner.nodeOps
  export inner.domNode


  var lastAnimation:Double = Double.MinValue

  def animationUpdate(now:Double, dt:Double):Unit = 
    if isAttached then resync()

  val dynamicListener: DynamicSource.ClearListener = _ => 
    Animator.queue(animationCallback(_))

  def animationCallback(d:Double):Unit = {
    if d > lastAnimation then
      val dt = d - lastAnimation
      lastAnimation = d
      this.animationUpdate(d, dt)
  }

  /**
   * Creates a new DElement, applying all the modifiers with their current values, and returns a list of 
   * dynamic subscriptions it made along the way. The dynamic variables are bound so that if any value changes,
   * a sync request will be scheduled. Rather than subscribe directly to the dynamic variable, we create a child -
   * this is so that on detach (or the next resync) we can tear it down to ensure we've unsubscribed.
   */
  /** The blueprint's modifiers with static children already built, and the blueprint they were prepared for */
  private var _prepared:Option[(DEBlueprint[T], Seq[DynamicModifier[T]])] = None

  /**
   * The blueprint's modifiers, with static children (blueprints and strings) built into VNodes. This is done once
   * per blueprint, so that a resync reuses the same child instances rather than rebuilding them.
   */
  private def preparedModifiers:Seq[DynamicModifier[T]] = _prepared match {
    case Some((bp, mods)) if bp eq blueprint => mods
    case _ =>
      def prepare(m:Any):Any = m match {
        case _:DynamicSource[?] => m
        case _:PredefinedDynamicModifier => m
        case s:String => Text(s)
        case b:Blueprint[?] => b.build()
        case it:Iterable[?] => it.map(prepare).toSeq
        case _ => m
      }
      val mods = blueprint.modifiersFor(this).map(prepare(_).asInstanceOf[DynamicModifier[T]])
      _prepared = Some((blueprint, mods))
      mods
  }

  private def undynamic:(Seq[DynamicValue[?]], DElement[T]) =  {
    val dynamics = Seq.newBuilder[DynamicValue[?]]
    val el = DElement[T](blueprint.name, ns=blueprint.ns)

    def subscribeDerived[V](source:DynamicSource[V]):V = {
      val derived = source.map(identity)
      dynamics += derived
      derived.subscribe(dynamicListener)
    }

    def proc(m:DynamicModifier[T]):Unit = m match {
      case v:DynamicSource[ElementChild[T]] @unchecked => 
        el(subscribeDerived(v))

      case p:DynamicModifier.DynamicProp[? <: js.Any] @unchecked => 
        // Props keep their JavaScript type (e.g. booleans for `checked`), so we don't stringify them
        val v:js.Any = subscribeDerived(p.dynamicValue)
        el(PredefinedElementChild.PropVal(p.name, v))
        
      case a:DynamicModifier.DynamicAttr[?] => 
        el(PredefinedElementChild.AttrVal(a.name, subscribeDerived(a.dynamicValue).toString))

      case it:Iterable[SingleDynamicModifier[T]] @unchecked => 
        it.foreach(proc)
      
      case ec:ElementChild[T] @unchecked => 
        el(ec)
    }

    preparedModifiers.foreach(proc)
    (dynamics.result(), el)
  }

  override def beforeAttach(): Unit = {
    resync()
    super.beforeAttach() // so that our children (which resync may have just set) get beforeAttach too
  }

  override def afterDetach(): Unit = {
    // tearDown rather than clear: we want to unsubscribe, not notify anyone (which would schedule a pointless resync)
    for d <- _dynamics do d.tearDown()
    _dynamics = Seq.empty
    super.afterDetach()
  }

  /**
   * Rebuilds the target DElement from the blueprint, using the current values of any dynamic modifiers,
   * and reconciles the inner DElement to it. Subscriptions from the previous resync are torn down first.
   * 
   * Note: this rebuilds the whole element on any change. Finer-grained updates (e.g. only touching a changed
   * attribute) are a possible future optimisation.
   */
  def resync():Unit = {
    // Subscribe afresh before tearing down the old subscriptions, so that upstream values that are still in use
    // don't momentarily lose all their listeners (which would clear them and force a recompute)
    val old = _dynamics
    val (dynamics, dElement) = undynamic
    _dynamics = dynamics
    for o <- old do o.tearDown()
    inner.makeItSo(dElement)
  }


  override def makeItSo = {
    case de:DynamicElement[T] @unchecked if de.name == name && de.ns == ns =>
      _blueprint = de.blueprint
      if isAttached then resync()

  }
  
}


class DEBlueprint[+T <: dom.Element](val name:String, val ns:String=NS, modifiers:Seq[DynamicModifier[T]] = Seq.empty) extends Blueprint[DynamicElement[T]](classOf[DynamicElement[T]]) {

  def apply(modifiers:DynamicModifier[T]*):DEBlueprint[T] = DEBlueprint[T](name, ns, this.modifiers ++ modifiers)

  def modifiersFor[TT <: dom.Element](de:DynamicElement[TT]) = 
    if name == de.name && ns == de.ns then modifiers.asInstanceOf[Seq[DynamicModifier[TT]]]
    else Seq.empty // TODO: throw an error here.

  /** The modifiers, untyped (as T is covariant), for StaticRender */
  private[html] def modifiersForAny:Seq[Any] = modifiers

  def build() = DynamicElement(this)

  /** Whether this blueprint includes any DynamicSource[ElementChild[T]] modifiers, including within Iterables */
  def containsDynamicChildren:Boolean = {
    def isDynamic(m:Any):Boolean = m match {
      case _:DynamicSource[_] => true
      case it:Iterable[_] => it.exists(isDynamic)
      case _ => false
    }
    modifiers.exists(isDynamic)
  }

}

class DEBlueprintBuilder[Base <: dom.Element](ns:String) extends DSLFactory[DEBlueprint, Base] {
  def applyT[T <: Base](name:String):DEBlueprint[T] = DEBlueprint[T](name, ns, Seq.empty)
}