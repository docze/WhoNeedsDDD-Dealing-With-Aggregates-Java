-- Seed sample cart and items
insert into cart (id, created_at, version)
values ('11111111-1111-1111-1111-111111111111', now(), 0)
on conflict do nothing;

insert into cart_item (id, cart_id, product_code, price, currency, qty, position)
values
  ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111', 'SKU-001', 100.00, 'PLN', 1, 1),
  ('33333333-3333-3333-3333-333333333333', '11111111-1111-1111-1111-111111111111', 'SKU-002', 50.00,  'PLN', 2, 2)
on conflict do nothing;
