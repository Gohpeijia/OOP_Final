// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

import java.time.LocalDate

/** An observation. Older inspections can lack a plot and a sample size. */
final case class PestInspection(inspectionId: String, date: LocalDate, plotId: Option[String],
                                crop: String, pest: String, affected: Int, inspected: Option[Int],
                                growthStage: String, damageLevel: String, inspectionMethod: String,
                                notes: String, source: String):
  /** A missing denominator means unknown, even for zero detections. */
  def infestationRate(): Option[Double] =
    inspected.filter(_ > 0).map(total => affected.toDouble / total * 100)

  override def toString: String =
    s"$inspectionId  $date  $crop / $pest  ${plotId.getOrElse("Unassigned")}"
