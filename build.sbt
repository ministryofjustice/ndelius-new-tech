import com.typesafe.config.ConfigFactory
import com.typesafe.sbt.jse.SbtJsEngine.autoImport.JsEngineKeys.*
import com.typesafe.sbt.jse.SbtJsTask.executeJs
import com.typesafe.sbt.web.incremental
import com.typesafe.sbt.web.incremental.{OpInputHash, OpInputHasher, OpResult, OpSuccess}
import uk.gov.hmrc.SbtSassCompiler.autoImport.compileSass

import scala.concurrent.duration.*

val conf = ConfigFactory.parseFile(new File("conf/application.conf"))

name := "ndelius2"

organization := "uk.gov.justice.digital"

version := sys.env.getOrElse("APP_VERSION", conf.getString("app.version") + "SNAPSHOT")

lazy val root = (project in file(".")).enablePlugins(PlayJava, SbtWeb, SbtJsEngine).configs( IntegrationTest )

JsEngineKeys.engineType := JsEngineKeys.EngineType.Node
npmSubcommand := NpmSubcommand.Ci
// Both asset scopes install into the same node_modules directory.
TestAssets / npmNodeModules := (Assets / npmNodeModules).value

resolvers ++= Seq("Spring Release Repository" at "https://repo.spring.io/plugins-release")

javacOptions += "-proc:full"

scalaVersion := "2.13.18"
pipelineStages := Seq(digest)
libraryDependencies ++= Seq(
  guice,
  filters,
  javaWs,
  "org.webjars" %% "webjars-play" % "2.9.1",
  "org.webjars.bower" % "chartjs" % "2.6.0",
  "org.webjars" % "underscorejs" % "1.13.0-2",
  "org.webjars" % "jquery" % "3.7.1",
  "org.webjars" % "jquery-ui" % "1.14.2",
  "org.mongodb" % "mongodb-driver-rx" % "1.5.0",
  "commons-io" % "commons-io" % "2.21.0",
  "org.apache.logging.log4j" % "log4j-to-slf4j" % "2.25.3",
  "com.github.ua-parser" % "uap-java" % "1.6.1",
  "org.languagetool" % "language-en" % "6.7",
  "com.fasterxml.jackson.module" %% "jackson-module-scala" % "2.21.1",

  "org.projectlombok" % "lombok" % "1.18.44" % "provided",

  "org.assertj" % "assertj-core" % "3.27.7" % "test",
  "org.mockito" %% "mockito-scala" % "1.17.7" % "test",
  "org.wiremock" % "wiremock" % "3.13.2" % "test",
  "org.seleniumhq.selenium" % "selenium-chrome-driver" % "4.33.0" % "test",
  "io.github.bonigarcia" % "webdrivermanager" % "6.3.3",
  "io.cucumber" % "cucumber-guice" % "7.34.3" % "test",
  "io.cucumber" % "cucumber-java" % "7.34.3" % "test",
  "io.cucumber" % "cucumber-junit" % "7.34.3" % "test"
)

dependencyOverrides ++= Seq(
  "com.fasterxml.jackson.core" % "jackson-core" % "2.21.1",
  "com.fasterxml.jackson.core" % "jackson-databind" % "2.21.1",
  "com.fasterxml.jackson.core" % "jackson-annotations" % "2.21",
  "com.fasterxml.jackson.datatype" % "jackson-datatype-jdk8" % "2.21.1",
  "com.fasterxml.jackson.datatype" % "jackson-datatype-jsr310" % "2.21.1",
  "com.fasterxml.jackson.dataformat" % "jackson-dataformat-cbor" % "2.21.1",
  "com.fasterxml.jackson.module" % "jackson-module-parameter-names" % "2.21.1",
  "com.fasterxml.jackson.module" %% "jackson-module-scala" % "2.21.1",
)

excludeDependencies ++= Seq(
  ExclusionRule("commons-logging", "commons-logging")
)

assembly / mainClass := Some("play.core.server.ProdServerStart")
assembly / fullClasspath += Attributed.blank(PlayKeys.playPackageAssets.value)

assembly / assemblyMergeStrategy := {
//  case playWs if playWs.contains("play/api/libs/ws/package") || playWs.endsWith("reference-overrides.conf") => MergeStrategy.last
  case path if path.contains("reference-overrides.conf") => MergeStrategy.concat
  case path if path.contains("module-info.class") => MergeStrategy.concat
  case path if path.contains("jna") => MergeStrategy.first
  case path if path.contains("minlog") => MergeStrategy.first
  case path if path.contains("xml") => MergeStrategy.first
  case path if path.contains("javax") => MergeStrategy.first
  case path if path.contains("jakarta") => MergeStrategy.first
  case path if path.contains("istack") => MergeStrategy.first
  case path if path.contains("protobuf") => MergeStrategy.first
  case path if path.contains("mailcap.default") => MergeStrategy.first
  case path if path.contains("io.netty.versions.properties") => MergeStrategy.first
  case path if path.contains("mimetypes.default") => MergeStrategy.first
  case other => (assembly / assemblyMergeStrategy).value(other)
}

assembly / assemblyJarName := "ndelius2-" + version.value + ".jar"

val browserifyTask = taskKey[Seq[File]]("Run browserify")
val browserifyOutputDir = settingKey[File]("Browserify output directory")
browserifyOutputDir := target.value / "web" / "browserify"

browserifyTask := {
  val sourceDir = (Assets / sourceDirectory).value / "javascripts"

  implicit val fileHasherIncludingOptions: OpInputHasher[File] =
    OpInputHasher[File](f => OpInputHash.hashString(f.getCanonicalPath))
  val sources = (sourceDir ** ((Assets / browserifyTask / includeFilter).value -- DirectoryFilter)).get
  val outputFile = browserifyOutputDir.value / "reports.js"

  val results = incremental.syncIncremental((Assets / streams).value.cacheDirectory / "run", sources) {
    modifiedSources: Seq[File] =>
      if (modifiedSources.nonEmpty) {
        ( Assets / npmNodeModules ).value
        val inputFile = baseDirectory.value / "app/assets/javascripts/app.js"
        val modules =  (baseDirectory.value / "node_modules").getAbsolutePath
        browserifyOutputDir.value.mkdirs
        executeJs(state.value,
          engineType.value,
          None,
          Seq(modules),
          baseDirectory.value / "browserify.js",
          Seq(inputFile.getPath, outputFile.getPath),
          60.seconds)
        ()
      }

      val opResults: Map[File, OpResult] =
        modifiedSources.map(file => (file, OpSuccess(Set(file), Set(outputFile)))).toMap
      (opResults, List(outputFile))
  }(fileHasherIncludingOptions)

  results._2
}

Assets / sourceGenerators +=  browserifyTask.taskValue
Assets / resourceDirectories += browserifyOutputDir.value
Assets / compileSass := ((Assets / compileSass) dependsOn (Assets / npmNodeModules)).value
IntegrationTest / unmanagedResourceDirectories += baseDirectory.value  / "target/web/public/test"
Test / unmanagedResourceDirectories += baseDirectory.value / "target/web/public/test"
Test / unmanagedResourceDirectories += baseDirectory.value / "features"

assembly := (assembly dependsOn ( Assets / npmNodeModules )).value