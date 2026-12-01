DELETE FROM time_slots
WHERE id NOT IN (SELECT slot_id FROM rides);

WITH RECURSIVE day_numbers AS (
    SELECT 0 AS day_offset
    UNION ALL
    SELECT day_offset + 1 FROM day_numbers WHERE day_offset < 14
),
window_numbers AS (
    SELECT 0 AS window_offset
    UNION ALL
    SELECT window_offset + 1 FROM window_numbers WHERE window_offset < 6
)
INSERT INTO time_slots (slot_start, slot_end, capacity, booked_count)
SELECT CURRENT_DATE + day_offset * INTERVAL '1 day' + (360 + window_offset * 120) * INTERVAL '1 minute',
       CURRENT_DATE + day_offset * INTERVAL '1 day' + (480 + window_offset * 120) * INTERVAL '1 minute',
       3,
       0
FROM day_numbers
CROSS JOIN window_numbers
ON CONFLICT (slot_start) DO UPDATE
SET slot_end = EXCLUDED.slot_end
WHERE time_slots.booked_count = 0;

SELECT setval(pg_get_serial_sequence('time_slots', 'id'), (SELECT COALESCE(MAX(id), 1) FROM time_slots));
