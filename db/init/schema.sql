-- Schema for training carts
create table if not exists cart
(
    id              uuid primary key,
    number_of_items int,
    created_at      timestamptz not null default now(),
    version         int         not null default 0
);

create table if not exists cart_item
(
    id           uuid primary key,
    cart_id      uuid           not null references cart (id) on delete cascade,
    product_code text           not null,
    price        numeric(19, 4) not null,
    currency     char(3)        not null,
    qty          int            not null
);

-- Helpful index
create index if not exists ix_cart_item_cart_id on cart_item (cart_id);
