# Insights Feature Backlog

Status of all 58 originally planned insights. Each insight is marked as:
- **Implemented** -- fully built and visible in the Insights screen
- **Partial** -- core logic exists but limited or simplified
- **Not implemented** -- future work

---

## A. Room Climate Profiles

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 1 | Room Climate Card | **Implemented** | Per-room gauges for temp, humidity, light, moisture |
| 2 | Room Climate History | **Implemented** | Monthly sparklines for temp/humidity/light in expandable room cards |
| 3 | Room Suitability Score | **Implemented** | Per-reading-type breakdown with expandable details |
| 4 | Room Comparison Matrix | **Implemented** | Normalized horizontal bars comparing all rooms on all metrics |
| 5 | Room-Species Match Suggestions | **Implemented** | Move suggestions based on light range analysis |
| 6 | Indoor vs Outdoor Climate Delta | **Implemented** | Average delta card when both indoor and outdoor rooms exist |
| 7 | Spot-Level Microclimate | **Implemented** | Per-spot light/moisture and plant issues in expandable cards |

## B. Water Needs and Patterns

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 8 | Plant Water Needs Profile | **Implemented** | Watering discipline with interval, consistency, co-watered groups |
| 9 | Moisture Decay Curve | **Implemented** | Dry-down rates per plant between waterings |
| 10 | Watering Frequency Trend | **Implemented** | Sparkline of intervals + trend % change |
| 11 | Seasonal Water Demand | **Implemented** | Monthly bar chart of waterings + fertilizations |
| 12 | Overwatering / Underwatering Detection | **Implemented** | Alert chips for plants consistently outside moisture range |
| 13 | Watering Consistency Score | **Implemented** | Very consistent / Somewhat regular / Irregular with deviation |
| 14 | Pot Size vs Water Needs Correlation | **Implemented** | Comparison bars by pot size bucket |
| 15 | Soil Type vs Moisture Retention | **Implemented** | Decay rate comparison by soil type |
| 16 | Fertilization Cadence | **Implemented** | Interval and last date per plant |

## C. Growth Tracking and Projections

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 17 | Growth Velocity Chart | **Implemented** | Per-occupant sparkline with cm/month velocity |
| 18 | Growth Phase Detection | **Implemented** | Active/dormant phase strips per occupant (`GrowthPhaseStrip`) |
| 19 | Growth vs Species Maximum | **Implemented** | Progress bar showing current height as % of max |
| 20 | Growth Projection | **Implemented** | Collapsible height projections with ETA to max height + progress bars |
| 21 | Growth Rate Comparison | **Implemented** | Growth trends sorted by velocity |
| 22 | Growth vs Pot Size | **Implemented** | Buckets growth velocity by pot-size bands (`GrowthVsPotBucket`, Trends / Projections growth section) |
| 23 | Growth Spurts and Stalls | **Partial** | Phase detection captures stalls; no individual spurt alerts |

## D. Flowering and Bloom Cycles

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 24 | Bloom Cycle Timeline | **Implemented** | Bud-to-bloom-to-end phase bars |
| 25 | Bloom Duration Stats | **Implemented** | Days from bud to bloom and bloom duration |
| 26 | Bloom Forecast | **Implemented** | Expected bloom months in Projections tab |
| 27 | Bloom Calendar | **Implemented** | Collection-wide 12-month dual strip (expected vs actual) |
| 28 | Actual vs Expected Bloom Months | **Implemented** | Mismatches prioritized in bloom calendar |
| 29 | Bloom Frequency Trend | **Implemented** | Per-species blooms/year trend (`BloomFrequencyTrend` + chart in Trends) |
| 30 | Photo-Bloom Correlation | **Implemented** | Photo stats include bloom photo counts |

