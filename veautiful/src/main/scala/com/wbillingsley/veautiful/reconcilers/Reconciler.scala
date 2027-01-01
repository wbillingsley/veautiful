package com.wbillingsley.veautiful.reconcilers

import com.wbillingsley.veautiful.{DiffNode, VNode, Blueprint, MakeItSo, Update}

/**
  * A reconciler is how children of a DiffNode are handled. It brings the node's children in line with a list of
  * targets: it decides the shape of the child list (which children are kept, created, moved, or removed), performs
  * those changes on the DOM, and decides which of the kept children are asked to update themselves.
  *
  * Various other front-end frameworks use different approaches.
  * For example, React "diffs" the effective DOM tree, comparing subtrees if "componentShouldUpdate".
  * d3.js looks for entering and exiting nodes, but does not necessarily change the order.
  *
  * By allowing different Reconcilers to be chosen at different points in the tree, we can enable different behaviours.
  *
  * Custom reconcilers can reuse the building blocks of [[DefaultReconciler]] (`diffs` and `processDiffs`) and
  * [[Reconciler.updateChild]].
  */
trait Reconciler {

  /**
    * Updates the node's children (and their DOM nodes) to match `to`.
    *
    * @return the new children
    */
  def updateChildren[N, C](node:DiffNode[N, C], to:collection.Seq[VNode[C] | Blueprint[VNode[C]]]):collection.Seq[VNode[C]]

  /** A reconciler that works like this one, but only updates children if `b` evaluates to true */
  def onlyIf(b: => Boolean):Reconciler = {
    val inner = this
    new Reconciler {
      override def updateChildren[N, C](node:DiffNode[N, C], to:collection.Seq[VNode[C] | Blueprint[VNode[C]]]) =
        if b then inner.updateChildren(node, to) else node.children
    }
  }

}

object Reconciler {

  /**
    * The default reconciler works similarly to an impure React component. Every kept child is asked to update,
    * even if its target is the same instance - as a component's state may have changed since it last rendered.
    */
  val default = new DefaultReconciler

  /**
    * Like the default reconciler, but a kept child whose target is the very same instance is left alone: it is
    * assumed to keep itself up to date (e.g. through its own dynamic values). Only makes a difference where targets
    * are reused instances, e.g. the static children of a dynamic element, or component instances passed in directly.
    */
  val isolated = new DefaultReconciler(skipIdentical = true)

  /** Only reconciles children if b evaluates to true. Rough equivalent of shouldComponentUpdate */
  def onlyIf(b: => Boolean):Reconciler = default.onlyIf(b)

  /**
    * Asks a kept child to update itself to match its target: `makeItSo(target)` if it can morph, otherwise
    * `update()` if it can update.
    */
  def updateChild[C](child:VNode[C], target:VNode[C] | Blueprint[VNode[C]]):Unit = child match {
    case uu: MakeItSo => uu.makeItSo(target)
    case u: Update => u.update()
    case _ => // nothing to do
  }

}
