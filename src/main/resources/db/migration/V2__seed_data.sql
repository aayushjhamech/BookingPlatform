insert into theatres (id, name, city, partner_code)
values
    (1, 'PVR Mani Square', 'Kolkata', 'PVR_KOL_001'),
    (2, 'INOX South City', 'Kolkata', 'INOX_KOL_001');

insert into shows (id, movie_name, theatre_name, city, show_time, theatre_id)
values
    (1, 'Avatar', 'PVR Mani Square', 'Kolkata', '2026-03-25 13:00:00', 1),
    (2, 'Avatar', 'INOX South City', 'Kolkata', '2026-03-25 16:30:00', 2);

insert into seats (id, seat_number, price, status, locked_until, show_id)
values
    (11, 'A1', 300.0, 'AVAILABLE', null, 1),
    (12, 'A2', 300.0, 'AVAILABLE', null, 1),
    (13, 'A3', 300.0, 'AVAILABLE', null, 1),
    (14, 'A4', 300.0, 'AVAILABLE', null, 1),
    (15, 'A5', 300.0, 'AVAILABLE', null, 1),
    (21, 'B1', 350.0, 'AVAILABLE', null, 2),
    (22, 'B2', 350.0, 'AVAILABLE', null, 2),
    (23, 'B3', 350.0, 'AVAILABLE', null, 2),
    (24, 'B4', 350.0, 'AVAILABLE', null, 2),
    (25, 'B5', 350.0, 'AVAILABLE', null, 2);

select setval('theatres_id_seq', (select max(id) from theatres));
select setval('shows_id_seq', (select max(id) from shows));
select setval('seats_id_seq', (select max(id) from seats));