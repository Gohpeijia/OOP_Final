// Goh Pei Jia | 25128737
// ai-assisted: #3
// why: Keep the selected treatment, advice and comparison in sync with the service.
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
  import TreatmentService.FollowUp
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

  /** Track inspection choices and saved records, including changes from other screens. */
  @FXML private[controller] def initialize(): Unit =
    Workbook.dates(day, due)
    clearFollowUp.disableProperty().bind(followUp.valueProperty().isNull)
    selected(records.getSelectionModel)(populate)
    // ai-assisted: #13
    // why: Changing the inspection already refreshes advice without a second button click.
    changed(initial.valueProperty())(viewAdvice())
    changed(day.valueProperty())(dateChanged())
    changed(followUp.valueProperty())(compareSelection())
    farm.observe().onChange: (_, before, after) =>
      if before.inspections != after.inspections || before.treatments != after.treatments then refresh()
      else if before.weather != after.weather then showAdvice()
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

  private def showAdvice(): Unit =
    advice.setText(Option(initial.getValue).fold("Select an inspection for advice.")(service.recommend))

  // ai-assisted: #14
  // why: Use one service decision for the available choices and the pending message.
  private def viewAdvice(): Unit =
    showAdvice()
    val plan = service.followUpPlan(Option(initial.getValue), Option(day.getValue))
    saveButton.setDisable(plan == FollowUp.NoSighting)
    val choices = plan match
      case FollowUp.Available(matches) => matches
      case _ => Nil
    // ai-assisted: #3
    // why: Discard a previous follow-up when it is absent from the new treatment choices.
    items(followUp, choices, Option(followUp.getValue))
    followUp.setDisable(choices.isEmpty)
    showPlan(plan)

  // ai-assisted: #3
  // why: Tell the user which field still prevents a follow-up match.
  private def showPlan(plan: FollowUp): Unit =
    def explain(prompt: String, hint: String, status: String = ""): Unit =
      followUp.setPromptText(prompt)
      followUpHint.setText(hint)
      comparison.setText(status)
    plan match
      case FollowUp.ChooseInitial => explain("Choose an initial inspection first",
        "A follow-up is a later inspection that lets you compare infestation rates before and after treatment.")
      case FollowUp.NoSighting => explain("Unavailable",
        "Choose an inspection with affected plants to start a treatment. This check can be a follow-up.")
      case FollowUp.InvalidDate => explain("Unavailable", "Choose an action date on or after the initial inspection.")
      case FollowUp.Incomplete(id, fields) => explain("Complete the initial inspection first",
        s"In Pest analysis, edit $id, enter the missing ${fields.mkString(" and ")} and save.", "Follow-up pending")
      case FollowUp.Waiting(row, plot, earliest) =>
        val date = day.getConverter.toString(earliest)
        explain("No matching later inspection yet",
          s"In Pest analysis, record ${row.crop} / ${Workbook.pestName(row.pest)} on $plot (${row.inspectionMethod}) dated $date or later.",
          "Follow-up pending")
      case FollowUp.Available(_) =>
        followUp.setPromptText("Choose a matching later inspection")
        compareSelection()

  private def compareSelection(): Unit =
    val later = Option(followUp.getValue)
    followUpHint.setText(if later.isEmpty then "Choose a matching inspection to compare rates, or leave blank to save as pending."
      else "Clear the follow-up and save to return this treatment to pending.")
    comparison.setText(Option(initial.getValue).fold("")(row => service.outcome(row, later)))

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

  /** Clear the draft link while retaining both inspections. */
  @FXML private[controller] def unlink(): Unit = followUp.getSelectionModel.clearSelection()

  override protected def clearForm(): Unit =
    records.getSelectionModel.clearSelection()
    initial.getSelectionModel.clearSelection()
    unlink()
    day.setValue(LocalDate.now())
    dateChanged()
    action.clear()
    notes.clear()

  /** Persist the action and any selected follow-up together. */
  @FXML private[controller] def saveTreatment(): Unit =
    val message = if Option(followUp.getValue).isEmpty then "Treatment saved. Follow-up pending." else "Treatment saved."
    val result = service.record(editing, Option(initial.getValue), Option(day.getValue), action.getText,
      Option(followUp.getValue), Option(due.getValue), notes.getText)
    complete(result, message)

  override protected def delete(item: TreatmentRecord): Either[FarmError, Unit] = service.delete(item)
