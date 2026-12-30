// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep sample size optional so an unknown infestation rate is not reported as zero.
package agridiary.model

import java.time.LocalDate

/** An observation. Older inspections can lack a plot and a sample size. */
final case class PestInspection(inspectionId: String, date: LocalDate, plotId: Option[String],
                                crop: String, pest: String, affected: Int, inspected: Option[Int],
                                inspectionMethod: String, notes: String, source: String):
  // ai-assisted: #14
  // why: Keep zero checks in the diary without counting them as pest sightings.
  /** A positive affected count makes this inspection a sighting. */
  def isSighting: Boolean = affected > 0

  // ai-assisted: #3
  // why: Use the same affected-to-inspected ratio before and after treatment.
  /** A missing denominator means unknown, even for zero detections. */
  def infestationRate(): Option[Double] =
    inspected.filter(_ > 0).map(total => affected.toDouble / total * 100)

  // ai-assisted: #18
  // why: The follow-up menu and saved links need the same checks for missing plot, method and sample size.
  /** Older observations can still be recorded without enough information for a comparison. */
  def missingComparisonFields: List[String] =
    List(Option.when(plotId.forall(_.isBlank))("plot"),
      Option.when(!PestInspection.knownMethod(inspectionMethod))("sampling method"),
      Option.when(inspected.forall(_ <= 0))("sample size")).flatten

  /** A zero detection is comparable when the number of plants inspected is known. */
  def comparableWith(later: PestInspection): Boolean =
    missingComparisonFields.isEmpty && later.missingComparisonFields.isEmpty &&
      plotId == later.plotId && crop == later.crop && pest == later.pest &&
      inspectionMethod == later.inspectionMethod && later.date.isAfter(date)

  /** Identify this check in the treatment selector and text search. */
  override def toString: String =
    s"$inspectionId  $date  $crop / $pest  ${plotId.getOrElse("Unassigned")}"

// ai-assisted: #18
// why: Two inspections marked Unknown have no confirmed sampling method in common.
/** Shared interpretation of the sampling method in imported and edited records. */
object PestInspection:
  val UnknownMethod = "Unknown"

  /** A placeholder is not a sampling protocol. */
  def knownMethod(method: String): Boolean =
    !method.isBlank && !method.strip.equalsIgnoreCase(UnknownMethod)
