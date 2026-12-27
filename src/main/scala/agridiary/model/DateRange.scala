// Goh Pei Jia | 25128737
// ai-assisted: #14
// why: The inspection table and both charts must include the same boundary dates.
package agridiary.model

import java.time.LocalDate

/** An inclusive diary filter. Either end may be left open. */
final case class DateRange(start: Option[LocalDate], end: Option[LocalDate]):
  /** Reject an end date before the start, but allow a single day. */
  def isValid: Boolean = start.forall(first => end.forall(!_.isBefore(first)))

  /** Include observations on either boundary. */
  def contains(day: LocalDate): Boolean =
    start.forall(!day.isBefore(_)) && end.forall(!day.isAfter(_))

  /** Trim a chart period containing a sighting to the selected dates. */
  def clip(first: LocalDate, last: LocalDate): (LocalDate, LocalDate) =
    (start.filter(_.isAfter(first)).getOrElse(first), end.filter(_.isBefore(last)).getOrElse(last))
