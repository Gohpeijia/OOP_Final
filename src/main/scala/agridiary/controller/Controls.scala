// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Reuse table bindings and form selections across the diary editors.
package agridiary.controller

import agridiary.model.{DateRange, FarmPlot}
import agridiary.service.FarmService
import javafx.scene.control.*
import javafx.beans.property.ReadOnlyObjectWrapper
import java.time.LocalDate
import scala.jdk.CollectionConverters.*

/** Shared adapter for FXML controls and type-safe table columns. */
private[controller] object Controls:
  // ai-assisted: #14
  // why: Clear the selection while its old row still exists, so JavaFX cannot retain a stale value.
  /** Replace choices and keep only a valid selection. */
  def items[A](box: ComboBox[A], values: List[A], selected: Option[A] = None): Unit =
    box.getSelectionModel.clearSelection()
    box.getItems.setAll(values.asJava)
    selected.filter(values.contains).foreach(box.setValue)

  // ai-assisted: #8
  // why: Keep a filter or draft selection when a different screen adds a plot.
  /** Populate a plot selector and track saved changes for the lifetime of the screen. */
  def plotChoices(box: ComboBox[FarmPlot], farm: FarmService, initial: Option[FarmPlot] = None): Unit =
    items(box, farm.data.plots, initial)
    farm.observe().onChange: (_, before, after) =>
      if before.plots != after.plots then
        val previous = Option(box.getValue)
        items(box, after.plots, previous)

  /** Treat a cleared choice as an empty form field. */
  def text(box: ComboBox[String]): String = Option(box.getValue).getOrElse("")

  /** Connect a typed table column to a value in an immutable row. */
  def column[A, B](control: TableColumn[A, B])(value: A => B): Unit =
    control.setCellValueFactory(cell => new ReadOnlyObjectWrapper[B](value(cell.getValue)))

  /** Replace rows and reapply the sort order chosen by the user. */
  def rows[A](table: TableView[A], values: List[A]): Unit =
    table.getItems.setAll(values.asJava)
    table.sort()

  /** React to several form properties using the same action. */
  def changed(values: javafx.beans.value.ObservableValue[?]*)(action: => Unit): Unit =
    values.foreach(value => value.addListener((_, _, _) => action))

  /** Open an editor only when the selection contains a record. */
  def selected[A](selection: SelectionModel[A])(action: A => Unit): Unit =
    selection.selectedItemProperty().addListener((_, _, row) => Option(row).foreach(action))

  /** Clear both ends of an optional date filter. */
  def resetDates(first: DatePicker, last: DatePicker): Unit =
    // The JavaFX converter clears an optional date from its empty display string.
    List(first, last).foreach(picker => picker.setValue(picker.getConverter.fromString("")))

  /** Check the selected range using the same inclusive rule as a search. */
  def datesValid(first: DatePicker, last: DatePicker): Boolean =
    DateRange(Option(first.getValue), Option(last.getValue)).isValid

  /** Default to the last observed date, or today for an empty diary. */
  def latest(days: List[LocalDate]): LocalDate = days.maxOption.getOrElse(LocalDate.now())
