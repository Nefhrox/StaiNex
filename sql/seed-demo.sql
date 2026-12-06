-- demo route data for local development
BEGIN;

-- add demo stops and update names if ids already exist
INSERT INTO stops (id, name)
VALUES
    ('stop-1', 'station'),
    ('stop-2', 'square'),
    ('stop-3', 'center'),
    ('stop-4', 'park'),
    ('stop-5', 'university')
ON CONFLICT (id) DO UPDATE
SET name = EXCLUDED.name;

-- add demo route and update name if id already exists
INSERT INTO routes (id, name)
VALUES ('demo-outbound', 'Demo outbound route')
ON CONFLICT (id) DO UPDATE
SET name = EXCLUDED.name;

-- remove old stop links to avoid stale positions
DELETE FROM route_stops
WHERE route_id = 'demo-outbound';

-- add stops to route in travel order
INSERT INTO route_stops (route_id, stop_index, stop_id)
VALUES
    ('demo-outbound', 0, 'stop-1'),
    ('demo-outbound', 1, 'stop-2'),
    ('demo-outbound', 2, 'stop-3'),
    ('demo-outbound', 3, 'stop-4'),
    ('demo-outbound', 4, 'stop-5');

COMMIT;
