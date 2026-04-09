alter table bookings
    add column if not exists booking_reference varchar(40);

alter table bookings
    add column if not exists updated_at timestamp;

alter table bookings
    add column if not exists payment_status varchar(30);

alter table bookings
    add column if not exists payment_idempotency_key varchar(255);

alter table bookings
    add column if not exists version bigint default 0;

update bookings
set booking_reference = concat('BKG-LEGACY-', id)
where booking_reference is null;

update bookings
set payment_status =
        case
            when status = 'CONFIRMED' then 'SUCCESS'
            when status = 'FAILED' then 'FAILED'
            else 'PENDING'
            end
where payment_status is null;

alter table bookings
    alter column booking_reference set not null;

alter table bookings
    alter column payment_status set not null;

alter table bookings
    add constraint uk_bookings_booking_reference unique (booking_reference);

create unique index if not exists uk_bookings_payment_reference
    on bookings(payment_reference)
    where payment_reference is not null;

create unique index if not exists uk_bookings_payment_idempotency_key
    on bookings(payment_idempotency_key)
    where payment_idempotency_key is not null;

alter table bookings
alter column total_amount type numeric(12,2) using round((total_amount::numeric), 2);

alter table bookings
alter column discounted_amount type numeric(12,2) using round((discounted_amount::numeric), 2);

alter table seats
alter column price type numeric(12,2) using round((price::numeric), 2);