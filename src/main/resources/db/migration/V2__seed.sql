INSERT INTO sport (name) VALUES
    ('Tenis'), ('Badminton'), ('Squash'), ('Fotbal'), ('Futsal'), ('Basketbal'),
    ('Volejbal'), ('Beach volejbal'), ('Florbal'), ('Stolní tenis'), ('Plavání');

INSERT INTO venue (name, address, city, surface, indoor, capacity, hourly_price, opens_at, closes_at) VALUES
    ('Tenisový kurt Komenského sady', 'Sadová 12',          'Ostrava',  'CLAY',            FALSE,  4, 280.00, '07:00', '21:00'),
    ('Sportovní hala Poruba',         'Hlavní třída 55',    'Ostrava',  'PARQUET',         TRUE,  30, 900.00, '06:00', '22:00'),
    ('Badminton Aréna Vítkovice',     'Ruská 101',          'Ostrava',  'SYNTHETIC',       TRUE,   4, 240.00, '08:00', '22:00'),
    ('Fotbalové hřiště Bazaly',       'Bukovanského 4',     'Ostrava',  'ARTIFICIAL_TURF', FALSE, 22, 1200.00, '08:00', '20:00'),
    ('Squash centrum Opava',          'Krnovská 20',        'Opava',    'PARQUET',         TRUE,   2, 220.00, '07:00', '22:00'),
    ('Tenisová hala Opava',           'Olomoucká 88',       'Opava',    'HARDCOURT',       TRUE,   4, 420.00, '07:00', '22:00'),
    ('Beach aréna Olomouc',           'U Stadionu 6',       'Olomouc',  'SAND',            FALSE, 12, 350.00, '09:00', '21:00'),
    ('Univerzitní hala Olomouc',      'Třída Míru 115',     'Olomouc',  'PARQUET',         TRUE,  40, 1100.00, '07:00', '22:00'),
    ('Plavecký bazén Lužánky',        'Sportovní 4',        'Brno',     'WATER',           TRUE,  60, 1500.00, '06:00', '21:00'),
    ('Multifunkční hřiště Lesná',     'Okružní 21',         'Brno',     'SYNTHETIC',       FALSE, 16, 300.00, '08:00', '21:00'),
    ('Tenisový klub Štvanice',        'Ostrov Štvanice 38', 'Praha',    'CLAY',            FALSE,  4, 480.00, '07:00', '21:00'),
    ('Florbalová hala Strašnice',     'Saratovská 400',     'Praha',    'SYNTHETIC',       TRUE,  24, 1300.00, '07:00', '23:00'),
    ('Stolní tenis Vinohrady',        'Korunní 60',         'Praha',    'PARQUET',         TRUE,   4, 180.00, '09:00', '22:00'),
    ('Travnaté hřiště Frýdek',        'Na Příkopě 3',       'Frýdek-Místek', 'GRASS',      FALSE, 22, 800.00, '08:00', '20:00');

INSERT INTO venue_sport (venue_id, sport_id)
SELECT v.id, s.id
FROM venue v
         JOIN sport s
WHERE (v.name = 'Tenisový kurt Komenského sady' AND s.name IN ('Tenis'))
   OR (v.name = 'Sportovní hala Poruba' AND s.name IN ('Basketbal', 'Volejbal', 'Florbal', 'Futsal', 'Badminton'))
   OR (v.name = 'Badminton Aréna Vítkovice' AND s.name IN ('Badminton'))
   OR (v.name = 'Fotbalové hřiště Bazaly' AND s.name IN ('Fotbal'))
   OR (v.name = 'Squash centrum Opava' AND s.name IN ('Squash'))
   OR (v.name = 'Tenisová hala Opava' AND s.name IN ('Tenis', 'Badminton'))
   OR (v.name = 'Beach aréna Olomouc' AND s.name IN ('Beach volejbal'))
   OR (v.name = 'Univerzitní hala Olomouc' AND s.name IN ('Basketbal', 'Volejbal', 'Florbal', 'Futsal'))
   OR (v.name = 'Plavecký bazén Lužánky' AND s.name IN ('Plavání'))
   OR (v.name = 'Multifunkční hřiště Lesná' AND s.name IN ('Basketbal', 'Volejbal', 'Tenis', 'Futsal'))
   OR (v.name = 'Tenisový klub Štvanice' AND s.name IN ('Tenis'))
   OR (v.name = 'Florbalová hala Strašnice' AND s.name IN ('Florbal', 'Futsal'))
   OR (v.name = 'Stolní tenis Vinohrady' AND s.name IN ('Stolní tenis'))
   OR (v.name = 'Travnaté hřiště Frýdek' AND s.name IN ('Fotbal'));

INSERT INTO equipment (name, rental_price, total_quantity) VALUES
    ('Tenisová raketa',        60.00, 12),
    ('Badmintonová raketa',    40.00, 16),
    ('Squashová raketa',       50.00,  8),
    ('Pálka na stolní tenis',  20.00, 10),
    ('Fotbalový míč',          30.00, 10),
    ('Basketbalový míč',       30.00,  8),
    ('Volejbalový míč',        30.00,  8),
    ('Florbalová hokejka',     35.00, 24),
    ('Sada rozlišovacích dresů', 80.00, 4);
