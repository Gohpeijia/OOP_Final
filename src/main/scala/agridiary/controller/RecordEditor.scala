// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Share edit state, delete confirmation and save feedback across record types.
package agridiary.controller

import agridiary.model.FarmError
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.{Alert, ButtonType, Label}
import scala.compiletime.uninitialized

/** Shared save feedback and confirmation. Failure deliberately keeps the form intact. */
abstract class RecordEditor[A]:
  @FXML @nowarn("msg=unset private variable") private var status: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var mode: Label = uninitialized
  private var current: Option[A] = None
  /** Get the selected record, if the editor is in edit mode. */
  protected def editing: Option[A] = current
  /** Clear the fields specific to this screen. */
  protected def clearForm(): Unit
  /** Delegate deletion to the service for this record type. */
  protected def delete(item: A): Either[FarmError, Unit]

  /** Remember which saved record the form is editing. */
  protected def edit(item: A, id: String): Unit =
    current = Some(item)
    mode.setText(s"Editing $id")
    status.setText("")

  /** Leave edit mode and initialise a fresh draft. */
  @FXML protected def newRecord(): Unit =
    current = None
    mode.setText("New record")
    status.setText("")
    clearForm()

  /** Keep failed input available for correction and reset after success. */
  protected def complete(result: Either[FarmError, Unit], success: String): Unit =
    result match
      case Left(error) => status.setText(error.message)
      case Right(_) =>
        newRecord()
        status.setText(success)

  /** Ask for confirmation before deleting the selected record. */
  @FXML private[controller] def remove(): Unit =
    editing match
      case None => status.setText("Select a saved row first.")
      case Some(item) =>
        val dialog = new Alert(Alert.AlertType.CONFIRMATION)
        dialog.setHeaderText("Delete the selected record?")
        dialog.setContentText(mode.getText)
        if dialog.showAndWait().filter(_ == ButtonType.OK).isPresent then
          complete(delete(item), "Deleted.")
