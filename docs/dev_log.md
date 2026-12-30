# Development log for this project

## 2026-12-21 · Starting the ScalaFX project

I set up Scala 3.3.5, sbt 2.0.2 and JDK 21 in IntelliJ. My first form displayed a greeting when I pressed Submit. The FXML version initially failed with “Location is not set”. I checked the resource path and later saw the form in Scene Builder. The app ran successfully even though a JavaFX startup warning remained.

## 2026-12-22 · Choosing the five features

I checked the last three digits of my student ID, 737, and settled on the Crop Pest & Weather Diary. I wanted inspections, weather, treatment and planting to feed into a dashboard. Entries #1–#5 describe these features. Keeping weather separate lets two inspections on the same day share one observation.

## 2026-12-22 · Making records easier to read

I compared layout examples and chose a spreadsheet layout with a white background, cream headings and olive highlights. I agreed to use one shared stylesheet for the five screens. The table and editor appear together so I can check a saved row while entering another one. See entry #6.

## 2026-12-23 · Checking where new records were saved

I could select an existing plot but could not add one. After trying the new dialogue, I checked the project CSV and could not find my new plot. I asked for saves to go straight to the corresponding project files. I also asked for consistent capitalisation so that entering “plot D” would display “Plot D”. See entries #8–#11.

## 2026-12-23 · Reading the dashboard

I could see the sizes of the pie slices but had to work out their percentages myself. I also wanted to know which pests contributed to each point on the line. I asked for details that change with the filters so I could compare the charts with the inspection table. See entry #12.

## 2026-12-23 · Testing follow-ups

Adding Plot B to P061 still left the follow-up list empty. I confirmed that P061 used a random sample, the same method as P067. I wanted users to be able to check the meaning of each method while entering an inspection, so I kept the Help button and removed the sampling tooltip. See entries #15 and #16.

## 2026-12-24 · Reviewing the design and code

I checked the layout of the design notes and corrected the link to the UML diagram. I also reviewed the separation of responsibilities in entry #14. Calculating the percentage of sightings in the dashboard service makes it possible to test the calculation without opening the screen.

## 2026-12-25 · Checking rules across screens

I requested a review of the OOP design and fixes for confirmed bugs. Editing an inspection that a treatment already used could make the comparison invalid. The revised checks require a sample size and a known method for both inspections.

## 2026-12-25 · Revising the class diagram

I worked through several versions of the diagram and saved the updated UML with the code. I checked how to show the shared farm service, its repository and the individual screens. Grouping the classes by package helped me trace how a button click reaches the service.

## 2026-12-26 · Checking the sample records

I requested a check of the submission figures against the CSV files. P071 and P072 bring the total to 72 inspections. P067 accounts for the difference between 72 inspections and 71 sightings. W047 now supplies the weather used for T003, so the old missing-weather example needed correcting.

## 2026-12-26 · Checking the run instructions

I asked for a separate README with setup instructions, the five features and the test commands. A copy containing just the source tree and build files compiled without warnings. All 46 tests passed when the three suites were run explicitly. The desktop check also covered the plot dialogue, both charts and reloading saved CSV data.

## 2026-12-27 · Checking the design against the implementation

Checking missing files and finalise the documentation in this project.

## 2026-12-28 · Final verification

I reviewed the AI-assisted code references and requested corrections to ensure they matched the interaction log. I also reviewed the submission manifest and ZIP contents.