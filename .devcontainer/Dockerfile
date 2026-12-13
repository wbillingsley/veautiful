# The official openjdk images are deprecated; Eclipse Temurin is the maintained replacement.
# Java 17 is kept because the build pins sbt 1.8.0 / Scala 3.1.2, which predate JDK 21 support.
FROM eclipse-temurin:17-jdk-jammy

ARG NODE_MAJOR=24

# Install some basic development utilities, plus Node.js (current LTS) from NodeSource
RUN apt-get update && apt-get install -y --no-install-recommends \
  ca-certificates \
  curl \
  git \
  python3 \
  zip \
  && curl -fsSL https://deb.nodesource.com/setup_${NODE_MAJOR}.x | bash - \
  && apt-get install -y --no-install-recommends nodejs \
  && npm install -g yarn http-server \
  && rm -rf /var/lib/apt/lists/*

# Use the Java-based Coursier launcher: it works on any architecture (amd64 and arm64),
# whereas the Graal native launchers are per-platform and don't like musl-based images.
RUN curl -fLo /usr/local/bin/cs https://github.com/coursier/launchers/raw/master/coursier && \
    chmod +x /usr/local/bin/cs

# Put Coursier-installed artifacts on the path
ENV PATH="$PATH:/root/.local/share/coursier/bin"

# Get sbt (the launcher; the sbt version itself comes from project/build.properties)
RUN cs install sbt

# Precache sbt version as part of the image.
# Commented out because multi-arch buildx takes too long doing this.
#
#ARG SBT_VERSION=1.8.0
#ARG SCALA_VERSION=3.1.2
#ARG SCALAJS_VERSION=1.10.0
#RUN mkdir -p /sbtprecacheproj/project && \
#  cd /sbtprecacheproj && \
#  echo sbt.version=${SBT_VERSION} > project/build.properties && \
#  echo 'addSbtPlugin("org.scala-js" % "sbt-scalajs" % "'${SCALAJS_VERSION}'")' > project/plugins.sbt && \
#  echo '@main def hello = println("hello")' > main.scala && \
#  echo 'enablePlugins(ScalaJSPlugin); scalaVersion := "'${SCALA_VERSION}'"' > build.sbt && \
#  sbt fastLinkJS && cd / && rm -r -f /sbtprecacheproj

CMD ["bash"]
