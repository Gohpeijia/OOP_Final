// Goh Pei Jia | 25128737
// ai-assisted: #2
// why: Synchronise the daily editor, rain controls and weekly summary with the selected date.
package agridiary.controller

import agridiary.model.*
import agridiary.service.*
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.*
import scala.compiletime.uninitialized
import java.time.LocalDate

/** Show one observation per calendar day and keep the rain controls consistent. */
final class WeatherController(farm: FarmService) extends RecordEditor[WeatherRecord]:
  import Controls.*
  private val service = new WeatherService(farm)
  // ai-assisted: #6
  // why: Match the date format and row numbering used in Pest analysis.
  @FXML @nowarn("msg=unset private variable") private var numbers: TableColumn[WeatherRecord, WeatherRecord] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var day: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var condition: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var rain: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var soil: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var notes: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var temperature: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var summary: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var records: TableView[WeatherRecord] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var idColumn: TableColumn[WeatherRecord, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var weatherColumn: TableColumn[WeatherRecord, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var soilColumn: TableColumn[WeatherRecord, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var rainColumn: TableColumn[WeatherRecord, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var notesColumn: TableColumn[WeatherRecord, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var temperatureColumn: TableColumn[WeatherRecord, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var dayColumn: TableColumn[WeatherRecord, LocalDate] = uninitialized

  /** Connect the weather form, weekly summary and saved observations. */
  @FXML private[controller] def initialize(): Unit =
    setupColumns()
    items(condition, service.conditions)
    items(soil, service.soils)
    items(rain, service.levels)
    changed(condition.valueProperty(), rain.valueProperty())(syncRain())
    changed(day.valueProperty())(week())
    selected(records.getSelectionModel)(populate)
    farm.observe().onChange((_, before, after) => if before.weather != after.weather then refresh())
    newRecord()
    refresh()

  // ai-assisted: #14
  // why: Keep table setup separate from the weather editor listeners.
  private def setupColumns(): Unit =
    Workbook.sheet(records, numbers, dayColumn)
    Workbook.dates(day)
    column(idColumn)(_.weatherId)
    column(dayColumn)(_.date)
    column(weatherColumn)(_.weather)
    column(soilColumn)(_.soil)
    column(rainColumn)(_.rainLevel)
    column(temperatureColumn)(_.temperatureText)
    column(notesColumn)(_.notes)

  private def refresh(): Unit =
    rows(records, farm.data.weather.sortBy(_.date).reverse)
    week()

  private def week(): Unit =
    summary.setText(Option(day.getValue).fold("")(service.summariseWeek))

  private def syncRain(): Unit =
    val wet = service.raining(text(condition))
    rain.setDisable(!wet)
    soil.setDisable(wet)
    if !wet then rain.getSelectionModel.clearSelection()
    else if text(rain).nonEmpty then soil.setValue(service.rainSoil(text(rain)))
    else soil.getSelectionModel.clearSelection()

  private def populate(row: WeatherRecord): Unit =
    edit(row, row.weatherId)
    day.setValue(row.date)
    condition.setValue(row.weather)
    if service.raining(row.weather) then rain.setValue(row.rainLevel)
    soil.setValue(row.soil)
    temperature.setText(row.temperatureText)
    notes.setText(row.notes)
    syncRain()

  override protected def clearForm(): Unit =
    records.getSelectionModel.clearSelection()
    day.setValue(LocalDate.now())
    condition.getSelectionModel.clearSelection()
    soil.getSelectionModel.clearSelection()
    notes.clear()
    temperature.clear()
    syncRain()

  /** Submit the observation and keep the form open on validation failure. */
  @FXML private[controller] def saveWeather(): Unit =
    complete(service.saveWeather(editing, Option(day.getValue), text(condition), text(rain),
      text(soil), notes.getText, temperature.getText), "Weather saved.")

  override protected def delete(item: WeatherRecord): Either[FarmError, Unit] = service.delete(item)
