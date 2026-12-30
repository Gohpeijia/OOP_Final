# AI reflection

Goh Pei Jia · 25128737 · PRG2104

## Where AI helped

Codex helped me get a working dashboard quickly. In [entry #5](../ai/interaction_log.md), I asked for two charts linked to the same diary. Once I saw them, I could count the pie slices but could not explain what a point on the line represented. In #12, I asked for the date, the number of sightings and the breakdown by pest. Now I can check a point against the table. On 27 December, the point shows two sightings even though the two inspections recorded six affected plants in total.

## Where I had to question the result

In #4, some links for the planting conditions would not open. I asked for replacements. A passing temperature test only tells me that the program follows the numbers in the CSV. I still have to check whether the source supports those numbers.

After adding a plot in #8, I looked for it in `plots.csv`. The new name appeared in the application, but the file I opened had not changed. Codex had used a separate copy. I wanted to be able to open the submitted project and check exactly what had been saved. I asked for that change in #10 and extended it to the other editable files in #11.

I made a different choice about help. For the charts, hovering over a point was convenient. For sampling, I wanted time to read the options while deciding which method to use. I kept the Help button and asked to remove that tooltip in #16.

## Code review exhibit 1 · MVC-3

The earlier AI-assisted `DashboardController` calculated each percentage. This placed a reporting rule inside the view controller. The review in #14 moved it into `DashboardService.Report`, where a test can check empty results without opening JavaFX.

**Before · DashboardController.scala**

```scala
val percent = String.format(Locale.ENGLISH, "%.1f%%", Double.box(count * 100.0 / total))
```

**After · DashboardService.scala**

```scala
def percentage(pest: String): Double =
  if total == 0 then 0.0 else byPest.getOrElse(pest, 0) * 100.0 / total
```

## Code review exhibit 2 · CC-4

The earlier `TreatmentController` passed a literal null to clear a follow-up. That broke the course convention. The revised handler asks the selection model to clear the choice.

**Before · TreatmentController.scala**

```scala
@FXML private[controller] def unlink(): Unit = followUp.setValue(null)
```

**After · TreatmentController.scala**

```scala
@FXML private[controller] def unlink(): Unit = followUp.getSelectionModel.clearSelection()
```

Both earlier excerpts come from Git commit `12ea723`. Codex made the code changes. The check I find most convincing is in `ScreenCheck`. It switches from a linked action to a pending one and checks that the old selection has gone. That is the kind of test I would ask for earlier next time, because a screen can look correct until a user switches records.
