// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep editing and filtering separate from persistence and the rules for each record.
package agridiary.controller

import agridiary.model.*
import agridiary.service.*
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.*
import scala.compiletime.uninitialized
import java.time.LocalDate
import scala.jdk.CollectionConverters.*

/** Edit treatments, keeping the two inspection choices separate. */
final class TreatmentController(farm: FarmService) extends RecordEditor[TreatmentRecord]:
  import Controls.*
  private val service = new TreatmentService(farm)
  @FXML @nowarn("msg=unset private variable") private var day: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var due: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var initial: ComboBox[PestInspection] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var followUp: ComboBox[PestInspection] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var action: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var notes: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var advice: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var comparison: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var followUpHint: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var clearFollowUp: Button = uninitialized
  @FXML @nowarn("msg=unset private variable") private var saveButton: Button = uninitialized
  @FXML @nowarn("msg=unset private variable") private var records: ListView[TreatmentRecord] = uninitialized

  @FXML private[controller] def initialize(): Unit =
    Workbook.dates(day, due)
    clearFollowUp.disableProperty().bind(followUp.valueProperty().isNull)
    selected(records.getSelectionModel)(populate)
    changed(initial.valueProperty())(viewAdvice())
    changed(day.valueProperty())(dateChanged())
    changed(followUp.valueProperty())(compare())
    farm.observe().onChange((_, _, _) => refresh())
    newRecord()
    refresh()

  private def refresh(): Unit =
    val before = Option(initial.getValue).flatMap(row => farm.data.inspection(row.inspectionId))
    val after = Option(followUp.getValue).flatMap(row => farm.data.inspection(row.inspectionId))
    records.getItems.setAll(farm.data.treatments.sortBy(_.treatmentDate).reverse.asJava)
    items(initial, farm.data.inspections.sortBy(_.date).reverse, before)
    viewAdvice()
    after.filter(row => followUp.getItems.contains(row)).foreach(followUp.setValue)

  private def dateChanged(): Unit =
    if editing.isEmpty then Option(day.getValue).foreach(date => due.setValue(service.suggestedDue(date)))
    viewAdvice()

  // ai-assisted: #10
  // why: Advice changes with the inspection. An empty follow-up already means pending.
  private def viewAdvice(): Unit =
    val first = Option(initial.getValue)
    advice.setText(first.fold("Select an inspection for advice.")(service.recommend))
    saveButton.setDisable(first.exists(_.affected == 0))
    val options = for
      row <- first.filter(_.affected > 0)
      date <- Option(day.getValue)
      if !date.isBefore(row.date)
    yield service.candidates(row, date)
    // ai-assisted: #12
    // why: JavaFX can retain a ComboBox value after its selected row disappears.
    val available = options.getOrElse(Nil)
    val keep = Option(followUp.getValue).filter(available.contains)
    followUp.getItems.setAll(available.asJava)
    followUp.setValue(keep.orNull)
    followUp.setDisable(followUp.getItems.isEmpty)
    compare()

  // ai-assisted: #11
  // why: Tell the user which field still prevents a follow-up match.
  private def missingFields(row: PestInspection): String =
    List(Option.when(row.plotId.isEmpty)("plot"), Option.when(row.inspectionMethod.isBlank)("sampling method"))
      .flatten.mkString(" and ")

  private def compare(): Unit =
    val first = Option(initial.getValue)
    val later = Option(followUp.getValue)
    val hint = first match
      case None => "A follow-up is a later inspection that lets you compare infestation rates before and after treatment."
      case Some(row) if row.affected == 0 =>
        "Choose an inspection with affected plants to start a treatment. This check can be a follow-up."
      case Some(row) if Option(day.getValue).forall(_.isBefore(row.date)) =>
        "Choose an action date on or after the initial inspection."
      case Some(row) if missingFields(row).nonEmpty =>
        s"In Pest analysis, edit ${row.inspectionId}, enter the missing ${missingFields(row)} and save."
      case Some(row) if followUp.getItems.isEmpty =>
        val plot = farm.data.plotName(row.plotId)
        val earliest = day.getConverter.toString(day.getValue.plusDays(1))
        s"In Pest analysis, record ${row.crop} / ${Workbook.pestName(row.pest)} on $plot (${row.inspectionMethod}) dated $earliest or later."
      case _ if later.isEmpty => "Choose a matching inspection to compare rates, or leave blank to save as pending."
      case _ => "Clear the follow-up and save to return this treatment to pending."
    followUpHint.setText(hint)
    val valid = first.filter(row => row.affected > 0 && Option(day.getValue).exists(!_.isBefore(row.date)))
    val prompt =
      if first.isEmpty then "Choose an initial inspection first"
      else if valid.isEmpty then "Unavailable"
      else if first.exists(row => missingFields(row).nonEmpty) then "Complete the initial inspection first"
      else if followUp.getItems.isEmpty then "No matching later inspection yet"
      else "Choose a matching later inspection"
    followUp.setPromptText(prompt)
    comparison.setText(valid.fold("")(row => service.outcome(row, later)))

  private def populate(row: TreatmentRecord): Unit =
    edit(row, row.treatmentId)
    unlink()
    farm.data.inspection(row.initialInspectionId).foreach(initial.setValue)
    day.setValue(row.treatmentDate)
    due.setValue(row.followUpDueDate)
    action.setText(row.treatment)
    notes.setText(row.notes)
    viewAdvice()
    row.followUpInspectionId.flatMap(id => followUp.getItems.asScala.find(_.inspectionId == id)).foreach(followUp.setValue)

  @FXML private[controller] def unlink(): Unit = followUp.setValue(null)

  override protected def clearForm(): Unit =
    records.getSelectionModel.clearSelection()
    initial.getSelectionModel.clearSelection()
    unlink()
    day.setValue(LocalDate.now())
    dateChanged()
    action.clear()
    notes.clear()

  @FXML private[controller] def saveTreatment(): Unit =
    val message = if followUp.getValue == null then "Treatment saved. Follow-up pending." else "Treatment saved."
    val result = service.record(editing, Option(initial.getValue), Option(day.getValue), action.getText,
      Option(followUp.getValue), Option(due.getValue), notes.getText)
    complete(result, message)

  override protected def delete(item: TreatmentRecord): Either[FarmError, Unit] = service.delete(item)
