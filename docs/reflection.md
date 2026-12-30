# Self reflection

## Where did the temperature come from?

The hardest part for me was finding reliable information about the conditions each plant needs. I could test whether the program accepted 30°C for chilli, but how would I know if 30°C was the right limit to put in the program in the first place?

Some of the links I received would not open. I was worried that the references might be made up. A broken link alone could not tell me that, so I asked for replacements that I could check. I wanted someone reading my project to be able to find the actual figure. For example, my [source notes](citations.md) point to section 4.1, *Faktor Iklim*, of *Pakej Teknologi Cili* for the 20–30°C range.

I also learnt to pay attention to what a figure means. A general growing range and an ideal range answer different questions. This project uses one temperature range per crop. I would explain the result to a user as a guide for deciding what to check before planting.

## What I learnt by testing the whole system

When I added Plot D, I saw its name in the list. I then opened the project CSV and could not find it. The application had saved it in a different copy. I asked for new plots to go directly into the existing `plots.csv` and for the other editable records to work the same way. Now when I test Save, I also want to know which file changed and what I will see when I reopen the program.

Another problem took me longer to understand. I added a plot to inspection P061 and still could not select a follow-up. I had missed the sampling method. I confirmed that P061 used a random sample, just like P067. In P061, 6 of 20 plants were affected. In P067, none of the 60 plants checked were affected. I could finally explain why the comparison went from 30% to 0%, and why a blank sample size would have meant something different.

## How OOP helped me

I used to wonder why I could not put all the calculations in a service. The follow-up example helped me understand the difference. A `PestInspection` has enough information to calculate its own rate. Deciding whether two inspections belong together also requires the treatment date, plot and sampling details. That check belongs outside a single inspection.

One strength of my design is that the controller can request a change without having permission to replace the saved diary directly. `FarmService` checks the proposed change and saves it before the other screens see it. This matters when a treatment still refers to an inspection someone tries to delete.

## What I would improve next

I would start with the dashboard. A day when nobody checked the plants can be easy to confuse with a day when someone checked and found nothing. I would label those cases separately and add a test for each. Then I would repeat the same checks after saving, reopening the diary and changing the date filter. That would help me catch bugs that only appear when several features work together.
