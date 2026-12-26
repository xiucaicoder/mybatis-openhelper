plugins { java; id("org.jetbrains.intellij") version "1.17.4" }
group = "org.mybatis.openhelper"
version = "0.1.2"
repositories { mavenCentral() }
intellij { version.set("2021.1"); type.set("IC"); plugins.set(listOf("java")) }
tasks.patchPluginXml { sinceBuild.set("211"); untilBuild.set("262.*") }
tasks.withType<JavaCompile>().configureEach { options.release.set(11) }
tasks.processResources { from("LICENSE") { into("META-INF") } }
tasks.prepareSandbox { from("LICENSE") { into(pluginName.get()) } }
