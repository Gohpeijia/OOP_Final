// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Use observable diary changes to keep charts and the planting checklist current.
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

  @FXML private[controller] def initialize(): Unit =
    Workbook.dates(day)
    val names = farm.data.requirements.map(_.crop)
    items(crop, names, names.headOption)
    plotChoices(plot, farm, farm.data.plots.headOption)
    items(method, service.methods, service.methods.headOption)
    items(check, service.soilChecks, service.soilChecks.headOption)
    day.setValue(latest(farm.data.weather.map(_.date)))
    changed(crop.valueProperty())(checkSuitability())
    changed(plot.valueProperty())(checkSuitability())
    changed(method.valueProperty())(checkSuitability())
    changed(check.valueProperty())(checkSuitability())
    changed(day.valueProperty())(checkSuitability())
    farm.observe().onChange((_, _, _) => checkSuitability())
    checkSuitability()

  @FXML private[controller] def addPlot(): Unit = openPlot(plot)

  @FXML private[controller] def checkSuitability(): Unit =
    val selected = for
      requirement <- farm.data.requirements.find(_.crop == text(crop))
      area <- Option(plot.getValue)
      date <- Option(day.getValue)
    yield (requirement, area, date)
    selected match
      case Some((requirement, area, date)) =>
        verdict.setText(service.assessPlot(area, date, text(check)))
        checklist.setText(service.buildChecklist(requirement, area, date, text(method)).mkString("\n\n"))
      case None =>
        verdict.setText("Choose a crop, plot and date.")
        checklist.clear()
