// Goh Pei Jia | 25128737
// ai-assisted: #4
// why: Update the verdict and checklist for the selected plot, crop, date and planting method.
package agridiary.controller

import agridiary.model.*
import agridiary.service.*
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.*
import scala.compiletime.uninitialized

/** Present a checklist for a single planting decision. */
final class PlantingController(farm: FarmService, openPlot: ComboBox[FarmPlot] => Unit):
  import Controls.*
  private val service = new PlantingService(farm)
  @FXML @nowarn("msg=unset private variable") private var crop: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var method: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var check: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var plot: ComboBox[FarmPlot] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var day: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var verdict: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var checklist: TextArea = uninitialized

  /** Set the initial planting choices and subscribe to changes. */
  @FXML private[controller] def initialize(): Unit =
    Workbook.dates(day)
    val names = farm.data.requirements.map(_.crop)
    items(crop, names, names.headOption)
    plotChoices(plot, farm, farm.data.plots.headOption)
    items(method, service.methods, service.methods.headOption)
    items(check, service.soilChecks, service.soilChecks.headOption)
    day.setValue(latest(farm.data.weather.map(_.date)))
    // ai-assisted: #14
    // why: React to the form and relevant records without recalculating on treatment edits.
    changed(crop.valueProperty(), plot.valueProperty(), method.valueProperty(),
      check.valueProperty(), day.valueProperty())(checkSuitability())
    farm.observe().onChange: (_, before, after) =>
      if before.weather != after.weather || before.inspections != after.inspections then checkSuitability()
    checkSuitability()

  // ai-assisted: #8
  // why: Return the newly saved plot to the current planting check.
  /** Select a newly saved plot for this planting check. */
  @FXML private[controller] def addPlot(): Unit = openPlot(plot)

  /** Show the planting verdict and checklist for the current selection. */
  @FXML private[controller] def checkSuitability(): Unit =
    val selected = for
      requirement <- farm.data.requirements.find(_.crop == text(crop))
      area <- Option(plot.getValue)
      date <- Option(day.getValue)
    yield (requirement, area, date)
    selected match
      case Some((requirement, area, date)) =>
        verdict.setText(service.assessPlot(requirement, area, date, text(check)))
        checklist.setText(service.buildChecklist(requirement, area, date, text(method)).mkString("\n\n"))
      case None =>
        verdict.setText("Choose a crop, plot and date.")
        checklist.clear()
