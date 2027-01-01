# My hunt map

A personal, single-page map of public hunting land in Ohio, Pennsylvania, West Virginia and New York.

Open `index.html` in a browser, or visit the GitHub Pages address. There is nothing to install or build.

- Land boundaries load live from Ohio DNR, the Pennsylvania Game Commission, Pennsylvania DCNR, West Virginia DNR, New York DEC, New York State Parks and the US Forest Service.
- No-hunting zones in Raccoon Creek and Hillman state parks are hand-drawn and approximate.
- Property lines (off by default) come from public county and state tax records. They are not a survey.
- Town and address search uses Esri's public address finder. Lookups are not stored.
- Map backgrounds come from USGS and Esri. Wind comes from Open-Meteo.
- Offline maps save USGS topo and photo tiles, land boundaries, pheasant fields and optional property lines on your device. Esri's photos are never saved.
- `sw.js` lets the page open in a browser with no signal.
- Pins stay in your browser. They are never uploaded here.

This is a scouting aid, not a legal boundary. Posted signs and the agency's own map win.

Lettering is National Park (SIL Open Font License 1.1). The map runs on Leaflet (BSD 2-Clause).

## Pheasants
- Pennsylvania sites and pheasant fields: Pennsylvania Game Commission map services. Release dates and county bird counts: Game Commission 2026-27 allocation tables, stored in the page. The page regroups the tables by site.
- Ohio sites and counts: Ohio DNR 2026 pheasant release table, stored in the page. Fields: Ohio DNR map service.

## Trout
- Stream sections, fish counts and rules: Pennsylvania Fish and Boat Commission map service (TroutStockedSections), read live and simplified for the wide view.
- 2026 stocking dates, meeting places and lakes: the Commission's adult trout stocking schedule (fbweb.pa.gov/TroutStocking), stored in the page as of September 29, 2026, taken from the copy collected by github.com/LoydGC/Troutimization-Project. The page reorganizes it; the Commission has not reviewed it. Schedules change without notice.
- The stored dates need an update each fall.
- Ohio: the DNR's 2026 rainbow trout release list, stored in the page. Map spots came from place names, and a few are approximate. West Virginia: DNR fishing map service, read live, with the stocking codes from the 2026 rules. New York: DEC stream reaches, read live, and the 2026 lake stocking plan from data.ny.gov, matched to USGS lake locations.
- Update the Ohio list each March. The New York plan updates itself, usually in mid-March.

## Fishing mode
The Hunt / Fish switch swaps hunting layers for water.
- Access points: PA Fish and Boat Commission, Ohio DNR stream access guide, West Virginia DNR, New York DEC.
- Public banks (yellow): New York public fishing rights and Pennsylvania Fish and Boat Commission land and easements. Ohio and West Virginia do not map fishing easements, so stretches there come from the public land layers.
- Stream lines and lake shapes: NHDPlus. Other lake and stream names: USGS.

## Hiking and biking modes
- Trail lines, names, surfaces and allowed uses: © OpenStreetMap contributors (ODbL), read live through Esri's hosted OpenStreetMap layer and kept on the device for a month.
- Wide view and statewide name search: USGS National Digital Trails.
- Difficulty, blazes and notes: Ohio DNR, Pennsylvania DCNR and the West Virginia trail inventory. New York has no extra details.
- Elevation: USGS 3DEP sampled at up to 100 points, so climbing is approximate. Open-Meteo is the backup.
- Check each year: the Pennsylvania game lands orange and bike dates (October 1 to January 31, April 20 to May 31).

## Android app
`android/` wraps this page in an app. GitHub Actions builds it, tests it on an emulator and posts it under Releases. Pages edits reach the app without a new install. Releases are signed with the private key in the `SIGNING_KEY` secret. Changing that key would stop updates from installing over the current app. `android/signing.lineage` is public: it lets phones with the first test builds accept that key.

## Steelhead data

- Pennsylvania streams, parking and easements: PA Fish and Boat Commission Erie Steelhead map service, read live.
- Ohio and New York stream lines: NHDPlus V2.1 (USGS/EPA), read live and trimmed to the reach steelhead can use.
- New York parking: NYS DEC Public Fishing Parking Areas, read live. DEC does not allow secondary distribution, so it is not stored in this repo.
- Flow and temperature: USGS water services, with the newer USGS Water Data API as a backup.
- Run and spawning dates are typical ranges from the state agencies. Rules are a summary for 2026-27 and need a yearly check.
- Good flow ranges for wading come from guides and fishing reports (Mad River Outfitters, DIY Fly Fishing, Fly Fisherman, Post-Journal), not from the states.
- "Normal for the date" is the 25th to 75th percentile of daily flow from the USGS statistics API. Trout streams use a Pennsylvania gauge with the same stream name within 5 miles.

## Favorites

- Stars are saved in the browser (`hunt.favs`), not in this repo or on a server.
- Good, Fair and Skip come from the season, stocking dates, USGS water levels and the Open-Meteo forecast. The rules are in `favCall` in `index.html`.
- Pheasant season dates are for 2026-27 and need a yearly check (`PHOPEN`).

## Trip log

- Trips are saved in the browser (`hunt.trips`), not in this repo or on a server.
- Weather for the day comes from Open-Meteo and stream flow from USGS daily values. Both fill in later if there was no signal.
- Back up writes one GPX file with pins, trips, favorites, home and profile. Restore adds what is missing and never deletes.

## Doves

- Fields load live from Ohio DNR (`DoveHunting_Viewer`) and the PA Game Commission (`Managed_Dove_Fields`).
- Season dates (`DVOPEN`) and Ohio permit hunts (`DVOH`) are for 2026-27 and need a yearly check, around August.
- West Virginia names its dove areas but does not map the fields. New York has no dove season.

## Profile and settings

- The round button beside the map type opens both. Everything is kept in the browser or app on that device. There is no account.
- Licenses store a type, a state and a last day, never a number. A dot shows on the button two weeks before one runs out.
- Backups carry favorites, home and profile in the GPX file's description, which other map apps ignore.
- The version shown in Settings is the build time in UTC.
