// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Translate the five CSV schemas into a single diary behind the repository interface.
package agridiary.service

import agridiary.model.*
import java.nio.file.Path
import java.time.LocalDate
import scala.util.Try

/** All five CSVs share one directory. Crop requirements are read-only. */
final class CsvFarmRepository(directory: Path) extends Repository[FarmData]:
  import CsvTable.*
  // ai-assisted: #10
  // why: Save a new plot in the same plots.csv that the project loads.
  private val plotsPath = directory.resolve("plots.csv")
  private val inspectionsPath = directory.resolve("pestInspections.csv")
  private val weatherPath = directory.resolve("weather.csv")
  private val treatmentsPath = directory.resolve("treatments.csv")
  private val PlotHeader = "plotId,plotName,drainageCondition,sunlight,irrigationAvailable,soilPH"
  private val InspectionHeader =
    "inspectionId,date,plotId,crop,pest,affected,inspectedPlants,inspectionMethod,notes,source"
  private val TreatmentHeader =
    "treatmentId,initialInspectionId,treatmentDate,treatment,followUpInspectionId,followUpDueDate,notes"
  private val WeatherHeader =
    "weatherId,date,weather,rainLevel,soil,temperatureC,notes,source"

  private val CropHeader =
    "crop,minTemperatureC,maxTemperatureC,checklistFocus,sourceTitle"

  // ai-assisted: #14
  // why: Build and validate a single snapshot using the weather rows already read.
  private def snapshot(weatherRows: List[Row]): FarmData =
    val data = FarmData(read(inspectionsPath, InspectionHeader).map(inspection), weatherRows.map(weather),
      read(plotsPath, PlotHeader).map(plot), read(treatmentsPath, TreatmentHeader).map(treatment),
      read(directory.resolve("cropRequirements.csv"), CropHeader).map(requirement))
    FarmValidation.requireValid(data)
    data

  /** Decode all files before exposing any of the records. */
  override def load(): Try[FarmData] = Try(snapshot(read(weatherPath, WeatherHeader)))

  /** Save a complete snapshot directly. */
  override def save(data: FarmData): Try[Unit] = persist(data, None)

  // ai-assisted: #18
  // why: Use the same CSV snapshot to check for conflicts and identify which tables changed.
  /** Check the caller's snapshot during the same read used to identify changed tables. */
  override def saveIfUnchanged(expected: FarmData, data: FarmData): Try[Unit] = persist(data, Some(expected))

  private def persist(data: FarmData, expected: Option[FarmData]): Try[Unit] = Try:
    FarmValidation.requireValid(data)
    val weatherRows = read(weatherPath, WeatherHeader)
    val previous = snapshot(weatherRows)
    expected.foreach(checkVersion(_, previous))
    require(data.requirements == previous.requirements, "Read-only crop requirements")
    def changed[A](before: List[A], after: List[A], path: Path, header: String)
                  (fields: A => List[String]): Option[() => Unit] =
      Option.when(before != after)(() => write(path, header, after.map(fields)))
    lazy val weatherSources = weatherRows.map(row => row("weatherId") -> row("source")).toMap
    val writes = List(
      changed(previous.inspections, data.inspections, inspectionsPath, InspectionHeader)(inspectionFields),
      changed(previous.weather, data.weather, weatherPath, WeatherHeader)(item => weatherFields(item, weatherSources)),
      changed(previous.plots, data.plots, plotsPath, PlotHeader)(plotFields),
      changed(previous.treatments, data.treatments, treatmentsPath, TreatmentHeader)(treatmentFields)
    ).flatten
    require(writes.size <= 1, "Change one table at a time")
    writes.foreach(writeTable => writeTable())

  private def optional(value: String): Option[String] = Option.when(value.nonEmpty)(value)

  private def inspection(row: Row): PestInspection =
    PestInspection(row("inspectionId"), LocalDate.parse(row("date")), optional(row("plotId")),
      row("crop"), row("pest"), row("affected").toInt, optional(row("inspectedPlants")).map(_.toInt),
      row("inspectionMethod"), row("notes"), row("source"))

  private def inspectionFields(item: PestInspection): List[String] =
    List(item.inspectionId, item.date.toString, item.plotId.getOrElse(""), item.crop, item.pest,
      item.affected.toString, item.inspected.fold("")(_.toString),
      item.inspectionMethod, item.notes, item.source)

  private def weather(row: Row): WeatherRecord =
    val degrees = WeatherRecord.parseTemperature(row("temperatureC")).getOrElse:
      throw new IllegalArgumentException(s"weather.csv: ${row("weatherId")} needs a numeric temperatureC.")
    WeatherRecord(row("weatherId"), LocalDate.parse(row("date")), row("weather"),
      row("rainLevel"), row("soil"), row("notes"), degrees)

  // ai-assisted: #11
  // why: Preserve the original source on edits and mark new observations as user entries.
  private def weatherFields(item: WeatherRecord, sources: Map[String, String]): List[String] =
    List(item.weatherId, item.date.toString, item.weather, item.rainLevel, item.soil,
      item.temperatureText, item.notes, sources.getOrElse(item.weatherId, "User"))

  private def treatment(row: Row): TreatmentRecord =
    TreatmentRecord(row("treatmentId"), row("initialInspectionId"), LocalDate.parse(row("treatmentDate")),
      row("treatment"), optional(row("followUpInspectionId")), LocalDate.parse(row("followUpDueDate")),
      row("notes"))

  private def treatmentFields(item: TreatmentRecord): List[String] =
    List(item.treatmentId, item.initialInspectionId, item.treatmentDate.toString, item.treatment,
      item.followUpInspectionId.getOrElse(""), item.followUpDueDate.toString, item.notes)

  private def plot(row: Row): FarmPlot =
    require(Set("Yes", "No").contains(row("irrigationAvailable")), "Invalid irrigation value")
    FarmPlot(row("plotId"), FarmPlot.formatName(row("plotName")), row("drainageCondition"), row("sunlight"),
      row("irrigationAvailable") == "Yes", row("soilPH").toDouble)

  private def plotFields(item: FarmPlot): List[String] =
    List(item.plotId, item.plotName, item.drainageCondition, item.sunlight,
      if item.irrigationAvailable then "Yes" else "No", item.soilPH.toString)

  private def requirement(row: Row): CropRequirement =
    CropRequirement(row("crop"), row("minTemperatureC").toDouble, row("maxTemperatureC").toDouble,
      row("checklistFocus"), row("sourceTitle"))
