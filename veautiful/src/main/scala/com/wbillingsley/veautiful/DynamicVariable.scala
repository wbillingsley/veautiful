package com.wbillingsley.veautiful

import scala.collection.mutable

object DynamicSource {
  type ClearListener = Unit => Unit
}

/**
 * A DynamicSource can be subscribed to in a particularly transient way.
 * 
 * You provide a listener to the DynamicSource and it gives you the value.
 * When the value changes, it will notify and unsubscribe you. Re-subscribe
 * to get the new value.
 * 
 * The observation here is that a lazy calculation only has a dependency on
 * upstream values when it *has* a derived value. In any period where it is
 * uncalculated, it does not need to listen to them. This also helps with
 * memory management as any dangling dependent values that have gone out of
 * scope are likely to become eligible for garbage collection the next time
 * the value changes.
 * 
 * Dependent values can unsubscribe early instead if they wish.
 */
trait DynamicSource[+T] {

  def ready:Boolean 
  
  def subscribe(l:DynamicSource.ClearListener):T

  def unsubscribe(l:DynamicSource.ClearListener):Unit

  def map[B](t: T => B): DynamicValue[B]

}

trait ValueMethod[+T] {
  def value:T
}

/**
  * Something that can receive a value
  */
trait Receiver[T] {
  def receive(v:T):Unit
}

/**
  * A trait for state variables within components.
  */
trait StateVariable[T] extends Receiver[T] {
  def value:T
  def value_=(v:T):Unit

  def receive(v:T) = value_=(v)
}


/**
  * Represents a synchronous changeable value.
  * 
  * These are designed to be lazy and only to register a listener with their 'parent' when they have
  * a value. In a UI context, this means we can set it up so that that when a value changes, all its 
  * dependents will clear and only refill if they are in the page (their rerendering triggers a request
  * for a new value). This helps to minimise complexity around listeners and garbage collection.
  * 
  * Based on `Latch[T]` from `com.wbillingsley.handy`, but synchronous (no special support for Future)
  *
  * Note on `synchronized`: in Scala.js this is a no-op, as JavaScript is single-threaded. The calls are kept
  * deliberately: DynamicValue does not depend on the DOM, and the intention is that this part of the
  * infrastructure could also be used (e.g. for testing) on the JVM, where they would matter.
  *
  * @param op
  * @param parents
  */
class DynamicValue[T](op: => T, parents:Seq[DynamicSource[_]] = Seq.empty)(using onClear: DynamicSource.ClearListener = _ => {}) extends DynamicSource[T] {

  private val listeners: mutable.Set[DynamicSource.ClearListener] = mutable.Set.empty

  /**
    * A listener that detects whether the "parent" Latch has cleared (or changed), and clears this one.
    * This should be registered while this Latch has a Future value, but not when it is clear.
    */
  private val parentListener: DynamicSource.ClearListener = {
    _ => clear()
  }

  /**
    * The cached (clearable) future value
    */
  private var cached: Option[T] = None

  /**
    * Sources this value depends on that were only discovered while computing it (e.g. the inner value
    * of a flatMap). Like `parents`, these are subscribed to only while this value is filled.
    */
  private var dynamicParents: Seq[DynamicSource[_]] = Seq.empty

  /**
    * Subscribes this value to a source discovered during computation, so that if the source changes,
    * this value clears. Returns the source's current value.
    */
  protected def dependOn[B](source: DynamicSource[B]): B = synchronized {
    dynamicParents = dynamicParents :+ source
    source.subscribe(parentListener)
  }

  private def unsubscribeFromParents(): Unit = {
    parents.foreach(_.unsubscribe(parentListener))
    val dp = dynamicParents
    dynamicParents = Seq.empty
    dp.foreach(_.unsubscribe(parentListener))
  }

  /** Computes the value. Subclasses that need to discover dependencies during computation can override this. */
  protected def compute(): T = op

  private def addListener(l: DynamicSource.ClearListener) = synchronized {
    listeners.add(l)
  }

  private def removeListener(l: DynamicSource.ClearListener) = synchronized {
    listeners.remove(l)
  }

  /**
    * Can be called to manually clear the Latch.
    * This should propagate up any dependency chain until it reaches a point
    * where it is not the only dependent DynamicVariable.
    */
  def clear():Unit = synchronized {
    cached = None
    notifyClear()    
  }

  /**
    * Forcibly de-registers everything
    */
  def tearDown() = {
    unsubscribeFromParents()
    listeners.clear()
  }

  protected def notifyClear() = {
    unsubscribeFromParents()
    val notify = listeners.toSet
    listeners.clear()
    notify.foreach {
      _ (None)
    }
  }

  def ready:Boolean = cached.nonEmpty

  /**
    * Can be called to manually fill the Latch with a value.
    * In this case it will not register a listener with any parent (but beware that one might already be in place)
    */
  protected def fill(v: T):T = synchronized {
    if ready then 
      cached = Some(v)
      notifyClear()
    else 
      cached = Some(v)

    v
  }

  /**
    * Called to get a Future value from the latch, which might already have been completed.
    * This is usually what triggers the computation.
    */
  protected def value: T = {
    cached match {
      case Some(x) => x
      case _ => 
        for p <- parents do p.subscribe(parentListener)
        fill(compute())
    }
  }

  override def subscribe(l:DynamicSource.ClearListener):T = synchronized {
    addListener(l)
    value
  }

  override def unsubscribe(l: DynamicSource.ClearListener): Unit = synchronized {
    removeListener(l)
    if listeners.isEmpty then clear()
  }

  /**
    * Produces a dependent Latch, that uses "lazy observation" to keep itself up-to-date with this latch.
    */
  def map[B](t: T => B): DynamicValue[B] = {
    new DynamicValue(t(value), Seq(this))
  }

  /**
    * Produces a dependent value that uses "lazy observation" to keep itself up-to-date with both this value
    * and the inner value produced by `t`. If either changes, the result clears.
    */
  def flatMap[B](t: T => DynamicValue[B]): DynamicValue[B] = {
    val outer = this
    new DynamicValue[B](throw IllegalStateException("unused"), Seq(outer)) {
      override protected def compute(): B = dependOn(t(outer.value))
    }
  }

  /** The value as it happens to be right now */
  def immediateValue = value

}

/** 
 * A PushVariable is a variable we can push variables into; as opposed to DynamicValues, which
 * pull values.
 */
class PushVariable[T](initial:T)(onUpdate: T => Unit = (x:T) => ()) extends StateVariable[T] {
  var _value:T = initial

  def value = _value

  val dynamic = DynamicValue[T](value)

  /**
    * Sets the value. If the new value is equal (==) to the current one, nothing happens: onUpdate is not
    * called and dependents are not cleared. If you mutate a value in place, call `refresh()` to notify.
    */
  def value_=(v:T):Unit = {
    if v != _value then
      _value = v
      refresh()
  }

  /** Notifies onUpdate and dependents that the value has changed, e.g. after an in-place mutation. */
  def refresh():Unit = {
    onUpdate(_value)
    dynamic.clear()
  }

  /** As it's very easy to forget to put `.value` in a string interpolation, we toString the value */
  override def toString = value.toString
}