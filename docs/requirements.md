# PawCare — Functional Requirements

## Fixed rules
- TODAY comes from `PAWCARE_TODAY`; default is `2026-12-20`.
- SMALL costs 200000 VND/night; LARGE costs 250000 VND/night.
- Maximum 4 BOOKED stays per check-in date and kennel type.

## Stay lifecycle
- BOOKED can be cancelled, rescheduled or completed.
- CANCELLED and COMPLETED cannot be cancelled or rescheduled/completed again.
- Cancellation is a status update, never a delete.
- Pet-name filtering is case-insensitive substring matching after trimming input.

## Rescheduling
- Maximum 2 reschedules per stay.
- New date must be a valid calendar date, not before TODAY, and different from current date.
- Notice days = days between TODAY and old check-in date.
- Fee: 0% for notice >= 3; 15% for notice 1–2; 30% for notice 0; negative notice is conflict.
- Capacity is evaluated by new date + same kennel type + BOOKED.
- Each reschedule must persist old date, new date, notice days, fee, and execution date.

## Completion and report
- PAW10: 10% off original total price for stays of at least 2 nights, rounded to integer and capped at 100000 VND.
- finalAmount = totalPrice + totalFee - discount.
- Daily occupancy counts BOOKED stays by check-in date and kennel type.
- Daily revenue aggregates COMPLETED stays whose check-in date equals the report date.
