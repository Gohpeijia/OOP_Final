// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Validate linked records and publish changes only when the CSV write succeeds.
package agridiary.service

import agridiary.model.*
import java.nio.file.Path
import java.time.LocalDate
import scala.util.Try

/** All five CSVs share one directory. Crop requirements are read-only. */
final class CsvFarmRepository(directory: Path) extends Repository[FarmData]:
  import CsvTable.*
  private val plotsPath = directory.resolve("plots.csv")
  private val inspectionsPath = directory.resolve("pestInspections.csv")
  private val weatherPath = directory.resolve("weather.csv")
  private val treatmentsPath = directory.resolve("treatments.csv")
  private val PlotHeader = "plotId,plotName,drainageCondition,sunlight,irrigationAvailable,soilPH,source"
  private val InspectionHeader =
    "inspectionId,date,plotId,crop,pest,affected,inspectedPlants,growthStage,damageLevel,inspectionMethod,notes,source"
  private val TreatmentHeader =
    "treatmentId,initialInspectionId,treatmentDate,treatment,followUpInspectionId,followUpDueDate,notes,source"
  private val WeatherHeader =
    "weatherId,date,weather,rainLevel,soil,temperatureC,rainfallMm,windSpeedKmh,humidityPct,notes,source"

  /** Decode all files before exposing any of the records. */
  override def load(): Try[FarmData] = Try:
    val data = FarmData(read(inspectionsPath).map(inspection), read(weatherPath).map(weather),
      read(plotsPath).map(plot), read(treatmentsPath).map(treatment),
      read(directory.resolve("cropRequirements.csv")).map(requirement))
    FarmValidation.check(data).fold(error => throw new IllegalArgumentException(error.message), _ => data)

  /** A diary command changes exactly one table, making the file replacement atomic. */
  override def save(data: FarmData): Try[Unit] = load().map: previous =>
    val changes = List(
      data.inspections != previous.inspections,
      data.weather != previous.weather,
      data.plots != previous.plots,
      data.treatments != previous.treatments)
    require(changes.count(identity) <= 1, "Change one table at a time")
    require(data.requirements == previous.requirements, "Read-only crop requirements")
    if previous.inspections != data.inspections then
      write(inspectionsPath, InspectionHeader, data.inspections.map(inspectionFields))
    else if previous.weather != data.weather then
      val previousRows = read(weatherPath).map(row => row("weatherId") -> row).toMap
      write(weatherPath, WeatherHeader, data.weather.map(item => weatherFields(item, previousRows)))
    else if previous.treatments != data.treatments then
      write(treatmentsPath, TreatmentHeader, data.treatments.map(treatmentFields))
    else if previous.plots != data.plots then
      write(plotsPath, PlotHeader, data.plots.map(plotFields))

  private def optional(value: String): Option[String] = Option.when(value.nonEmpty)(value)

  private def inspection(row: Row): PestInspection =
    PestInspection(row("inspectionId"), LocalDate.parse(row("date")), optional(row("plotId")),
      row("crop"), row("pest"), row("affected").toInt, optional(row("inspectedPlants")).map(_.toInt),
      row("growthStage"), row("damageLevel"), row("inspectionMethod"), row("notes"), row("source"))

  private def inspectionFields(item: PestInspection): List[String] =
    List(item.inspectionId, item.date.toString, item.plotId.getOrElse(""), item.crop, item.pest,
      item.affected.toString, item.inspected.fold("")(_.toString), item.growthStage, item.damageLevel,
      item.inspectionMethod, item.notes, item.source)

  private def weather(row: Row): WeatherRecord =
    WeatherRecord(row("weatherId"), LocalDate.parse(row("date")), row("weather"),
      row("rainLevel"), row("soil"), row("notes"))

  // ai-assisted: #8
  // why: The editor only changes six fields. Retain the original measurements and source by ID.
  private def weatherFields(item: WeatherRecord, previousRows: Map[String, Row]): List[String] =
    val saved = previousRows.getOrElse(item.weatherId, Map.empty[String, String])
    List(item.weatherId, item.date.toString, item.weather, item.rainLevel, item.soil,
      saved.getOrElse("temperatureC", ""), saved.getOrElse("rainfallMm", ""),
      saved.getOrElse("windSpeedKmh", ""), saved.getOrElse("humidityPct", ""),
      item.notes, saved.getOrElse("source", "User"))

  private def treatment(row: Row): TreatmentRecord =
    TreatmentRecord(row("treatmentId"), row("initialInspectionId"), LocalDate.parse(row("treatmentDate")),
      row("treatment"), optional(row("followUpInspectionId")), LocalDate.parse(row("followUpDueDate")),
      row("notes"), row("source"))

  private def treatmentFields(item: TreatmentRecord): List[String] =
    List(item.treatmentId, item.initialInspectionId, item.treatmentDate.toString, item.treatment,
      item.followUpInspectionId.getOrElse(""), item.followUpDueDate.toString, item.notes, item.source)

  private def plot(row: Row): FarmPlot =
    FarmPlot(row("plotId"), FarmPlot.formatName(row("plotName")), row("drainageCondition"), row("sunlight"),
      row("irrigationAvailable") == "Yes", row("soilPH").toDouble, row("source"))

  private def plotFields(item: FarmPlot): List[String] =
    List(item.plotId, item.plotName, item.drainageCondition, item.sunlight,
      if item.irrigationAvailable then "Yes" else "No", item.soilPH.toString, item.source)

  private def requirement(row: Row): CropRequirement =
    CropRequirement(row("crop"), row("minTemperatureC").toDouble, row("maxTemperatureC").toDouble,
      row("checklistFocus"), row("sourceTitle"), row("sourceUrl"))
