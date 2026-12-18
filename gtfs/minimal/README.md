# Minimal GTFS feed

This is a hand-written GTFS Schedule feed for the `gtfs-demo` route used by
the import checks. The demo seed in `sql/seed-demo.sql` keeps its own
`demo-outbound` route, so importing the feed never overwrites seeded data.
It is not official transport data and must not be used as a source of
real schedules.

The feed exists to check the data model and the import path before connecting
a real Chișinău feed.

## Files

Required GTFS Schedule files:

| File | Purpose |
| --- | --- |
| `agency.txt` | the organisation that publishes the feed |
| `stops.txt` | stops and their coordinates |
| `routes.txt` | route IDs and public names |
| `calendar.txt` | which days the service runs |
| `trips.txt` | one vehicle journey for a route and service |
| `stop_times.txt` | stops of a trip in travel order |

`feed_info.txt` is optional and only describes the feed itself.

## Mapping to the current StaiNex schema

The current schema can already store the minimum:

| GTFS | Current table | Transformation |
| --- | --- | --- |
| `stops.txt` | `stops` | `stop_id` → `id`, `stop_name` → `name` |
| `routes.txt` | `routes` | `route_id` → `id`, `route_long_name` → `name` |
| `trips.txt` + `stop_times.txt` | `route_stops` | `stop_sequence - 1` → `stop_index` |

For example:

```text
stop_times.txt
trip-1,08:00:00,08:00:00,stop-1,1
trip-1,08:04:00,08:04:00,stop-3,3

becomes
route_stops
gtfs-demo,0,stop-1
gtfs-demo,2,stop-3
```

`agency.txt` and `calendar.txt` are read and validated but not stored yet.
They become useful when the schema gains agencies, services, and separate
trips.

## Limitations

- One trip per route. The current schema has no place for several trips,
  directions, or schedule variants.
- Coordinates are synthetic and only place the stops near Chișinău.
- Times are simple `HH:MM:SS`. Real GTFS may use times after `24:00:00`
  for overnight trips.
- The feed avoids commas and quotes inside field values. A real importer
  needs a CSV parser, not `String.split(",")`.
- Dates use GTFS `YYYYMMDD` and must be converted for PostgreSQL `DATE`.
- No `shapes.txt`, `frequencies.txt`, `transfers.txt`, or real-time data.

## Next step

A real import should:

1. read the six required files with a CSV parser;
2. validate references between files;
3. store agency, calendar, trips, and stop times in their own tables;
4. build `route_stops` from one chosen trip per route while the schema is
   still single-sequence;
5. run the whole import in one transaction;
6. keep the demo feed only for local development.
