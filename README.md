# About this project

**Crop Pest & Weather Diary · PRG2104 Tier 3**  
Goh Pei Jia · 25128737 · Computer Science

This project helps a farmer track pests, compare inspections before and after treatment, and check conditions before planting. It supports SDG 2 (Zero Hunger) by helping farmers spot potential causes of crop loss early. The supplied records are simulated.

## Run on Windows

1. Install JDK 21 and an sbt launcher. Check that `java -version` reports Java 21. The build selects Windows JavaFX libraries.
2. Extract the whole project to a writable folder. Open a terminal in `Project_25128737`, where `build.sbt` is located.
3. Run the commands below. The first run needs internet access to download dependencies.

```powershell
sbt clean compile
sbt run
```

The app opens on **Pest analysis**. In IntelliJ IDEA, enable the Scala plugin, open the folder as an sbt project and choose JDK 21 for both the project and sbt. After import, type `run` in the **sbt shell**.

The build uses Scala 3.3.5, sbt 2.0.2, ScalaFX 21.0.0-R32, JavaFX 21.0.4 and MUnit 1.0.0. It configures the JavaFX module path automatically.

## Five features

| Screen        | Try this                                                                                                                                              |
|---------------|-------------------------------------------------------------------------------------------------------------------------------------------------------|
| Pest analysis | Search for a crop, filter by date or compare the grouped tabs. Use the editor to add, change or delete an inspection.                                 |
| Weather       | Select 23 December 2026 to see the observation used for T003. The weekly summary includes the selected day and the six days before it.                |
| Treatment     | Select T003. Compare P069 (5 of 30 affected) with P070 (2 of 30). The rate fell by 10 percentage points. Select T004 to see a pending follow-up.      |
| Planting      | Choose a crop, plot, date and planting method. Check suitability and read the preparation checklist. **Add plot** is also available on Pest analysis. |
| Dashboard     | Filter by date, crop, pest or plot. Hover over a pie slice for its share of sightings, or a line point for its period and pest counts.                |

## Project requirements

- **B7 · Crop Pest & Weather Diary.** Inspections and treatments use stable record IDs. Weather is shared across the farm and matched by date.
- **D7 · Analytics dashboard.** A pie chart groups sightings by pest. A line chart groups them by day, week or month. Both use the same filters and refresh when the shared farm data changes.
- **C3 · Strategy.** `TreatmentService` selects an implementation of `PestTreatmentStrategy` at runtime. The aphid rule checks for rain, the slug rule checks for wet soil and the spider mite rule checks for dry soil.

## Data and tests

The five CSV files are in [src/main/resources/data](src/main/resources/data). Saving a record updates its project CSV directly. Close Excel before saving. To preserve the supplied examples, copy the data folder before experimenting. Crop requirements are read-only in the app.

With the supplied files and no filters, Pest analysis lists **72 inspections**. The dashboard shows **71 sightings**, **333 affected plants counted across inspections** and **14 rainy days**. P067 recorded zero affected plants, so it contributes one inspection and zero sightings.

Run the tests from the project folder. The desktop check needs a graphical session and uses a temporary diary.

```powershell
sbt test
sbt "Test/runMain agridiary.ScreenCheck"
```

If sbt skips unchanged tests, run all three suites explicitly.

```powershell
sbt "testOnly agridiary.DiarySuite agridiary.IntegritySuite agridiary.CodeQualitySuite"
```

## Design and AI use

The [design notes](docs/design.md) explain the [class diagram](docs/UML.png) and how the app uses MVC and the Strategy pattern. The [citations](docs/citations.md) list the libraries and agricultural sources.

I used ChatGPT and Codex for explanations, implementation, debugging, code review, testing and help drafting documentation. I chose the layout, checked saved records, questioned inaccessible sources and requested changes to the workflow. See the [interaction log](ai/interaction_log.md), [AI reflection](docs/ai_reflection.md) and [declaration](ai/declaration.md).
