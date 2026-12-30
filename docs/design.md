# Design of this project | Crop Pest & Weather Diary

## Purpose

This project helps a farmer track pest sightings, compare inspections before and after treatment, and check a plot before planting. It supports SDG 2 (Zero Hunger) by helping farmers identify potential causes of crop loss early.

## What I planned before implementation

On **21 December 2026**, I tested a ScalaFX greeting form and reported a JavaFX startup warning. This setup issue is documented retrospectively in entry **#17** of the [AI interaction log](../ai/interaction_log.md).

On **22 December 2026**, I used AI to help plan the project. The earliest saved design is from **2:15 pm**. At **8:56 pm** that evening, I requested implementation of the five screens. Entries **#1–#5** summarise that request by feature. Both times are Malaysian time (UTC+8).

I chose a shared farm service so one successful save could refresh both the inspection table and the dashboard. A repository trait lets me test the same logic without changing the farm's CSV files.

### How later requests refined the plan

These examples link the original decisions to the [AI interaction log](../ai/interaction_log.md). The last column shows where to check the result in the current code.

| Decision in the first draft                                   | What I asked to change                                                                              | Where to check                                                                                                                                                                                                |
|---------------------------------------------------------------|-----------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Inspections refer to a plot by ID.                            | **#8** let me add a missing plot while entering an inspection.                                      | [FarmService.addPlot](../src/main/scala/agridiary/service/FarmService.scala) assigns a new ID without changing existing links.                                                                                |
| The repository keeps plots in `plots.csv`.                    | **#10** followed a test where a new plot appeared in the app but was missing from the project CSV.  | [CsvFarmRepository](../src/main/scala/agridiary/service/CsvFarmRepository.scala) reads and writes the same plot file.                                                                                         |
| Both charts use the same filtered sightings.                  | **#12** asked for a percentage on each slice and a dated breakdown for each line point.             | [DashboardService](../src/main/scala/agridiary/service/DashboardService.scala) calculates the figures. [DashboardController](../src/main/scala/agridiary/controller/DashboardController.scala) displays them. |
| Selecting an inspection determines which pest advice to show. | **#13** removed the extra View advice button because the advice already changed with the selection. | [TreatmentController](../src/main/scala/agridiary/controller/TreatmentController.scala) listens for selection changes and requests advice from the service.                                                   |

## Architecture and data flow

<!-- // ai-assisted: #18
// why: Explain how the repository detects a conflicting save and how the model checks follow-up comparisons. -->
The project uses Model–View–Controller (MVC) with separate services and a repository. The [UML class diagram](UML.png) shows the main relationships.

| Component  | Responsibility                                                                                                                                                                                                                                                               |
|------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Model      | `FarmData` holds inspections, weather records, treatments, plots and crop requirements. `PestInspection` calculates infestation rates and checks whether two inspections can be compared. `CropRequirement` validates the temperature limits used by the planting checklist. |
| View       | `MainApp` extends `JFXApp3`, loads the five main screens once and opens `PlotDialog.fxml` on demand.                                                                                                                                                                         |
| Controller | Each controller reads user input, calls a service and displays the result. The inspection, weather and treatment controllers reuse `RecordEditor[A]` for editing, feedback and delete confirmation.                                                                          |
| Service    | Each screen has a service for its rules or calculations. `FarmService` keeps the shared data private. Its `observe()` method returns a `ReadOnlyObjectProperty[FarmData]` so controllers can listen for changes without being able to replace the data directly.             |
| Repository | `FarmService` depends on the `Repository[FarmData]` trait. `CsvFarmRepository` implements `saveIfUnchanged` by comparing the open diary with the records it reads before writing. Tests can substitute an in-memory repository.                                              |

**Saving an inspection.** `PestAnalysisService` prepares the change. `FarmService.commit` validates the counts and treatment links before asking the repository to save. Only after the save succeeds does `FarmService` update the observable property. The inspection table refreshes and the dashboard uses one report to update its pie and line charts. If the save fails, the shared data stays unchanged and the farmer can correct the form without losing the input.

**Filtering by date.** `PestAnalysisService` and `DashboardService` share the `DateRange` model so the inspection table and charts use the same date rules. Both include the start and end dates. Either date can be left blank. The date controls use `DateRange.isValid` to reject an end date earlier than the start date. Selecting the same date twice shows just that day.

## Why use the Strategy pattern?

Each pest needs a different check. When the farmer selects an initial inspection, `TreatmentController` calls `TreatmentService.recommend`. The service looks up the weather on the inspection date and selects a strategy using the recorded pest.

| Strategy             | Example of how the rule uses weather or soil                        |
|----------------------|---------------------------------------------------------------------|
| `AphidStrategy`      | On a rainy day, suggest checking young shoots again after the rain. |
| `SlugStrategy`       | When soil is wet, suggest checking bed edges at dusk.               |
| `SpiderMiteStrategy` | When soil is dry, suggest checking irrigation and leaf undersides.  |

All three classes implement `PestTreatmentStrategy`. The service calls the same `recommend` method for each one. This keeps pest-specific rules out of the controller. Adding another pest requires a strategy and an entry in the service's lookup table. The FXML form stays the same.

## Design trade-off

One weather record per day reduces repeated data entry, but a farm-wide estimate can miss a wet patch on one plot. A direct soil check on the Planting screen overrides the soil estimate for that plot. The temperature still comes from the selected date.
