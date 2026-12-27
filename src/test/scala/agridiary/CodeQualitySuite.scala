// Goh Pei Jia | 25128737
// ai-assisted: #14
// why: Detect repeated code and model dependencies when running the regular test suite.
package agridiary

import java.nio.file.{Files, Path}
import scala.jdk.CollectionConverters.*
import scala.util.Using

/** Check the application sources against the MVC and duplication conventions. */
final class CodeQualitySuite extends munit.FunSuite:
  private val BlockSize = 6
  private val root = Path.of(System.getProperty("agridiary.project", "."), "src", "main", "scala")

  private lazy val sources = Using.resource(Files.walk(root)): paths =>
    paths.iterator().asScala.filter(_.toString.endsWith(".scala")).map: path =>
      root.relativize(path) -> Files.readAllLines(path).asScala.toList
    .toMap

  private def blocks(path: Path, lines: List[String]): List[(List[String], String)] =
    val code = lines.map(_.trim).zipWithIndex.filterNot: (line, _) =>
      line.isEmpty || line.startsWith("//") || line.startsWith("/*") ||
        line.startsWith("*") || line.startsWith("import ") || line.startsWith("package ")
    code.sliding(BlockSize).collect:
      case group if group.size == BlockSize =>
        group.map(_._1) -> s"$path:${group.head._2 + 1}"
    .toList

  test("CC-9 reports both locations of repeated six-line Scala blocks"):
    assert(sources.nonEmpty, s"No Scala files found under $root")
    val locations = sources.toList.flatMap((path, lines) => blocks(path, lines)).groupMap(_._1)(_._2)
    val repeated = locations.values.filter(_.size > 1).map(_.sorted.mkString(" and ")).toList.sorted
    assert(repeated.isEmpty, repeated.take(5).mkString("Repeated code at ", ", ", ""))

  test("MVC-1 keeps the model independent of both UI libraries"):
    val models = sources.filter((path, _) => path.getParent.endsWith("model"))
    assert(models.nonEmpty, "Missing model package")
    models.foreach: (path, lines) =>
      val imports = lines.map(_.trim).filter(_.startsWith("import "))
      assert(!imports.exists(line => line.contains("scalafx.") || line.contains("javafx.")), path.toString)
