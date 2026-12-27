# AgriDiary | Crop Pest & Weather Diary

Goh Pei Jia · 25128737 · PRG2104

Original design dated 22 December 2026 · Revised 25 December 2026

## Purpose

AgriDiary helps a farmer track pest sightings, compare inspections before and after treatment, and check a plot before planting. It supports SDG 2 (Zero Hunger) by helping farmers identify potential causes of crop loss early.

The last three digits of my student ID are 737. B = 7 assigns the crop pest and weather diary, C = 3 requires the Strategy pattern, and D = 7 requires two live charts.

## Five screens

The ScalaFX application uses one window with five navigation buttons. The screens share `style.css`. An olive underline marks the active screen. On the inspection and weather screens, selecting a table row opens it in the editor below.

| Screen | What the farmer can do |
| --- | --- |
| Pest analysis | Add, edit or delete inspections. Search, sort and filter by date. **All inspections** includes checks with zero affected plants. **By crop** and **By pest** show positive sightings and their totals. |
| Weather | Record one observation per day for the whole farm, including the required temperature in °C. Choosing **Rain** locks the soil field. The app estimates **Wet** for heavy rain and **Partially Wet** for light rain. The weekly summary covers the selected date and the six preceding days. |
| Treatment | Select an inspection to see advice based on the pest and that day's weather. Record an action and link a later inspection to compare infestation rates. [See the T003 example](#treatment-advice-and-follow-up). |
| Planting | Choose a crop, plot, date and planting method. Check suitability and review a checklist with recent weather, earlier pest sightings and crop requirements. |
| Dashboard | Filter by date, crop, pest or plot. Hover over a pie slice to see the pest's count and percentage of all filtered sightings. Hover over a line point to see the day, week or month, the total and the breakdown by pest. The line shows periods with sightings. Only the date range affects the rainy-day count. |

### Adding a plot

**Add plot** opens the same form from Pest analysis and Planting. Enter a unique name, choose the drainage and sunlight, enter a soil pH from 0 to 14 and tick the box if irrigation is available. **Save plot** selects the new plot on the current screen and makes it available in the other plot lists, including the Dashboard filter. **Cancel** leaves the current selection unchanged.

## Architecture and data flow

AgriDiary uses Model–View–Controller (MVC) with separate services and a repository. The [UML class diagram](UML.png) shows the main relationships.

| Component | Responsibility |
| --- | --- |
| Model | `FarmData` holds inspections, weather records, treatments, plots and crop requirements. `PestInspection` calculates infestation rates and checks whether two inspections can be compared. `CropRequirement` validates the temperature limits used by the planting checklist. |
| View | `MainApp` extends `JFXApp3`, loads the five main screens once and opens `PlotDialog.fxml` on demand. |
| Controller | Each controller reads user input, calls a service and displays the result. The inspection, weather and treatment controllers reuse `RecordEditor[A]` for editing, feedback and delete confirmation. |
| Service | Each screen has a service for its rules or calculations. `FarmService` keeps the shared data private. Its `observe()` method returns a `ReadOnlyObjectProperty[FarmData]` so controllers can listen for changes without being able to replace the data directly. |
| Repository | `FarmService` depends on the `Repository[FarmData]` trait. `CsvFarmRepository` implements `saveIfUnchanged` by comparing the open diary with the records it reads before writing. Tests can substitute an in-memory repository. |

**Saving an inspection.** `PestAnalysisService` prepares the change. `FarmService.commit` validates the counts and treatment links before asking the repository to save. Only after the save succeeds does `FarmService` update the observable property. The controllers then refresh the inspection table and both dashboard charts. If the save fails, the shared data stays unchanged and the farmer can correct the form without losing the input.

**Filtering by date.** `PestAnalysisService` and `DashboardService` share the `DateRange` model so the inspection table and charts use the same date rules. Both include the start and end dates. Either date can be left blank. The date controls use `DateRange.isValid` to reject an end date earlier than the start date. Selecting the same date twice shows just that day.

## Why use the Strategy pattern?

Each pest needs a different check. When the farmer selects an initial inspection, `TreatmentController` calls `TreatmentService.recommend`. The service looks up the weather on the inspection date and selects a strategy using the recorded pest.

| Strategy | Example of how the rule uses weather or soil |
| --- | --- |
| `AphidStrategy` | On a rainy day, suggest checking young shoots again after the rain. |
| `SlugStrategy` | When soil is wet, suggest checking bed edges at dusk. |
| `SpiderMiteStrategy` | When soil is dry, suggest checking irrigation and leaf undersides. |

All three classes implement `PestTreatmentStrategy`. The service calls the same `recommend` method for each one. This keeps pest-specific rules out of the controller. Adding another pest requires a strategy and an entry in the service's lookup table. The FXML form stays the same.

## The five datasets

| File | How the application uses it |
| --- | --- |
| `pestInspections.csv` | Each `inspectionId` identifies one check for a crop and pest. The 68 sample IDs run from P001 (9 November 2026) to P068 (22 December 2026) in date order. New checks take the next ID, even when entered for an earlier date. Editing a date keeps the ID unchanged. |
| `weather.csv` | Each row stores `weatherId`, `date`, `weather`, `rainLevel`, `soil`, `temperatureC`, `notes` and `source`. Temperature is required. The app matches weather to inspections and planting checks by date. |
| `plots.csv` | `FarmService.addPlot` assigns the next available ID and capitalises each word in the plot name. Inspections refer to the plot by its stable `plotId`. |
| `treatments.csv` | Each action refers to an initial inspection and an optional follow-up. The app prevents deletion of either linked inspection while the treatment exists. |
| `cropRequirements.csv` | The read-only crop list provides the growing temperature range, checklist focus and source for each crop. |

