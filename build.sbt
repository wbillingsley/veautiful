import scala.sys.process.*

// The release stream we're working towards. Releases themselves are versioned by git tag (e.g. v0.4.0) via
// sbt-dynver; untagged commits on master are published as this version with a -SNAPSHOT suffix.
val versionStr = "0.4.0"

// Scala 3.9 is the current Long Term Support release line
val scalaVersionStr = "3.9.0"

inThisBuild(List(
  organization := "com.wbillingsley",
  homepage := Some(url("https://www.wbillingsley.com/veautiful")),
  licenses := List(License.MIT),
  developers := List(
    Developer(
      "wbillingsley",
      "William Billingsley",
      "wbillingsley@cantab.net",
      url("https://www.wbillingsley.com")
    )
  )
))

// sbt-dynver would make untagged builds e.g. 0.3.0+4-ebbe4bc-SNAPSHOT (a fresh version per commit).
// Instead, publish snapshots of the stream we're working on as a single, regularly updated 0.4.0-SNAPSHOT.
// Tagged builds keep the version from the tag.
ThisBuild / version := {
  val dynamic = (ThisBuild / version).value
  if dynamic.endsWith("-SNAPSHOT") then s"$versionStr-SNAPSHOT" else dynamic
}

lazy val commonSettings = Seq(
  scalaVersion := scalaVersionStr,

  libraryDependencies ++= Seq(
    "org.scala-js" %% "scalajs-dom" % "2.8.1",
    "org.scalameta" %% "munit" % "1.3.6" % Test
  ),

  testFrameworks += new TestFramework("munit.Framework"),

  Test / scalaJSLinkerConfig ~= { _.withModuleKind(ModuleKind.CommonJSModule) }
)

lazy val veautiful = project.in(file("veautiful"))
  .enablePlugins(ScalaJSPlugin)
  .settings(commonSettings*)
  .settings(
    name := "veautiful",
    scalaJSUseMainModuleInitializer := false,
  )

lazy val templates = project.in(file("templates"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(veautiful)
  .settings(commonSettings*)
  .settings(
    name := "veautiful-templates",
  )

lazy val scatter = project.in(file("scatter"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(veautiful)
  .settings(commonSettings*)
  .settings(
    name := "scatter",
  )

/**
  * Circuit constraint propagator - based on the intelligent book one.
  * "This little structure (excellent *Sir Kit*)
  *  Holds forth to us that you bestow'd more wit
  *  In building it than on all Paul's beside" - from a broadsheet on Sir Christopher Wren and his "Happy invention of
  *  a pulpit on wheels"
  */
lazy val wren = project.in(file("wren"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(veautiful)
  .settings(commonSettings*)
  .settings(
    name := "wren",

    // Don't publish to Maven Central yet, as much of this is in Circuits Up instead at the moment
    publish / skip := true,
  )

/**
  * Doctacular is a set of routes and templates to make it easy to set up documentation sites
  */
lazy val doctacular = project.in(file("doctacular"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(veautiful, templates)
  .settings(commonSettings*)
  .settings(
    name := "doctacular",
  )


val deployFast = taskKey[Unit]("Bundles the fastLinkJS output with webpack into docs/packed/packed.js")
val deployFull = taskKey[Unit]("Bundles the fullLinkJS output with webpack into docs/packed/packed.js")

lazy val docs = project.in(file("docs"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(veautiful, templates, scatter, wren, doctacular)
  .settings(commonSettings*)
  .settings(
    name := "veautiful-docs",

    // Don't publish the documentation site to Maven Central
    publish / skip := true,
    
    scalaJSUseMainModuleInitializer := true,

    scalaJSLinkerConfig ~= { _.withModuleKind(ModuleKind.CommonJSModule) }, // At the moment in Scala.js, ESModule would cause Closure minimisation to get turned off.

    scalacOptions ++= Seq("-unchecked", "-deprecation"),

    // These run webpack each time, so they mustn't be cached (sbt 2 caches tasks by default).
    // The linker output lives under the unified target/out/... tree in sbt 2, so ask sbt where it is.
    deployFast := Def.uncached {
      val _ = (Compile / fastLinkJS).value
      runWebpack((Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value / "main.js", "development")
    },

    deployFull := Def.uncached {
      val _ = (Compile / fullLinkJS).value
      runWebpack((Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value / "main.js", "production")
    }
  )

/** Bundles the linked Scala.js output with webpack, from the docs directory */
def runWebpack(entry: File, mode: String): Unit = {
  val exit = Process(
    Seq("npx", "webpack", "--config", "webpack.config.js", "--env", s"entry=${entry.getAbsolutePath}", "--env", s"mode=$mode"),
    Some(new java.io.File("docs"))
  ).!
  if exit != 0 then throw new MessageOnlyException(s"webpack failed with exit code $exit")
}

// The root/aggregate project. (In sbt 2, settings written bare in build.sbt apply to *every* subproject,
// so "don't publish" has to be set here rather than at the top level.)
lazy val root = project.in(file("."))
  .aggregate(veautiful, templates, scatter, wren, doctacular, docs)
  .settings(
    name := "veautiful-root",
    publish / skip := true,
  )

//Uncomment this block to stop sbt loading but print out the dynamically generated version
//Global / onLoad := (Global / onLoad).value.andThen { s =>
//  dynverAssertTagVersion.value
//  s
//}

