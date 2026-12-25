// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

import java.time.LocalDate

/** Inspection IDs keep the two roles distinct when several pests share a date. */
final case class TreatmentRecord(treatmentId: String, initialInspectionId: String, treatmentDate: LocalDate,
                                 treatment: String, followUpInspectionId: Option[String],
                                 followUpDueDate: LocalDate, notes: String, source: String):
  override def toString: String =
    val followUp = followUpInspectionId.fold(s"Pending (due $followUpDueDate)")(id => s"Follow-up $id")
    s"$treatmentId  $treatmentDate  $initialInspectionId  $treatment  |  $followUp"