## E. Environmental Trends and Correlations

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 31 | Measurement Frequency Heatmap | **Implemented** | Monthly activity heatmap (up to 24 months, `ActivityHeatmap`) |
| 32 | Temperature Trend | **Implemented** | Per-room temperature sparklines (Rooms tab + Trends expandable) |
| 33 | Humidity Trend | **Implemented** | Per-room humidity sparklines (Rooms tab + Trends expandable) |
| 34 | Light Level Seasonal Pattern | **Implemented** | Monthly room light vs reference DLI (`LightSeasonalPattern`, Trends environmental section) |
| 35 | pH Drift Detection | **Implemented** | Per-plant pH sparklines with species range bands (Trends Environmental panel) |
| 36 | Moisture-Watering Correlation | **Implemented** | Moisture trends with species range shown alongside watering trends |
| 37 | Light vs Growth Rate | **Implemented** | Pearson correlation with r value (Trends Environmental panel) |
| 38 | Temperature vs Watering Frequency | **Implemented** | Pearson correlation with r value (Trends Environmental panel) |
| 39 | Humidity vs Moisture Retention | **Implemented** | Pearson correlation with r value (Trends Environmental panel) |
| 40 | Multi-Variable Health Score Trend | **Implemented** | Monthly health score sparkline (Trends Environmental panel) |

## F. Care Workload and Planning

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 41 | Weekly/Monthly Care Forecast | **Implemented** | Workload summary + watering forecast calendar |
| 42 | Care Intensity Score | **Implemented** | Composite score ranking plants by maintenance needs |
| 43 | Busiest Care Days | **Implemented** | Day-of-week bar chart for waterings and measurements |
| 44 | Time of Day Patterns | **Implemented** | 24-hour bar chart for waterings and measurements |
| 45 | Care Streak | **Implemented** | Current and best streak in combined card |
| 46 | Neglect Alerts | **Implemented** | Warning card for plants not measured/watered recently |

## G. Collection Intelligence

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 47 | Collection Timeline | **Implemented** | Recent acquisition, bloom, repotting, archival events |
| 48 | Survival Rate | **Implemented** | Active vs archived shown in streaks card |
| 49 | Species Performance Ranking | **Implemented** | Composite score from in-range%, growth, blooms, survival |
| 50 | New Plant Success Rate | Not implemented | Needs 90-day tracking of new additions |
| 51 | Collection Diversity Over Time | Not implemented | Needs historical diversity snapshots |
| 52 | Most Photographed Plants | **Implemented** | Photo count ranking with bloom photo indicator |
| 53 | AI Diagnosis Patterns | Not implemented | Needs health check result aggregation |
| 54 | Seasonal Care Summary | **Implemented** | Overview card with YoY comparison (`SeasonalCareSummary`, `SeasonalCareSummaryCard`) |

## H. Advanced Projections

| # | Insight | Status | Notes |
|---|---------|--------|-------|
| 55 | Winter Light Gap Analysis | **Implemented** | DLI-based light gap alerts in Projections tab with estimated vs required DLI per plant |
| 56 | Seasonal Move Planner | Not implemented | Needs outdoor temperature forecasting integration. OpenMeteo monthly temps are stored; needs UI + recommendation logic. |
| 57 | Repotting Cascade Forecast | **Implemented** | Repotting urgency forecast + repotting planner (grouped by pot size) in Projections tab |
| 58 | Watering Load Projection | **Implemented** | Projected weekly load + typical watering weekdays in Projections workload summary |

---

## Summary

| Status | Count |
|--------|-------|
| Implemented | 53 |
| Partial | 1 |
| Not implemented | 4 |

### Additional insights implemented beyond the original 58
- **Move suggestions** (Projections tab + Rooms tab): Cross-references plant light readings against species ranges across all rooms; suggests relocating plants that would be in-range in a different room.
- **Indoor vs outdoor delta** (Rooms tab): Average temperature/humidity/light differences when both indoor and outdoor rooms exist.
- **Room comparison matrix** (Rooms tab): Normalized horizontal bars comparing all rooms on all metrics (temp, humidity, light, moisture, suitability).
- **Spot-level microclimate** (Rooms tab): Per-spot light/moisture breakdown within expandable room cards.
- **Light gap alerts** (Projections tab): Per-plant DLI-based low-light month alerts with estimated vs required DLI.
- **Fertilizer composition** (Trends → Water analysis): Qualitative NPK/composition notes vs species guidance plus fertilizer product usage overview (`FertilizerCompositionInsight`, `FertilizerProductUsage`).

### Remaining future work
- **#50** New Plant Success Rate — requires tracking first-90-day performance
- **#51** Collection Diversity Over Time — requires periodic snapshots of diversity metrics
- **#53** AI Diagnosis Patterns — requires aggregating health check AI results
- **#56** Seasonal Move Planner — requires outdoor temperature forecast API integration (OpenMeteo monthly temps are already stored)
