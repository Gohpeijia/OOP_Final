// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** Read-only planting guidance from the supplied crop reference table. */
final case class CropRequirement(crop: String, minTemperatureC: Double, maxTemperatureC: Double,
                                 checklistFocus: String, sourceTitle: String, sourceUrl: String)