AgriDiary reads all five CSV files from `../src/main/resources/data`. Saving an inspection, weather observation, treatment or plot updates the corresponding project CSV. The weather editor preserves the ID and source of each edited record. Crop requirements are read-only. Run the app from the project root in IntelliJ or use `sbt run`. Keep the files in place and close them in Excel before saving changes.

## How to read the figures

An **inspection** is one recorded check. A **sighting** is an inspection with at least one affected plant. **Total affected across inspections** adds the affected counts for the selected records. The same plant may appear in several checks, so this total cannot tell us how many distinct plants were affected.

| Sample records | Inspections | Sightings | Total affected across inspections | Most reported pests | Rainy days |
| --- | ---: | ---: | ---: | --- | ---: |
| Original only | 58 | 58 | 244 | Aphids and Slugs, 21 each | 11 |
| Original and Demo | 68 | 67 | 320 | Aphids and Slugs, 25 each | 12 |

The table covers the original and demo records. P067 has zero affected plants out of 60, which explains the difference between 68 inspections and 67 sightings. With user entries P069 and P070 included, **Pest analysis** lists 70 inspections. The unfiltered **Dashboard** shows 69 sightings and 327 affected plants across inspections.

### Missing data and infestation rates

Some original records lack a plot or sample size. The app displays **Unassigned** for a missing plot and **Unknown** for a missing sample size or rate. New inspections require a plot and a positive number of inspected plants. The affected count must be between zero and the number inspected.

In Pest analysis, choose **Random sample** for plants selected at random, **Full inspection** for every plant in the plot, or **Systematic sampling** for plants checked at regular intervals after a random start. Choose **Unknown** if the method was not recorded.

The infestation rate is the number affected divided by the number inspected, multiplied by 100. For P067, the rate is 0% because the sample size is known.

<!-- // ai-assisted: #20
     // why: Use T003 to show how same-day weather supplies advice and a later inspection enables comparison. -->

## Treatment advice and follow-up

**Weather provides advice. A second pest inspection shows what changed.** The Treatment screen can display advice while the follow-up is still pending.

### What the messages mean

| Message | What to do |
| --- | --- |
| **No weather for this date** | In **Weather**, save an observation for the **initial inspection date**. The advice updates automatically. The farmer can still save the treatment if weather is missing. |
| **Follow-up pending** | The treatment has no linked follow-up. **Follow-up due** is a reminder. Entering a due date or saving weather does not create a pest inspection. |
| **No matching later inspection yet** | In **Pest analysis**, record a check dated strictly after the action date. Use the same crop, pest, plot and sampling method. A check with zero affected plants is valid. |

Both inspections need a known plot, sampling method and positive number of inspected plants. The sample sizes may differ. Fill in missing details in **Pest analysis** once confirmed. To link a check, reopen the saved action in **Treatment**, choose the inspection under **Follow-up** and click **Save**. **Clear follow-up** and **Save** remove the link and keep both inspections.

### Try it with T003

Open **Treatment** and select **T003** under **Saved actions**. The saved example can be checked without changing any records.

1. **Initial inspection.** P069 recorded aphids on 5 of 30 chilli plants in Plot B on 23 December 2026. In the current diary, **No weather for this date** appears because W045 is dated 26 December. The linked inspections still allow a comparison. Select T001 to see advice for an inspection with matching weather.
2. **Action.** The farmer recorded a water spray on 23 December and set 24 December as the follow-up due date.
3. **Follow-up.** P070 recorded 2 affected plants out of 30 on 24 December. Both inspections used **Random sample** on the same crop, pest and plot. The later date makes P070 eligible for T003.

The infestation rate fell from **16.7% to 6.7%**. The screen shows a change of **−10.0 percentage points** and a **60.0% relative reduction**, calculated from the unrounded rates. These two observations alone cannot establish what caused the decrease.

## Design trade-off

One weather record per day reduces repeated data entry, but a farm-wide estimate can miss a wet patch on one plot. A direct soil check on the Planting screen overrides the soil estimate for that plot. The temperature still comes from the selected date.

In **Weather**, enter the air temperature in °C before saving a new or edited record. Decimal values such as 27.5 are accepted. **Planting** requires a weather record for the selected date, even when the farmer checks the soil directly. It compares that day's temperature with the crop's range, including both endpoints. The app never substitutes a weekly average or a value from the notes.

| Condition | Planting result |
|---|---|
| No weather record for the planting date | **Insufficient data**. Save the day's weather and temperature first. |
| Wet soil, or dry soil without irrigation | **Postpone**, even if the temperature is within range |
| Poor drainage, partially wet soil, dry soil with irrigation, or a temperature outside the crop's range | **Caution** |
| Workable soil, adequate drainage and a temperature within the crop's range | **Suitable** |

For example, with workable soil and good drainage, a reading of 33°C gives **Caution** for cucumber (24–32°C) and **Suitable** for eggplant (25–35°C). Changing the crop updates the verdict and checklist automatically.

---

*AI assistance was used for the initial planning and revisions. The 24 December update described the implemented screens and dashboard counts. The 25 December revision explains weather advice and follow-up comparisons using T003.*
