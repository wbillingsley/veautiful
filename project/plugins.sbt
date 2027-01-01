// Scala.js
addSbtPlugin("org.scala-js" % "sbt-scalajs" % "1.23.0")

// For releasing to Maven Central (via the Sonatype Central Portal).
// Also brings in sbt-dynver (versions from git tags) and sbt-pgp (signing).
addSbtPlugin("com.github.sbt" % "sbt-ci-release" % "1.12.1")
