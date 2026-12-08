INSERT INTO sport (name) VALUES
    ('Tennis'), ('Badminton'), ('Squash'), ('Football'), ('Futsal'), ('Basketball'),
    ('Volleyball'), ('Beach volleyball'), ('Floorball'), ('Table tennis'), ('Swimming');

INSERT INTO equipment (name, rental_price, total_quantity) VALUES
    ('Tennis racket',       60.00, 12),
    ('Badminton racket',    40.00, 16),
    ('Squash racket',       50.00,  8),
    ('Table tennis paddle', 20.00, 10),
    ('Football',            30.00, 10),
    ('Basketball',          30.00,  8),
    ('Volleyball',          30.00,  8),
    ('Floorball stick',     35.00, 24),
    ('Training bibs set',   80.00,  4);

INSERT INTO venue (name, address, city, surface, indoor, capacity, hourly_price, opens_at, closes_at) VALUES
    ('Komenského Park Tennis Court', 'Sadová 12',          'Ostrava',       'CLAY',            FALSE,  4,  280.00, '07:00', '21:00'),
    ('Poruba Sports Hall',           'Hlavní třída 55',    'Ostrava',       'PARQUET',         TRUE,  30,  900.00, '06:00', '22:00'),
    ('Vítkovice Badminton Arena',    'Ruská 101',          'Ostrava',       'SYNTHETIC',       TRUE,   4,  240.00, '08:00', '22:00'),
    ('Bazaly Football Pitch',        'Bukovanského 4',     'Ostrava',       'ARTIFICIAL_TURF', FALSE, 22, 1200.00, '08:00', '20:00'),
    ('Opava Squash Centre',          'Krnovská 20',        'Opava',         'PARQUET',         TRUE,   2,  220.00, '07:00', '22:00'),
    ('Opava Tennis Hall',            'Olomoucká 88',       'Opava',         'HARDCOURT',       TRUE,   4,  420.00, '07:00', '22:00'),
    ('Olomouc Beach Arena',          'U Stadionu 6',       'Olomouc',       'SAND',            FALSE, 12,  350.00, '09:00', '21:00'),
    ('Olomouc University Hall',      'Třída Míru 115',     'Olomouc',       'PARQUET',         TRUE,  40, 1100.00, '07:00', '22:00'),
    ('Lužánky Swimming Pool',        'Sportovní 4',        'Brno',          'WATER',           TRUE,  60, 1500.00, '06:00', '21:00'),
    ('Lesná Multi-Sport Court',      'Okružní 21',         'Brno',          'SYNTHETIC',       FALSE, 16,  300.00, '08:00', '21:00'),
    ('Štvanice Tennis Club',         'Ostrov Štvanice 38', 'Praha',         'CLAY',            FALSE,  4,  480.00, '07:00', '21:00'),
    ('Strašnice Floorball Hall',     'Saratovská 400',     'Praha',         'SYNTHETIC',       TRUE,  24, 1300.00, '07:00', '23:00'),
    ('Vinohrady Table Tennis',       'Korunní 60',         'Praha',         'PARQUET',         TRUE,   4,  180.00, '09:00', '22:00'),
    ('Frýdek Grass Pitch',           'Na Příkopě 3',       'Frýdek-Místek', 'GRASS',           FALSE, 22,  800.00, '08:00', '20:00');

INSERT INTO venue_sport (venue_id, sport_id)
SELECT v.id, s.id
FROM venue v
         JOIN sport s
WHERE (v.name = 'Komenského Park Tennis Court' AND s.name IN ('Tennis'))
   OR (v.name = 'Poruba Sports Hall' AND s.name IN ('Basketball', 'Volleyball', 'Floorball', 'Futsal', 'Badminton'))
   OR (v.name = 'Vítkovice Badminton Arena' AND s.name IN ('Badminton'))
   OR (v.name = 'Bazaly Football Pitch' AND s.name IN ('Football'))
   OR (v.name = 'Opava Squash Centre' AND s.name IN ('Squash'))
   OR (v.name = 'Opava Tennis Hall' AND s.name IN ('Tennis', 'Badminton'))
   OR (v.name = 'Olomouc Beach Arena' AND s.name IN ('Beach volleyball'))
   OR (v.name = 'Olomouc University Hall' AND s.name IN ('Basketball', 'Volleyball', 'Floorball', 'Futsal'))
   OR (v.name = 'Lužánky Swimming Pool' AND s.name IN ('Swimming'))
   OR (v.name = 'Lesná Multi-Sport Court' AND s.name IN ('Basketball', 'Volleyball', 'Tennis', 'Futsal'))
   OR (v.name = 'Štvanice Tennis Club' AND s.name IN ('Tennis'))
   OR (v.name = 'Strašnice Floorball Hall' AND s.name IN ('Floorball', 'Futsal'))
   OR (v.name = 'Vinohrady Table Tennis' AND s.name IN ('Table tennis'))
   OR (v.name = 'Frýdek Grass Pitch' AND s.name IN ('Football'));

-- Each venue offers only the equipment that makes sense for its sports.
INSERT INTO venue_equipment (venue_id, equipment_id)
SELECT v.id, e.id
FROM venue v
         JOIN equipment e
WHERE (v.name = 'Komenského Park Tennis Court' AND e.name IN ('Tennis racket'))
   OR (v.name = 'Poruba Sports Hall' AND e.name IN ('Basketball', 'Volleyball', 'Floorball stick', 'Football', 'Badminton racket', 'Training bibs set'))
   OR (v.name = 'Vítkovice Badminton Arena' AND e.name IN ('Badminton racket'))
   OR (v.name = 'Bazaly Football Pitch' AND e.name IN ('Football', 'Training bibs set'))
   OR (v.name = 'Opava Squash Centre' AND e.name IN ('Squash racket'))
   OR (v.name = 'Opava Tennis Hall' AND e.name IN ('Tennis racket', 'Badminton racket'))
   OR (v.name = 'Olomouc Beach Arena' AND e.name IN ('Volleyball'))
   OR (v.name = 'Olomouc University Hall' AND e.name IN ('Basketball', 'Volleyball', 'Floorball stick', 'Football', 'Training bibs set'))
   OR (v.name = 'Lesná Multi-Sport Court' AND e.name IN ('Basketball', 'Volleyball', 'Tennis racket', 'Football'))
   OR (v.name = 'Štvanice Tennis Club' AND e.name IN ('Tennis racket'))
   OR (v.name = 'Strašnice Floorball Hall' AND e.name IN ('Floorball stick', 'Football', 'Training bibs set'))
   OR (v.name = 'Vinohrady Table Tennis' AND e.name IN ('Table tennis paddle'))
   OR (v.name = 'Frýdek Grass Pitch' AND e.name IN ('Football', 'Training bibs set'));
