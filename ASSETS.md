# Learning Atelier

## Design references

The six files in `src/main/resources/images/designs` are excluded from Maven packaging. They provide layout references only.

| File | Application |
| --- | --- |
| img_5.png | Primary reference for the split login, forest rail, welcome photo, chart, student profile and table |
| img.png | Grouped navigation, selected item and header search |
| img_1.png | Muted chart colors and compact agenda |
| img_2.png | Planning tabs and controls. The existing list preserves all overlapping sessions |
| img_3.png | Report labels and chart spacing |
| img_4.png | Green data series with filled area |

## Production assets

| Resource | Placement |
| --- | --- |
| assets/images/img.png | Study room on the sign-in screen, decoded at up to 1200 pixels |
| assets/images/img_1.png | Library window above the schedule, decoded at up to 760 pixels |
| images/login-decorations.png | Existing book and pencil illustration for sign-in and empty tables |
| fonts/WorkSans-* | Controls, table data and captions |
| fonts/Fraunces* | Titles, names, monograms and metrics |
| AtelierIcon.java | Feather outline paths and adapted icons. See licenses/Feather.txt |

The abstract paper image and chalkboard portrait are excluded. They competed with the charts and provided no reliable profile identity. The old sign-in portrait, AVIF duplicate and waving hand are excluded. The SVG is the source for the existing decoration. Profiles use initials. The photos and fonts were supplied with the project. Confirm redistribution rights before external distribution.

## Interaction

The sidebar filters by module name, including accent-insensitive matches. Enter opens the first match. The compact rail uses labeled tooltips. The motion preference is local to this desktop account. Launching with `-Datelier.reduceMotion=true` forces reduced motion.

The report includes all-time payments, current-month attendance, planned room occupancy and six months of currently active enrollments grouped by registration date. The current month is partial. No migration is required for databases using the current schema.
